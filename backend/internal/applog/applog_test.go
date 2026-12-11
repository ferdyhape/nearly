package applog

import (
	"os"
	"path/filepath"
	"testing"
	"time"
)

func TestPrunesOldDailyFilesOnly(t *testing.T) {
	dir := t.TempDir()
	for _, name := range []string{"nearly-2026-12-01.log", "nearly-2026-12-05.log", "other.txt"} {
		if err := os.WriteFile(filepath.Join(dir, name), []byte("x"), 0o600); err != nil {
			t.Fatal(err)
		}
	}
	w, err := New(dir, 7)
	if err != nil {
		t.Fatal(err)
	}
	defer func() { _ = w.Close() }()
	w.now = func() time.Time { return time.Date(2026, 12, 10, 12, 0, 0, 0, time.UTC) }
	if _, err := w.Write([]byte("hello\n")); err != nil {
		t.Fatal(err)
	}

	for name, want := range map[string]bool{
		"nearly-2026-12-01.log": false, // 9 days old
		"nearly-2026-12-05.log": true,  // 5 days old
		"nearly-2026-12-10.log": true,  // today
		"other.txt":             true,  // not ours
	} {
		_, err := os.Stat(filepath.Join(dir, name))
		if (err == nil) != want {
			t.Errorf("%s exists=%v, want %v", name, err == nil, want)
		}
	}
}
