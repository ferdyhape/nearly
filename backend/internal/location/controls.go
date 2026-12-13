package location

import (
	"context"
	"errors"
	"fmt"
	"log"
	"math"
	"strings"
	"time"
	"unicode/utf8"

	"github.com/ferdyhape/nearly/backend/internal/push"
	"github.com/ferdyhape/nearly/backend/internal/storage"
	"github.com/google/uuid"
)

const (
	// LowBatteryPct is the level at or under which the partner is alerted
	// (PRD 05, spec Decision #10).
	LowBatteryPct = 15
	// LiveDuration is one live session (spec Decision #13).
	LiveDuration = 5 * time.Minute

	maxPlaces      = 50
	maxPlaceName   = 40
	minRadiusM     = 50
	maxRadiusM     = 2000
	defaultRadiusM = 150
	maxHistory     = 5000
)

// Errors a handler maps to an HTTP status.
var (
	ErrInvalidPlace = errors.New("location: invalid place")
	ErrTooManyPlace = errors.New("location: too many places")
	ErrNoPlace      = errors.New("location: place not found")
	ErrPaused       = errors.New("location: sharing is paused")
	ErrPartnerPause = errors.New("location: partner has paused sharing")
	ErrBadPause     = errors.New("location: invalid pause")
	ErrBadRetention = errors.New("location: invalid retention")
	ErrBadPushToken = errors.New("location: invalid push token")
)

// PartnerView is what a user sees of their partner. When Paused is true no
// other field is set (PRD 08).
type PartnerView struct {
	Paused    bool
	Point     Point
	Address   string
	PlaceName string
	LiveUntil time.Time
	// Movement is "moving", "stationary" or empty when too few points exist;
	// StationarySince is set only once they have stayed past the dwell threshold.
	Movement        string
	StationarySince time.Time
}

// PartnerLatest returns the newest point the partner of userID has shared
// (F1-F4), or only the paused flag while the partner has paused sharing.
func (s *Service) PartnerLatest(ctx context.Context, userID string) (PartnerView, error) {
	partner, err := s.controls.PartnerOf(ctx, userID)
	if errors.Is(err, storage.ErrNotFound) {
		return PartnerView{}, ErrNoLocation
	}
	if err != nil {
		return PartnerView{}, fmt.Errorf("find partner: %w", err)
	}
	if st, err := s.controls.Pause(ctx, partner.UserID); err == nil && st.Paused {
		return PartnerView{Paused: true}, nil
	}
	p, err := s.locations.LatestPoint(ctx, partner.UserID)
	if errors.Is(err, storage.ErrNotFound) {
		return PartnerView{}, ErrNoLocation
	}
	if err != nil {
		return PartnerView{}, fmt.Errorf("read partner location: %w", err)
	}
	v := PartnerView{Point: pointOf(p), Address: p.Address}
	if p.Address == "" && !p.AddressDone && s.geocoder != nil {
		a, gerr := s.geocoder.Lookup(ctx, p.Latitude, p.Longitude)
		if gerr == nil || a == "" {
			_ = s.locations.SetAddress(ctx, p.ID, a)
		}
		v.Address = a
	}
	if places, err := s.controls.ListPlaces(ctx, partner.PairID); err == nil {
		v.PlaceName = placeAt(places, p.Latitude, p.Longitude)
	}
	if t, err := s.controls.LiveUntil(ctx, partner.UserID); err == nil && t.After(s.now()) {
		v.LiveUntil = t
	}
	if recent, err := s.locations.PointsSince(ctx, partner.UserID, p.RecordedAt.Add(-movementWindow), movementLimit); err == nil {
		v.Movement, v.StationarySince = MovementOf(recent)
	}
	return v, nil
}

func pointOf(p storage.LocationPoint) Point {
	return Point{Latitude: p.Latitude, Longitude: p.Longitude, AccuracyM: p.AccuracyM,
		RecordedAt: p.RecordedAt, BatteryPct: p.BatteryPct, LastUsedAt: p.LastUsedAt}
}

func placeAt(places []storage.Place, lat, lng float64) string {
	best, bestD := "", math.MaxFloat64
	for _, pl := range places {
		d := distanceM(lat, lng, pl.Latitude, pl.Longitude)
		if d <= float64(pl.RadiusM) && d < bestD {
			best, bestD = pl.Name, d
		}
	}
	return best
}

func distanceM(lat1, lng1, lat2, lng2 float64) float64 {
	const earthR = 6371000.0
	rad := math.Pi / 180
	dLat, dLng := (lat2-lat1)*rad, (lng2-lng1)*rad
	a := math.Sin(dLat/2)*math.Sin(dLat/2) +
		math.Cos(lat1*rad)*math.Cos(lat2*rad)*math.Sin(dLng/2)*math.Sin(dLng/2)
	return earthR * 2 * math.Atan2(math.Sqrt(a), math.Sqrt(1-a))
}

