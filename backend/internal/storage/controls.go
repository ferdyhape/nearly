package storage

import (
	"context"
	"database/sql"
	"errors"
	"time"
)

// ControlsStore holds the pair-level state: partner lookup, pause (PRD 08),
// live window (PRD 04) and the inbox of waiting messages (PRD 03).
type ControlsStore struct {
	db *sql.DB
}

// NewControlsStore builds a ControlsStore.
func NewControlsStore(db *sql.DB) *ControlsStore { return &ControlsStore{db: db} }

// Partner is the other member of a user's active pair.
type Partner struct {
	PairID string
	UserID string
}

// PartnerOf returns the active pair and partner of userID, or ErrNotFound.
func (s *ControlsStore) PartnerOf(ctx context.Context, userID string) (Partner, error) {
	var p Partner
	err := s.db.QueryRowContext(ctx, `
		SELECT p.id, other.user_id
		FROM pair_members me
		JOIN pairs p ON p.id = me.pair_id AND p.unlinked_at IS NULL
		JOIN pair_members other ON other.pair_id = p.id AND other.user_id <> me.user_id
		WHERE me.user_id = ?`, userID).Scan(&p.PairID, &p.UserID)
	if errors.Is(err, sql.ErrNoRows) {
		return Partner{}, ErrNotFound
	}
	return p, err
}

// PauseState is whether a user is sharing. Until is nil for a manual pause.
type PauseState struct {
	Paused bool
	Until  *time.Time
}

// Pause reads the effective pause state of userID; a timed pause that has
// passed counts as not paused.
func (s *ControlsStore) Pause(ctx context.Context, userID string) (PauseState, error) {
	var paused bool
	var until sql.NullTime
	err := s.db.QueryRowContext(ctx,
		`SELECT paused, paused_until FROM users WHERE id = ?`, userID).Scan(&paused, &until)
	if err != nil {
		return PauseState{}, err
	}
	st := PauseState{Paused: paused}
	if until.Valid {
		t := until.Time.UTC()
		st.Until = &t
		if !t.After(time.Now()) {
			st.Paused = false
		}
	}
	return st, nil
}

// SetPause stores a pause; until nil means until turned back on.
func (s *ControlsStore) SetPause(ctx context.Context, userID string, paused bool, until *time.Time) error {
	_, err := s.db.ExecContext(ctx,
		`UPDATE users SET paused = ?, paused_until = ? WHERE id = ?`, paused, until, userID)
	return err
}

// Retention returns the retention days of the pair of userID.
func (s *ControlsStore) Retention(ctx context.Context, userID string) (int, error) {
	var days int
	err := s.db.QueryRowContext(ctx, `
		SELECT p.retention_days FROM pair_members me
		JOIN pairs p ON p.id = me.pair_id AND p.unlinked_at IS NULL
		WHERE me.user_id = ?`, userID).Scan(&days)
	if errors.Is(err, sql.ErrNoRows) {
		return 30, nil
	}
	return days, err
}

// SetRetention stores the retention days of an active pair.
func (s *ControlsStore) SetRetention(ctx context.Context, pairID string, days int) error {
	_, err := s.db.ExecContext(ctx, `UPDATE pairs SET retention_days = ? WHERE id = ?`, days, pairID)
	return err
}

// LiveUntil returns when the live window of userID ends, zero when none.
func (s *ControlsStore) LiveUntil(ctx context.Context, userID string) (time.Time, error) {
	var t sql.NullTime
	err := s.db.QueryRowContext(ctx, `SELECT live_until FROM users WHERE id = ?`, userID).Scan(&t)
	if err != nil || !t.Valid {
		return time.Time{}, err
	}
	return t.Time.UTC(), nil
}

// StartLive opens a live window for userID unless one is already active. It
// reports whether it started one (spec Decision #38).
func (s *ControlsStore) StartLive(ctx context.Context, userID string, until time.Time) (bool, error) {
	res, err := s.db.ExecContext(ctx, `
		UPDATE users SET live_until = ?
		WHERE id = ? AND (live_until IS NULL OR live_until <= UTC_TIMESTAMP(3))`, until, userID)
	if err != nil {
		return false, err
	}
	n, err := res.RowsAffected()
	return n > 0, err
}

// StopLive closes the live window of userID. It is safe when none is open.
func (s *ControlsStore) StopLive(ctx context.Context, userID string) error {
	_, err := s.db.ExecContext(ctx, `UPDATE users SET live_until = NULL WHERE id = ?`, userID)
	return err
}

