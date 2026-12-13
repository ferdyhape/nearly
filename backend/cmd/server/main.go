// Command server runs the Nearly backend.
package main

import (
	"context"
	"errors"
	"log"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/applog"
	"github.com/ferdyhape/nearly/backend/internal/auth"
	"github.com/ferdyhape/nearly/backend/internal/config"
	"github.com/ferdyhape/nearly/backend/internal/httpapi"
	"github.com/ferdyhape/nearly/backend/internal/location"
	"github.com/ferdyhape/nearly/backend/internal/pairing"
	"github.com/ferdyhape/nearly/backend/internal/profile"
	"github.com/ferdyhape/nearly/backend/internal/push"
	"github.com/ferdyhape/nearly/backend/internal/storage"
)

// logKeepDays is how long daily log files are kept (spec Decision #56).
const logKeepDays = 7

// purgeLoop removes location points past the retention setting once an hour
// (spec Decisions #4, #9, #15). It is server-side housekeeping, not polling
// by a client.
func purgeLoop(svc *location.Service) {
	for {
		if n, err := svc.PurgeExpired(context.Background()); err != nil {
			log.Printf("purge locations: %v", err)
		} else if n > 0 {
			log.Printf("purged %d expired location points", n)
		}
		time.Sleep(time.Hour)
	}
}

func main() {
	cfg, err := config.Load()
	if err != nil {
		log.Fatalf("config: %v", err)
	}
	if err := applog.Setup(cfg.LogDir, logKeepDays); err != nil {
		log.Fatalf("log dir: %v", err)
	}
	db, err := storage.Open(context.Background(), cfg.DatabaseURL)
	if err != nil {
		log.Fatalf("database: %v", err)
	}
	defer func() { _ = db.Close() }()
	if err := storage.Migrate(db); err != nil {
		log.Fatalf("migrate: %v", err)
	}

	pairingStore := storage.NewPairingStore(db)
	pairingService := pairing.NewService(pairingStore)
	locationService := location.NewService(pairingStore, storage.NewLocationStore(db), storage.NewControlsStore(db), location.NewNominatim())
	if cfg.FCMCredentialsFile != "" {
		raw, err := os.ReadFile(cfg.FCMCredentialsFile)
		if err != nil {
			log.Fatalf("fcm credentials: %v", err)
		}
		fcm, err := push.NewFCM(raw)
		if err != nil {
			log.Fatalf("fcm: %v", err)
		}
		locationService.SetWaker(fcm)
		log.Printf("push wake-ups enabled")
	} else {
		log.Printf("push wake-ups disabled (FCM_SERVICE_ACCOUNT_FILE not set)")
	}
	photoStore, err := storage.NewPhotoStore(cfg.PhotoDir)
	if err != nil {
		log.Fatalf("photos: %v", err)
	}
	profileService := profile.NewService(storage.NewProfileStore(db), photoStore)

	go purgeLoop(locationService)

	var apiOpts []httpapi.Option
	if cfg.LiveStream {
		apiOpts = append(apiOpts, httpapi.WithLiveStream())
		log.Printf("live stream enabled")
	}
	if cfg.ReleaseFile != "" {
		apiOpts = append(apiOpts, httpapi.WithAppRelease(cfg.ReleaseFile))
		log.Printf("app version endpoint enabled")
	}
	var mailer auth.Mailer
	if cfg.SMTPHost != "" && cfg.SMTPFromAddress != "" {
		mailer = &auth.SMTPMailer{Host: cfg.SMTPHost, Port: cfg.SMTPPort, Username: cfg.SMTPUsername, Password: cfg.SMTPPassword, FromAddress: cfg.SMTPFromAddress, FromName: cfg.SMTPFromName}
	} else {
		log.Printf("email sign-in disabled (SMTP_HOST / SMTP_FROM_ADDRESS not set)")
	}
	var google auth.GoogleVerifier
	if cfg.GoogleClientID != "" {
		google = auth.NewGoogleTokenInfo(cfg.GoogleClientID)
	} else {
		log.Printf("google sign-in disabled (GOOGLE_CLIENT_ID not set)")
	}
	apiOpts = append(apiOpts, httpapi.WithAuth(auth.NewService(pairingStore, pairingService, mailer, google)))
	srv := &http.Server{
		Addr:              cfg.Addr,
		Handler:           httpapi.NewHandler(pairingService, locationService, profileService, apiOpts...),
		ReadHeaderTimeout: 5 * time.Second,
	}

	ctx, stop := signal.NotifyContext(context.Background(), syscall.SIGINT, syscall.SIGTERM)
	defer stop()

	go func() {
		log.Printf("listening on %s", cfg.Addr)
		if err := srv.ListenAndServe(); err != nil && !errors.Is(err, http.ErrServerClosed) {
			log.Fatalf("server: %v", err)
		}
	}()

	<-ctx.Done()
	shutdownCtx, cancel := context.WithTimeout(context.Background(), 10*time.Second)
	defer cancel()
	if err := srv.Shutdown(shutdownCtx); err != nil {
		log.Fatalf("shutdown: %v", err)
	}
}