// alertLowBattery queues a message for the partner when the newest stored
// point crosses to or under the low-battery level (PRD 05).
func (s *Service) alertLowBattery(ctx context.Context, userID string, prev storage.LocationPoint, hadPrev bool, pts []storage.LocationPoint) {
	var newest *storage.LocationPoint
	for i := range pts {
		if pts[i].BatteryPct != nil && (newest == nil || pts[i].RecordedAt.After(newest.RecordedAt)) {
			newest = &pts[i]
		}
	}
	threshold := LowBatteryPct
	if u, err := s.controls.Settings(ctx, userID); err == nil {
		threshold = u.LowBatteryPct
	}
	if newest == nil || *newest.BatteryPct > threshold {
		return
	}
	if hadPrev && prev.BatteryPct != nil && *prev.BatteryPct <= threshold && prev.RecordedAt.After(newest.RecordedAt.Add(-24*time.Hour)) {
		return
	}
	if partner, err := s.controls.PartnerOf(ctx, userID); err == nil && s.wants(ctx, partner.UserID, "battery_low") {
		_ = s.queue(ctx, partner.UserID, "battery_low", fmt.Sprint(*newest.BatteryPct))
	}
}

// PlaceInput is a place as sent by a phone.
type PlaceInput struct {
	Name      string
	Latitude  float64
	Longitude float64
	RadiusM   int
	Icon      string
}

// placeIcons is the fixed list of icon keys a place may use (spec Decision #58).
var placeIcons = map[string]bool{
	"home": true, "work": true, "cafe": true, "food": true, "shop": true, "pin": true,
	"heart": true, "star": true, "school": true, "hospital": true, "gym": true,
	"park": true, "car": true, "train": true, "flight": true, "music": true,
}

// Place is a saved place of the pair.
type Place = storage.Place

func normalizePlace(in PlaceInput) (storage.Place, error) {
	name := strings.TrimSpace(in.Name)
	if name == "" || utf8.RuneCountInString(name) > maxPlaceName {
		return storage.Place{}, fmt.Errorf("%w: name must be 1 to %d characters", ErrInvalidPlace, maxPlaceName)
	}
	if math.IsNaN(in.Latitude) || math.Abs(in.Latitude) > maxLatitude ||
		math.IsNaN(in.Longitude) || math.Abs(in.Longitude) > maxLongitude {
		return storage.Place{}, fmt.Errorf("%w: coordinates out of range", ErrInvalidPlace)
	}
	r := in.RadiusM
	if r == 0 {
		r = defaultRadiusM
	}
	if r < minRadiusM || r > maxRadiusM {
		return storage.Place{}, fmt.Errorf("%w: radius must be %d to %d m", ErrInvalidPlace, minRadiusM, maxRadiusM)
	}
	if in.Icon != "" && !placeIcons[in.Icon] {
		return storage.Place{}, fmt.Errorf("%w: unknown icon", ErrInvalidPlace)
	}
	return storage.Place{Name: name, Latitude: in.Latitude, Longitude: in.Longitude, RadiusM: r, Icon: in.Icon}, nil
}

func (s *Service) pairOf(ctx context.Context, userID string) (storage.Partner, error) {
	p, err := s.controls.PartnerOf(ctx, userID)
	if errors.Is(err, storage.ErrNotFound) {
		return storage.Partner{}, ErrNotPaired
	}
	return p, err
}

// Places lists the shared places of userID's pair.
func (s *Service) Places(ctx context.Context, userID string) ([]Place, error) {
	p, err := s.pairOf(ctx, userID)
	if err != nil {
		return nil, err
	}
	return s.controls.ListPlaces(ctx, p.PairID)
}

// AddPlace saves a new place for the pair.
func (s *Service) AddPlace(ctx context.Context, userID string, in PlaceInput) (Place, error) {
	pl, err := normalizePlace(in)
	if err != nil {
		return Place{}, err
	}
	p, err := s.pairOf(ctx, userID)
	if err != nil {
		return Place{}, err
	}
	if n, err := s.controls.CountPlaces(ctx, p.PairID); err != nil {
		return Place{}, err
	} else if n >= maxPlaces {
		return Place{}, ErrTooManyPlace
	}
	pl.ID = uuid.NewString()
	pl.CreatedBy = userID
	return pl, s.controls.InsertPlace(ctx, p.PairID, userID, pl)
}

// UpdatePlace changes a saved place.
func (s *Service) UpdatePlace(ctx context.Context, userID, id string, in PlaceInput) (Place, error) {
	pl, err := normalizePlace(in)
	if err != nil {
		return Place{}, err
	}
	p, err := s.pairOf(ctx, userID)
	if err != nil {
		return Place{}, err
	}
	pl.ID = id
	if err := s.controls.UpdatePlace(ctx, p.PairID, pl); errors.Is(err, storage.ErrNotFound) {
		return Place{}, ErrNoPlace
	} else if err != nil {
		return Place{}, err
	}
	return s.controls.PlaceByID(ctx, p.PairID, id)
}

