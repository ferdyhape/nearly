package storage

import (
	"context"
	"database/sql"
	"errors"
	"fmt"
	"os"
	"path/filepath"
)

// Profile is the public part of a user (PRD 01 US2).
type Profile struct {
	Name         string
	PhotoVersion int64
}

// ProfileStore holds the profile queries.
type ProfileStore struct {
	db *sql.DB
}

// NewProfileStore builds a ProfileStore over an open database connection.
func NewProfileStore(db *sql.DB) *ProfileStore {
	return &ProfileStore{db: db}
}

// SetName stores the display name of userID.
func (s *ProfileStore) SetName(ctx context.Context, userID, name string) error {
	_, err := s.db.ExecContext(ctx, `UPDATE users SET display_name = ? WHERE id = ?`, name, userID)
	return err
}

// SetPhotoVersion records when the photo of userID last changed; 0 means
// the user has no photo.
func (s *ProfileStore) SetPhotoVersion(ctx context.Context, userID string, version int64) error {
	_, err := s.db.ExecContext(ctx, `UPDATE users SET photo_version = ? WHERE id = ?`, version, userID)
	return err
}

// Get returns the profile of userID, or ErrNotFound for an unknown user.
func (s *ProfileStore) Get(ctx context.Context, userID string) (Profile, error) {
	var name sql.NullString
	var p Profile
	err := s.db.QueryRowContext(ctx,
		`SELECT display_name, photo_version FROM users WHERE id = ?`, userID).Scan(&name, &p.PhotoVersion)
	if errors.Is(err, sql.ErrNoRows) {
		return Profile{}, ErrNotFound
	}
	p.Name = name.String
	return p, err
}

// PartnerID returns the other member of userID's active pair, or
// ErrNotFound when the user is not paired.
func (s *ProfileStore) PartnerID(ctx context.Context, userID string) (string, error) {
	var partner string
	err := s.db.QueryRowContext(ctx, `
		SELECT other.user_id
		FROM pair_members me
		JOIN pairs p ON p.id = me.pair_id AND p.unlinked_at IS NULL
		JOIN pair_members other ON other.pair_id = p.id AND other.user_id <> me.user_id
		WHERE me.user_id = ?`, userID).Scan(&partner)
	if errors.Is(err, sql.ErrNoRows) {
		return "", ErrNotFound
	}
	return partner, err
}

// PhotoStore keeps one JPEG file per user in a directory (spec Decision
// #52). File names come from server-generated user ids only.
type PhotoStore struct {
	dir string
}

// NewPhotoStore creates dir if needed and returns a PhotoStore over it.
func NewPhotoStore(dir string) (*PhotoStore, error) {
	if err := os.MkdirAll(dir, 0o750); err != nil {
		return nil, fmt.Errorf("create photo directory: %w", err)
	}
	return &PhotoStore{dir: dir}, nil
}

func (s *PhotoStore) path(userID string) (string, error) {
	if userID == "" || filepath.Base(userID) != userID {
		return "", fmt.Errorf("invalid user id")
	}
	return filepath.Join(s.dir, userID+".jpg"), nil
}

// Save replaces the photo of userID atomically.
func (s *PhotoStore) Save(userID string, data []byte) error {
	dst, err := s.path(userID)
	if err != nil {
		return err
	}
	tmp, err := os.CreateTemp(s.dir, ".upload-*")
	if err != nil {
		return err
	}
	defer func() { _ = os.Remove(tmp.Name()) }()
	if _, err := tmp.Write(data); err != nil {
		_ = tmp.Close()
		return err
	}
	if err := tmp.Close(); err != nil {
		return err
	}
	return os.Rename(tmp.Name(), dst)
}

// Read returns the photo of userID, or ErrNotFound when there is none.
func (s *PhotoStore) Read(userID string) ([]byte, error) {
	src, err := s.path(userID)
	if err != nil {
		return nil, err
	}
	data, err := os.ReadFile(src)
	if errors.Is(err, os.ErrNotExist) {
		return nil, ErrNotFound
	}
	return data, err
}

// Delete removes the photo of userID; a missing photo is not an error.
func (s *PhotoStore) Delete(userID string) error {
	src, err := s.path(userID)
	if err != nil {
		return err
	}
	if err := os.Remove(src); err != nil && !errors.Is(err, os.ErrNotExist) {
		return err
	}
	return nil
}