// UserSettings is the per-account preferences stored on the server.
type UserSettings struct {
	NotifyArrive  bool
	NotifyLeave   bool
	NotifyBattery bool
	NotifyLive    bool
	LowBatteryPct int
}

// Settings reads the settings of userID.
func (s *ControlsStore) Settings(ctx context.Context, userID string) (UserSettings, error) {
	var u UserSettings
	err := s.db.QueryRowContext(ctx, `
		SELECT notify_arrive, notify_leave, notify_battery, notify_live, low_battery_pct
		FROM users WHERE id = ?`, userID).
		Scan(&u.NotifyArrive, &u.NotifyLeave, &u.NotifyBattery, &u.NotifyLive, &u.LowBatteryPct)
	return u, err
}

// SetSettings stores the settings of userID.
func (s *ControlsStore) SetSettings(ctx context.Context, userID string, u UserSettings) error {
	_, err := s.db.ExecContext(ctx, `
		UPDATE users SET notify_arrive = ?, notify_leave = ?, notify_battery = ?,
			notify_live = ?, low_battery_pct = ? WHERE id = ?`,
		u.NotifyArrive, u.NotifyLeave, u.NotifyBattery, u.NotifyLive, u.LowBatteryPct, userID)
	return err
}

// Place is one saved place of a pair.
type Place struct {
	ID        string
	Name      string
	Latitude  float64
	Longitude float64
	RadiusM   int
	Icon      string
	CreatedBy string
}

// ListPlaces returns the places of a pair, oldest first.
func (s *ControlsStore) ListPlaces(ctx context.Context, pairID string) ([]Place, error) {
	rows, err := s.db.QueryContext(ctx, `
		SELECT id, name, latitude, longitude, radius_m, COALESCE(icon, ''), created_by FROM places
		WHERE pair_id = ? ORDER BY created_at, id`, pairID)
	if err != nil {
		return nil, err
	}
	defer func() { _ = rows.Close() }()
	var out []Place
	for rows.Next() {
		var p Place
		if err := rows.Scan(&p.ID, &p.Name, &p.Latitude, &p.Longitude, &p.RadiusM, &p.Icon, &p.CreatedBy); err != nil {
			return nil, err
		}
		out = append(out, p)
	}
	return out, rows.Err()
}

// PlaceByID returns one place of a pair, or ErrNotFound.
func (s *ControlsStore) PlaceByID(ctx context.Context, pairID, id string) (Place, error) {
	var p Place
	err := s.db.QueryRowContext(ctx, `
		SELECT id, name, latitude, longitude, radius_m, COALESCE(icon, ''), created_by FROM places
		WHERE pair_id = ? AND id = ?`, pairID, id).Scan(&p.ID, &p.Name, &p.Latitude, &p.Longitude, &p.RadiusM, &p.Icon, &p.CreatedBy)
	if errors.Is(err, sql.ErrNoRows) {
		return Place{}, ErrNotFound
	}
	return p, err
}

// SetPresence records the latest event of a user at a place and reports
// whether it differs from the one stored before (a first event counts as new).
func (s *ControlsStore) SetPresence(ctx context.Context, userID, placeID, event string) (bool, error) {
	var prev string
	err := s.db.QueryRowContext(ctx, `
		SELECT event FROM place_presence WHERE user_id = ? AND place_id = ?`, userID, placeID).Scan(&prev)
	if err != nil && !errors.Is(err, sql.ErrNoRows) {
		return false, err
	}
	if err == nil && prev == event {
		return false, nil
	}
	_, err = s.db.ExecContext(ctx, `
		INSERT INTO place_presence (user_id, place_id, event) VALUES (?, ?, ?)
		ON DUPLICATE KEY UPDATE event = VALUES(event), updated_at = CURRENT_TIMESTAMP(3)`, userID, placeID, event)
	return err == nil, err
}

// CountPlaces returns how many places a pair has.
func (s *ControlsStore) CountPlaces(ctx context.Context, pairID string) (int, error) {
	var n int
	err := s.db.QueryRowContext(ctx, `SELECT COUNT(*) FROM places WHERE pair_id = ?`, pairID).Scan(&n)
	return n, err
}

// InsertPlace stores a new place.
func (s *ControlsStore) InsertPlace(ctx context.Context, pairID, userID string, p Place) error {
	_, err := s.db.ExecContext(ctx, `
		INSERT INTO places (id, pair_id, name, latitude, longitude, 		radius_m, icon, created_by)
				VALUES (?, ?, ?, ?, ?, ?, NULLIF(?, ''), ?)`, p.ID, pairID, p.Name, p.Latitude, p.Longitude, p.RadiusM, p.Icon, userID)
	return err
}

