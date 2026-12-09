package storage

import (
	"context"
	"database/sql"
	"errors"
	"time"
)

// LocationPoint is one recorded position of a user.
type LocationPoint struct {
	Latitude   float64
	Longitude  float64
	AccuracyM  float32
	RecordedAt time.Time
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
		INSERT IGNORE INTO location_points (pair_id, user_id, latitude, longitude, accuracy_m, recorded_at)
		VALUES (?, ?, ?, ?, ?, ?)`)
	if err != nil {
		return err
	}
	defer func() { _ = stmt.Close() }()

	for _, p := range points {
		if _, err := stmt.ExecContext(ctx, pairID, userID, p.Latitude, p.Longitude, p.AccuracyM, p.RecordedAt); err != nil {
			return err
		}
	}
	return tx.Commit()
}

// LatestPartnerPoint returns the newest point of the other member of
// userID's active pair, or ErrNotFound when the user is not paired or the
// partner has not shared a point yet.
func (s *LocationStore) LatestPartnerPoint(ctx context.Context, userID string) (LocationPoint, error) {
	var p LocationPoint
	err := s.db.QueryRowContext(ctx, `
		SELECT lp.latitude, lp.longitude, lp.accuracy_m, lp.recorded_at
		FROM location_points lp
		JOIN pairs p ON p.id = lp.pair_id AND p.unlinked_at IS NULL
		JOIN pair_members me ON me.pair_id = p.id AND me.user_id = ?
		WHERE lp.user_id <> ?
		  AND lp.pair_id = p.id
		ORDER BY lp.recorded_at DESC
		LIMIT 1`, userID, userID).Scan(&p.Latitude, &p.Longitude, &p.AccuracyM, &p.RecordedAt)
	if errors.Is(err, sql.ErrNoRows) {
		return LocationPoint{}, ErrNotFound
	}
	return p, err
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
