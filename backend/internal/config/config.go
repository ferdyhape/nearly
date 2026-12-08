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
	// Addr is the address the HTTP server listens on, for example ":8080".
	Addr string
}

// Load reads the configuration from environment variables.
func Load() (Config, error) {
	addr := os.Getenv("NEARLY_ADDR")
	if addr == "" {
		addr = ":8080"
	}
	if _, _, err := net.SplitHostPort(addr); err != nil {
		return Config{}, fmt.Errorf("invalid NEARLY_ADDR %q: %w", addr, err)
	}
	return Config{Addr: addr}, nil
}