// UpdatePlace changes a place; ErrNotFound when it is not in the pair.
func (s *ControlsStore) UpdatePlace(ctx context.Context, pairID string, p Place) error {
	res, err := s.db.ExecContext(ctx, `
		UPDATE places SET name = ?, latitude = ?, longitude = ?, 		radius_m = ?, icon = NULLIF(?, '')
				WHERE pair_id = ? AND id = ?`, p.Name, p.Latitude, p.Longitude, p.RadiusM, p.Icon, pairID, p.ID)
	return affectedOrNotFound(res, err)
}

// DeletePlace removes a place; ErrNotFound when it is not in the pair.
func (s *ControlsStore) DeletePlace(ctx context.Context, pairID, id string) error {
	res, err := s.db.ExecContext(ctx, `DELETE FROM places WHERE pair_id = ? AND id = ?`, pairID, id)
	if err == nil {
		_, _ = s.db.ExecContext(ctx, `DELETE FROM place_presence WHERE place_id = ?`, id)
	}
	return affectedOrNotFound(res, err)
}

func affectedOrNotFound(res sql.Result, err error) error {
	if err != nil {
		return err
	}
	n, err := res.RowsAffected()
	if err != nil {
		return err
	}
	if n == 0 {
		return ErrNotFound
	}
	return nil
}

// InboxItem is one message waiting for a phone.
type InboxItem struct {
	ID        int64
	Kind      string
	Body      string
	CreatedAt time.Time
}

// AddInbox queues a message for userID.
func (s *ControlsStore) AddInbox(ctx context.Context, userID, kind, body string) error {
	_, err := s.db.ExecContext(ctx,
		`INSERT INTO inbox (user_id, kind, body) VALUES (?, ?, ?)`, userID, kind, body)
	return err
}

// Inbox returns the waiting messages of userID, oldest first.
func (s *ControlsStore) Inbox(ctx context.Context, userID string) ([]InboxItem, error) {
	rows, err := s.db.QueryContext(ctx, `
		SELECT id, kind, body, created_at FROM inbox
		WHERE user_id = ? ORDER BY id LIMIT 50`, userID)
	if err != nil {
		return nil, err
	}
	defer func() { _ = rows.Close() }()
	var out []InboxItem
	for rows.Next() {
		var i InboxItem
		if err := rows.Scan(&i.ID, &i.Kind, &i.Body, &i.CreatedAt); err != nil {
			return nil, err
		}
		i.CreatedAt = i.CreatedAt.UTC()
		out = append(out, i)
	}
	return out, rows.Err()
}

// AckInbox deletes the messages of userID up to and including upToID.
func (s *ControlsStore) AckInbox(ctx context.Context, userID string, upToID int64) error {
	_, err := s.db.ExecContext(ctx, `DELETE FROM inbox WHERE user_id = ? AND id <= ?`, userID, upToID)
	return err
}

// SetPushToken stores the FCM token of userID, replacing any older one.
func (s *ControlsStore) SetPushToken(ctx context.Context, userID, token string) error {
	_, err := s.db.ExecContext(ctx, `
		INSERT INTO push_tokens (user_id, token) VALUES (?, ?)
		ON DUPLICATE KEY UPDATE token = VALUES(token)`, userID, token)
	return err
}

// PushToken returns the FCM token of userID, or ErrNotFound.
func (s *ControlsStore) PushToken(ctx context.Context, userID string) (string, error) {
	var token string
	err := s.db.QueryRowContext(ctx, `SELECT token FROM push_tokens WHERE user_id = ?`, userID).Scan(&token)
	if errors.Is(err, sql.ErrNoRows) {
		return "", ErrNotFound
	}
	return token, err
}

// DeletePushToken removes the token of userID; when token is not empty only
// that exact token is removed (FCM reported it as no longer valid).
func (s *ControlsStore) DeletePushToken(ctx context.Context, userID, token string) error {
	if token == "" {
		_, err := s.db.ExecContext(ctx, `DELETE FROM push_tokens WHERE user_id = ?`, userID)
		return err
	}
	_, err := s.db.ExecContext(ctx, `DELETE FROM push_tokens WHERE user_id = ? AND token = ?`, userID, token)
	return err
}

// DeleteMyPoints removes every stored point of userID (PRD 08 delete data).
func (s *ControlsStore) DeleteMyPoints(ctx context.Context, userID string) error {
	_, err := s.db.ExecContext(ctx, `DELETE FROM location_points WHERE user_id = ?`, userID)
	return err
}