// DeletePlace removes a saved place.
func (s *Service) DeletePlace(ctx context.Context, userID, id string) error {
	p, err := s.pairOf(ctx, userID)
	if err != nil {
		return err
	}
	if err := s.controls.DeletePlace(ctx, p.PairID, id); errors.Is(err, storage.ErrNotFound) {
		return ErrNoPlace
	} else {
		return err
	}
}

// PlaceEvent reports that userID's phone entered or left a place; the
// partner gets a message unless either side has paused (PRD 03, 08).
func (s *Service) PlaceEvent(ctx context.Context, userID, placeID, event string) error {
	if event != "arrive" && event != "leave" {
		return fmt.Errorf("%w: event must be arrive or leave", ErrInvalidPlace)
	}
	p, err := s.pairOf(ctx, userID)
	if err != nil {
		return err
	}
	pl, err := s.controls.PlaceByID(ctx, p.PairID, placeID)
	if errors.Is(err, storage.ErrNotFound) {
		return ErrNoPlace
	}
	if err != nil {
		return err
	}
	for _, id := range []string{userID, p.UserID} {
		if st, err := s.controls.Pause(ctx, id); err == nil && st.Paused {
			return nil
		}
	}
	// A repeat of the last reported event (e.g. a geofence re-registered while
	// inside) is not news to the partner.
	changed, err := s.controls.SetPresence(ctx, userID, placeID, event)
	if err != nil {
		return err
	}
	if !changed {
		return nil
	}
	if !s.wants(ctx, p.UserID, event) {
		return nil
	}
	return s.queue(ctx, p.UserID, event, pl.Name)
}

// InboxItem is one waiting message.
type InboxItem = storage.InboxItem

// Inbox returns the messages waiting for userID.
func (s *Service) Inbox(ctx context.Context, userID string) ([]InboxItem, error) {
	return s.controls.Inbox(ctx, userID)
}

// queue puts a message in the inbox of userID and then wakes their phone.
// A failed or missing wake-up never fails the caller: the phone still gets
// the message the next time it pulls.
func (s *Service) queue(ctx context.Context, userID, kind, body string) error {
	if err := s.controls.AddInbox(ctx, userID, kind, body); err != nil {
		return err
	}
	if s.waker == nil {
		return nil
	}
	token, err := s.controls.PushToken(ctx, userID)
	if err != nil {
		return nil
	}
	go func() {
		wctx, cancel := context.WithTimeout(context.Background(), 15*time.Second)
		defer cancel()
		if err := s.waker.Wake(wctx, token); errors.Is(err, push.ErrTokenInvalid) {
			_ = s.controls.DeletePushToken(wctx, userID, token)
		} else if err != nil {
			log.Printf("push wake: %v", err)
		}
	}()
	return nil
}

// SetPushToken stores the FCM token of the caller's phone.
func (s *Service) SetPushToken(ctx context.Context, userID, token string) error {
	if token == "" || len(token) > 512 {
		return ErrBadPushToken
	}
	return s.controls.SetPushToken(ctx, userID, token)
}

// ClearPushToken forgets the caller's FCM token.
func (s *Service) ClearPushToken(ctx context.Context, userID string) error {
	return s.controls.DeletePushToken(ctx, userID, "")
}

// AckInbox deletes delivered messages.
func (s *Service) AckInbox(ctx context.Context, userID string, upTo int64) error {
	return s.controls.AckInbox(ctx, userID, upTo)
}

// Settings is the per-account preferences of one user (PRD 09).
type Settings = storage.UserSettings

const (
	minLowBatteryPct = 5
	maxLowBatteryPct = 50
)

// ErrBadSettings reports an out-of-range setting.
var ErrBadSettings = errors.New("location: invalid settings")

// MySettings returns the settings of userID.
func (s *Service) MySettings(ctx context.Context, userID string) (Settings, error) {
	return s.controls.Settings(ctx, userID)
}

// SaveSettings validates and stores the settings of userID.
func (s *Service) SaveSettings(ctx context.Context, userID string, in Settings) (Settings, error) {
	if in.LowBatteryPct < minLowBatteryPct || in.LowBatteryPct > maxLowBatteryPct {
		return Settings{}, fmt.Errorf("%w: low battery level must be %d to %d", ErrBadSettings, minLowBatteryPct, maxLowBatteryPct)
	}
	if err := s.controls.SetSettings(ctx, userID, in); err != nil {
		return Settings{}, err
	}
	return in, nil
}

