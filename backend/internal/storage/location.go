package storage

import (
	"context"
	"database/sql"
	"errors"
	"time"
)

// LocationPoint is one recorded position of a user.
type LocationPoint struct {
	ID          int64
	Latitude    float64
	Longitude   float64
	AccuracyM   float32
	RecordedAt  time.Time
	BatteryPct  *int
	LastUsedAt  *time.Time
	Address     string
	AddressDone bool
}

// LocationStore holds the queries for the Location & Map module (PRD 02).
type LocationStore struct {
	db *sql.DB
}

// NewLocationStore builds a LocationStore over an open database connection.
func NewLocationStore(db *sql.DB) *LocationStore {
	return &LocationStore{db: db}
}

// InsertPoints stores points for userID under pairID in one transaction.
// A point already stored for the same user and time is ignored, so a retried
// upload is safe.
func (s *LocationStore) InsertPoints(ctx context.Context, pairID, userID string, points []LocationPoint) error {
	tx, err := s.db.BeginTx(ctx, nil)
	if err != nil {
		return err
	}
	defer func() { _ = tx.Rollback() }()

	stmt, err := tx.PrepareContext(ctx, `
		INSERT IGNORE INTO location_points
			(pair_id, user_id, latitude, longitude, accuracy_m, recorded_at, battery_pct, last_used_at)
		VALUES (?, ?, ?, ?, ?, ?, ?, ?)`)
	if err != nil {
		return err
	}
	defer func() { _ = stmt.Close() }()

	for _, p := range points {
		if _, err := stmt.ExecContext(ctx, pairID, userID, p.Latitude, p.Longitude, p.AccuracyM, p.RecordedAt, p.BatteryPct, p.LastUsedAt); err != nil {
			return err
		}
	}
	return tx.Commit()
}

const pointColumns = `lp.id, lp.latitude, lp.longitude, lp.accuracy_m, lp.recorded_at,
	lp.battery_pct, lp.last_used_at, COALESCE(lp.address, ''), lp.address_tried`

func scanPoint(row interface{ Scan(...any) error }) (LocationPoint, error) {
	var p LocationPoint
	var bat sql.NullInt64
	var used sql.NullTime
	err := row.Scan(&p.ID, &p.Latitude, &p.Longitude, &p.AccuracyM, &p.RecordedAt,
		&bat, &used, &p.Address, &p.AddressDone)
	if errors.Is(err, sql.ErrNoRows) {
		return LocationPoint{}, ErrNotFound
	}
	if err != nil {
		return LocationPoint{}, err
	}
	p.RecordedAt = p.RecordedAt.UTC()
	if bat.Valid {
		b := int(bat.Int64)
		p.BatteryPct = &b
	}
	if used.Valid {
		u := used.Time.UTC()
		p.LastUsedAt = &u
	}
	return p, nil
}

// LatestPoint returns the newest point of userID, or ErrNotFound.
func (s *LocationStore) LatestPoint(ctx context.Context, userID string) (LocationPoint, error) {
	return scanPoint(s.db.QueryRowContext(ctx,
		`SELECT `+pointColumns+` FROM location_points lp
		WHERE lp.user_id = ? ORDER BY lp.recorded_at DESC LIMIT 1`, userID))
}

// PointsSince returns the points of userID recorded at or after since,
// oldest first, at most limit.
func (s *LocationStore) PointsSince(ctx context.Context, userID string, since time.Time, limit int) ([]LocationPoint, error) {
	rows, err := s.db.QueryContext(ctx,
		`SELECT `+pointColumns+` FROM location_points lp
		WHERE lp.user_id = ? AND lp.recorded_at >= ? ORDER BY lp.recorded_at LIMIT ?`, userID, since, limit)
	if err != nil {
		return nil, err
	}
	defer func() { _ = rows.Close() }()
	var out []LocationPoint
	for rows.Next() {
		p, err := scanPoint(rows)
		if err != nil {
			return nil, err
		}
		out = append(out, p)
	}
	return out, rows.Err()
}

// SetAddress stores the looked-up address of a point; an empty address
// still marks the lookup as tried so a failure is not repeated.
func (s *LocationStore) SetAddress(ctx context.Context, pointID int64, address string) error {
	var a any
	if address != "" {
		a = address
	}
	_, err := s.db.ExecContext(ctx,
		`UPDATE location_points SET address = ?, address_tried = 1 WHERE id = ?`, a, pointID)
	return err
}

// DeleteExpiredPoints removes every point older than its pair's retention
// setting and returns how many were removed.
func (s *LocationStore) DeleteExpiredPoints(ctx context.Context) (int64, error) {
	res, err := s.db.ExecContext(ctx, `
		DELETE lp FROM location_points lp
		JOIN pairs p ON p.id = lp.pair_id
		WHERE lp.recorded_at < UTC_TIMESTAMP(3) - INTERVAL p.retention_days DAY`)
	if err != nil {
		return 0, err
	}
	return res.RowsAffected()
}
