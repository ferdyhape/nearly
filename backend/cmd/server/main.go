// Command server runs the Nearly backend.
package main

import (
	"context"
	"errors"
	"log"
	"net/http"
	"os/signal"
	"syscall"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/config"
	"github.com/ferdyhape/nearly/backend/internal/httpapi"
	"github.com/ferdyhape/nearly/backend/internal/pairing"
	"github.com/ferdyhape/nearly/backend/internal/storage"
)

func main() {
	cfg, err := config.Load()
	if err != nil {
		log.Fatalf("config: %v", err)
	}

	db, err := storage.Open(context.Background(), cfg.DatabaseURL)
	if err != nil {
		log.Fatalf("database: %v", err)
	}
	defer func() { _ = db.Close() }()
	if err := storage.Migrate(db); err != nil {
		log.Fatalf("migrate: %v", err)
	}

	pairingService := pairing.NewService(storage.NewPairingStore(db))

	srv := &http.Server{
		Addr:              cfg.Addr,
		Handler:           httpapi.NewHandler(pairingService),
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