// wants reports whether userID wants alerts of kind; a failed read keeps the
// default of sending.
func (s *Service) wants(ctx context.Context, userID, kind string) bool {
	u, err := s.controls.Settings(ctx, userID)
	if err != nil {
		return true
	}
	switch kind {
	case "arrive":
		return u.NotifyArrive
	case "leave":
		return u.NotifyLeave
	case "battery_low":
		return u.NotifyBattery
	}
	return true
}

// Controls is the sharing state of one user.
type Controls struct {
	Paused        bool
	Until         *time.Time
	LiveUntil     time.Time
	RetentionDays int
}

// MaxRetentionDays is the longest history retention, six months (Decision #15).
const MaxRetentionDays = 180

// SetRetention sets the one retention setting shared by both partners.
func (s *Service) SetRetention(ctx context.Context, userID string, days int) error {
	if days < 1 || days > MaxRetentionDays {
		return ErrBadRetention
	}
	p, err := s.pairOf(ctx, userID)
	if err != nil {
		return err
	}
	return s.controls.SetRetention(ctx, p.PairID, days)
}

// MyControls returns the pause and live state of userID.
func (s *Service) MyControls(ctx context.Context, userID string) (Controls, error) {
	st, err := s.controls.Pause(ctx, userID)
	if err != nil {
		return Controls{}, err
	}
	live, err := s.controls.LiveUntil(ctx, userID)
	if err != nil {
		return Controls{}, err
	}
	days, err := s.controls.Retention(ctx, userID)
	if err != nil {
		return Controls{}, err
	}
	c := Controls{Paused: st.Paused, Until: st.Until, RetentionDays: days}
	if live.After(s.now()) {
		c.LiveUntil = live
	}
	return c, nil
}

// Pause pauses sharing for minutes; 0 means until turned back on (PRD 08).
func (s *Service) Pause(ctx context.Context, userID string, minutes int) error {
	if minutes < 0 || minutes > 7*24*60 {
		return ErrBadPause
	}
	var until *time.Time
	if minutes > 0 {
		t := s.now().UTC().Add(time.Duration(minutes) * time.Minute)
		until = &t
	}
	return s.controls.SetPause(ctx, userID, true, until)
}

// Resume turns sharing back on.
func (s *Service) Resume(ctx context.Context, userID string) error {
	return s.controls.SetPause(ctx, userID, false, nil)
}

// RequestLive opens a live session on the partner's phone (PRD 04). It
// reports whether a new session started; a request during an active one is
// ignored (spec Decision #38).
func (s *Service) RequestLive(ctx context.Context, userID string) (time.Time, bool, error) {
	p, err := s.pairOf(ctx, userID)
	if err != nil {
		return time.Time{}, false, err
	}
	if st, err := s.controls.Pause(ctx, userID); err == nil && st.Paused {
		return time.Time{}, false, ErrPaused
	}
	if st, err := s.controls.Pause(ctx, p.UserID); err == nil && st.Paused {
		return time.Time{}, false, ErrPartnerPause
	}
	until := s.now().UTC().Add(LiveDuration)
	started, err := s.controls.StartLive(ctx, p.UserID, until)
	if err != nil {
		return time.Time{}, false, err
	}
	if started {
		_ = s.queue(ctx, p.UserID, "live", "")
		return until, true, nil
	}
	cur, err := s.controls.LiveUntil(ctx, p.UserID)
	return cur, false, err
}

// StopLive lets the requester end a running live session on the partner's
// phone early. It leaves no message or record and is safe when none runs.
func (s *Service) StopLive(ctx context.Context, userID string) error {
	p, err := s.pairOf(ctx, userID)
	if err != nil {
		return err
	}
	return s.controls.StopLive(ctx, p.UserID)
}

// History returns the points of userID or their partner over the last
// hours, oldest first (PRD 06). who is "me" or "partner".
func (s *Service) History(ctx context.Context, userID, who string, hours int) ([]Point, error) {
	if hours < 1 || hours > 24*180 {
		hours = 24
	}
	target := userID
	if who == "partner" {
		p, err := s.pairOf(ctx, userID)
		if err != nil {
			return nil, err
		}
		if st, err := s.controls.Pause(ctx, p.UserID); err == nil && st.Paused {
			return nil, ErrPartnerPause
		}
		target = p.UserID
	}
	pts, err := s.locations.PointsSince(ctx, target, s.now().Add(-time.Duration(hours)*time.Hour), maxHistory)
	if err != nil {
		return nil, err
	}
	out := make([]Point, 0, len(pts))
	for _, p := range pts {
		out = append(out, pointOf(p))
	}
	return out, nil
}

// DeleteMyData removes every stored point of userID (PRD 08).
func (s *Service) DeleteMyData(ctx context.Context, userID string) error {
	return s.controls.DeleteMyPoints(ctx, userID)
}
