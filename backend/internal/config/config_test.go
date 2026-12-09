package config

import "testing"

func TestLoadDefault(t *testing.T) {
	t.Setenv("NEARLY_ADDR", "")
	t.Setenv("DATABASE_URL", "user:pass@tcp(127.0.0.1:3306)/nearly_test")
	cfg, err := Load()
	if err != nil {
		t.Fatal(err)
	}
	if cfg.Addr != ":8085" {
		t.Fatalf("Addr = %q, want :8085", cfg.Addr)
	}
}

func TestLoadFromEnv(t *testing.T) {
	t.Setenv("NEARLY_ADDR", "127.0.0.1:9000")
	t.Setenv("DATABASE_URL", "user:pass@tcp(127.0.0.1:3306)/nearly_test")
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
	t.Setenv("DATABASE_URL", "user:pass@tcp(127.0.0.1:3306)/nearly_test")
	if _, err := Load(); err == nil {
		t.Fatal("expected an error for an invalid address")
	}
}

func TestLoadRequiresDatabaseURL(t *testing.T) {
	t.Setenv("NEARLY_ADDR", "")
	t.Setenv("DATABASE_URL", "")
	if _, err := Load(); err == nil {
		t.Fatal("expected an error when DATABASE_URL is missing")
	}
}
