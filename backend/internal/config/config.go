// Package config reads runtime settings from the environment.
// Secrets must come from the environment, never from code or the repository.
package config

import (
	"fmt"
	"net"
	"os"
)

// Config holds the settings the server needs to start.
type Config struct {
	// Addr is the address the HTTP server listens on, for example ":8085".
	Addr string
	// DatabaseURL is the go-sql-driver/mysql DSN for the backend's
	// database. Always read from the environment; never hold a default or
	// a value checked into the repository (engineering standard).
	DatabaseURL string
	// PhotoDir is the directory that holds profile photos, one JPEG file
	// per user (spec Decision #52).
	PhotoDir string
	// FCMCredentialsFile is the path to the Firebase service-account JSON
	// used to wake phones. Empty disables push (phones then only pull).
	FCMCredentialsFile string
	// LogDir is where daily log files are written; empty means stderr only.
	LogDir string
	// LiveStream turns on the optional server-sent live stream
	// (NEARLY_LIVE_STREAM=1). Off by default; polling is the fallback.
	LiveStream bool
	// ReleaseFile is the JSON file describing the newest APK
	// (NEARLY_APP_RELEASE_FILE). Empty leaves GET /app/version off.
	ReleaseFile string
	// SMTP* configure the mail server that sends sign-up and reset codes
	// (spec Decision #62). Empty SMTPHost leaves email sign-in off (503).
	SMTPHost, SMTPUsername, SMTPPassword, SMTPFromAddress, SMTPFromName string
	SMTPPort                                                           string
	// GoogleClientID is the OAuth Web client id the Google ID token must be
	// issued for. Empty leaves Google sign-in off (503).
	GoogleClientID string
}

// Load reads the configuration from environment variables.
func Load() (Config, error) {
	addr := os.Getenv("NEARLY_ADDR")
	if addr == "" {
		addr = ":8085"
	}
	if _, _, err := net.SplitHostPort(addr); err != nil {
		return Config{}, fmt.Errorf("invalid NEARLY_ADDR %q: %w", addr, err)
	}

	databaseURL := os.Getenv("DATABASE_URL")
	if databaseURL == "" {
		return Config{}, fmt.Errorf("DATABASE_URL is required")
	}

	photoDir := os.Getenv("NEARLY_PHOTO_DIR")
	if photoDir == "" {
		photoDir = "photos"
	}

	logDir := os.Getenv("NEARLY_LOG_DIR")
	if logDir == "" {
		logDir = "logs"
	}

	smtpPort := os.Getenv("SMTP_PORT")
	if smtpPort == "" {
		smtpPort = "587"
	}
	fromName := os.Getenv("SMTP_FROM_NAME")
	if fromName == "" {
		fromName = "Nearly"
	}

	return Config{Addr: addr, DatabaseURL: databaseURL, PhotoDir: photoDir, FCMCredentialsFile: os.Getenv("FCM_SERVICE_ACCOUNT_FILE"), LogDir: logDir, LiveStream: os.Getenv("NEARLY_LIVE_STREAM") == "1", ReleaseFile: os.Getenv("NEARLY_APP_RELEASE_FILE"),
		SMTPHost: os.Getenv("SMTP_HOST"), SMTPPort: smtpPort, SMTPUsername: os.Getenv("SMTP_USERNAME"), SMTPPassword: os.Getenv("SMTP_PASSWORD"),
		SMTPFromAddress: os.Getenv("SMTP_FROM_ADDRESS"), SMTPFromName: fromName, GoogleClientID: os.Getenv("GOOGLE_CLIENT_ID")}, nil
}
