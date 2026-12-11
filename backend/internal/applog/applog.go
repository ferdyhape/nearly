// Package applog writes the server log to one file per day and deletes
// files older than the retention window (spec Decision #56). It keeps no
// request bodies or coordinates; callers decide what to log.
package applog

import (
	"fmt"
	"io"
	"log"
	"os"
	"path/filepath"
	"strings"
	"sync"
	"time"
)

const (
	filePrefix = "nearly-"
	fileSuffix = ".log"
	dayLayout  = "2006-01-02"
)

// Writer appends to dir/nearly-YYYY-MM-DD.log, switching file at midnight
// (server local time) and pruning files older than keepDays.
type Writer struct {
	dir      string
	keepDays int
	now      func() time.Time

	mu   sync.Mutex
	day  string
	file *os.File
}

// Setup sends the standard logger to stderr and, when dir is not empty, to
// the daily files as well.
func Setup(dir string, keepDays int) error {
	if dir == "" {
		return nil
	}
	w, err := New(dir, keepDays)
	if err != nil {
		return err
	}
	log.SetOutput(io.MultiWriter(os.Stderr, w))
	return nil
}

// New creates the log directory and returns a Writer.
func New(dir string, keepDays int) (*Writer, error) {
	if err := os.MkdirAll(dir, 0o750); err != nil {
		return nil, fmt.Errorf("create log dir: %w", err)
	}
	return &Writer{dir: dir, keepDays: keepDays, now: time.Now}, nil
}

// Write implements io.Writer.
func (w *Writer) Write(p []byte) (int, error) {
	w.mu.Lock()
	defer w.mu.Unlock()
	if err := w.rotate(); err != nil {
		return 0, err
	}
	return w.file.Write(p)
}

// Close closes the current file.
func (w *Writer) Close() error {
	w.mu.Lock()
	defer w.mu.Unlock()
	if w.file == nil {
		return nil
	}
	err := w.file.Close()
	w.file = nil
	return err
}

func (w *Writer) rotate() error {
	today := w.now().Format(dayLayout)
	if w.file != nil && w.day == today {
		return nil
	}
	if w.file != nil {
		_ = w.file.Close()
	}
	f, err := os.OpenFile(filepath.Join(w.dir, filePrefix+today+fileSuffix), os.O_APPEND|os.O_CREATE|os.O_WRONLY, 0o640)
	if err != nil {
		w.file = nil
		return err
	}
	w.file, w.day = f, today
	w.prune()
	return nil
}

// prune removes daily files older than keepDays. Files that do not match the
// naming pattern are never touched.
func (w *Writer) prune() {
	entries, err := os.ReadDir(w.dir)
	if err != nil {
		return
	}
	cutoff := w.now().AddDate(0, 0, -w.keepDays).Format(dayLayout)
	for _, e := range entries {
		name := e.Name()
		if !strings.HasPrefix(name, filePrefix) || !strings.HasSuffix(name, fileSuffix) {
			continue
		}
		day := strings.TrimSuffix(strings.TrimPrefix(name, filePrefix), fileSuffix)
		if _, err := time.Parse(dayLayout, day); err != nil {
			continue
		}
		if day < cutoff {
			_ = os.Remove(filepath.Join(w.dir, name))
		}
	}
}
