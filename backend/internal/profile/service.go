// Package profile implements the profile part of Pairing & Account (PRD 01
// US2): a display name and an optional photo for each partner.
package profile

import (
	"bytes"
	"context"
	"errors"
	"fmt"
	"image"
	"image/jpeg"
	"strings"
	"time"
	"unicode"
	"unicode/utf8"

	"github.com/ferdyhape/nearly/backend/internal/storage"
)

const (
	// MaxNameRunes is the longest display name.
	MaxNameRunes = 30
	// MaxPhotoBytes is the largest photo the server accepts (spec Decision #52).
	MaxPhotoBytes = 200 << 10

	maxPhotoSide = 1024
	jpegQuality  = 85
)

// Errors a handler maps to an HTTP status.
var (
	ErrInvalidName  = errors.New("profile: invalid name")
	ErrInvalidPhoto = errors.New("profile: photo must be a JPEG of at most 200 KB")
	ErrNotPaired    = errors.New("profile: user is not paired")
	ErrNoPhoto      = errors.New("profile: no photo")
)

// Profile is the name and photo state of one user. PhotoVersion changes
// whenever the photo does and is 0 without a photo.
type Profile struct {
	Name         string
	PhotoVersion int64
}

// Service holds the profile rules.
type Service struct {
	profiles *storage.ProfileStore
	photos   *storage.PhotoStore
	now      func() time.Time
}

// NewService builds a Service.
func NewService(profiles *storage.ProfileStore, photos *storage.PhotoStore) *Service {
	return &Service{profiles: profiles, photos: photos, now: time.Now}
}

// SetName stores the display name of userID.
func (s *Service) SetName(ctx context.Context, userID, name string) error {
	name, err := normalizeName(name)
	if err != nil {
		return err
	}
	return s.profiles.SetName(ctx, userID, name)
}

// Me returns the profile of userID.
func (s *Service) Me(ctx context.Context, userID string) (Profile, error) {
	p, err := s.profiles.Get(ctx, userID)
	return Profile(p), err
}

// Partner returns the profile of the partner of userID. Only the active
// pair is ever readable.
func (s *Service) Partner(ctx context.Context, userID string) (Profile, error) {
	partnerID, err := s.partnerID(ctx, userID)
	if err != nil {
		return Profile{}, err
	}
	return s.Me(ctx, partnerID)
}

// SetPhoto replaces the photo of userID. The upload is decoded and encoded
// again, so only a valid JPEG is stored and its metadata is dropped.
func (s *Service) SetPhoto(ctx context.Context, userID string, data []byte) error {
	clean, err := normalizePhoto(data)
	if err != nil {
		return err
	}
	if err := s.photos.Save(userID, clean); err != nil {
		return fmt.Errorf("save photo: %w", err)
	}
	return s.profiles.SetPhotoVersion(ctx, userID, s.now().UnixMilli())
}

// DeletePhoto removes the photo of userID.
func (s *Service) DeletePhoto(ctx context.Context, userID string) error {
	if err := s.profiles.SetPhotoVersion(ctx, userID, 0); err != nil {
		return err
	}
	return s.photos.Delete(userID)
}

// Photo returns the photo of userID.
func (s *Service) Photo(userID string) ([]byte, error) {
	data, err := s.photos.Read(userID)
	if errors.Is(err, storage.ErrNotFound) {
		return nil, ErrNoPhoto
	}
	return data, err
}

// PartnerPhoto returns the photo of the partner of userID.
func (s *Service) PartnerPhoto(ctx context.Context, userID string) ([]byte, error) {
	partnerID, err := s.partnerID(ctx, userID)
	if err != nil {
		return nil, err
	}
	return s.Photo(partnerID)
}

func (s *Service) partnerID(ctx context.Context, userID string) (string, error) {
	id, err := s.profiles.PartnerID(ctx, userID)
	if errors.Is(err, storage.ErrNotFound) {
		return "", ErrNotPaired
	}
	return id, err
}

func normalizeName(name string) (string, error) {
	name = strings.TrimSpace(name)
	if name == "" || utf8.RuneCountInString(name) > MaxNameRunes || !utf8.ValidString(name) {
		return "", ErrInvalidName
	}
	for _, r := range name {
		if unicode.IsControl(r) {
			return "", ErrInvalidName
		}
	}
	return name, nil
}

func normalizePhoto(data []byte) ([]byte, error) {
	if len(data) == 0 || len(data) > MaxPhotoBytes {
		return nil, ErrInvalidPhoto
	}
	// Check the size from the header first, so a small file cannot expand
	// into a huge image in memory.
	cfg, err := jpeg.DecodeConfig(bytes.NewReader(data))
	if err != nil || cfg.Width < 1 || cfg.Height < 1 || cfg.Width > maxPhotoSide || cfg.Height > maxPhotoSide {
		return nil, ErrInvalidPhoto
	}
	img, format, err := image.Decode(bytes.NewReader(data))
	if err != nil || format != "jpeg" {
		return nil, ErrInvalidPhoto
	}
	var out bytes.Buffer
	if err := jpeg.Encode(&out, img, &jpeg.Options{Quality: jpegQuality}); err != nil {
		return nil, fmt.Errorf("encode photo: %w", err)
	}
	return out.Bytes(), nil
}
