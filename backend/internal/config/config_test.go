package config

import "testing"

func TestLoadDefault(t *testing.T) {
	t.Setenv("NEARLY_ADDR", "")
	cfg, err := Load()
	if err != nil {
		t.Fatal(err)
	}
	if cfg.Addr != ":8080" {
		t.Fatalf("Addr = %q, want :8080", cfg.Addr)
	}
}

func TestLoadFromEnv(t *testing.T) {
	t.Setenv("NEARLY_ADDR", "127.0.0.1:9000")
	cfg, err := Load()
	if err != nil {
		t.Fatal(err)
	}
	if cfg.Addr != "127.0.0.1:9000" {
		t.Fatalf("Addr = %q", cfg.Addr)
	}
}

func TestLoadRejectsInvalid(t *testing.T) {
	t.Setenv("NEARLY_ADDR", "not-an-address")
	if _, err := Load(); err == nil {
		t.Fatal("expected an error for an invalid address")
	}
}
