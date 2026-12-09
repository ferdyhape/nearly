package profile

import (
	"bytes"
	"errors"
	"image"
	"image/color"
	"image/jpeg"
	"image/png"
	"strings"
	"testing"
)

func TestNormalizeName(t *testing.T) {
	tests := []struct {
		name    string
		in      string
		want    string
		wantErr bool
	}{
		{"plain", "Sari", "Sari", false},
		{"trimmed", "  Sari  ", "Sari", false},
		{"unicode", "Sárì 💜", "Sárì 💜", false},
		{"empty", "", "", true},
		{"blank", "   ", "", true},
		{"exactly 30", strings.Repeat("a", 30), strings.Repeat("a", 30), false},
		{"31 characters", strings.Repeat("a", 31), "", true},
		{"30 multibyte characters", strings.Repeat("é", 30), strings.Repeat("é", 30), false},
		{"control character", "Sa\x00ri", "", true},
		{"newline inside", "Sa\nri", "", true},
		{"invalid utf8", "Sa\xffri", "", true},
	}
	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			got, err := normalizeName(tc.in)
			if tc.wantErr {
				if !errors.Is(err, ErrInvalidName) {
					t.Fatalf("want ErrInvalidName, got %v", err)
				}
				return
			}
			if err != nil || got != tc.want {
				t.Fatalf("got %q, %v; want %q", got, err, tc.want)
			}
		})
	}
}

func encodeJPEG(t *testing.T, w, h int) []byte {
	t.Helper()
	img := image.NewRGBA(image.Rect(0, 0, w, h))
	for x := 0; x < w; x++ {
		for y := 0; y < h; y++ {
			img.Set(x, y, color.RGBA{R: uint8(x), G: uint8(y), B: 120, A: 255})
		}
	}
	var buf bytes.Buffer
	if err := jpeg.Encode(&buf, img, nil); err != nil {
		t.Fatal(err)
	}
	return buf.Bytes()
}

func TestNormalizePhoto(t *testing.T) {
	var pngBuf bytes.Buffer
	if err := png.Encode(&pngBuf, image.NewRGBA(image.Rect(0, 0, 8, 8))); err != nil {
		t.Fatal(err)
	}
	valid := encodeJPEG(t, 256, 256)
	truncated := valid[:len(valid)/2]

	tests := []struct {
		name    string
		in      []byte
		wantErr bool
	}{
		{"valid 256 px JPEG", valid, false},
		{"empty", nil, true},
		{"PNG", pngBuf.Bytes(), true},
		{"text", []byte("not an image"), true},
		{"truncated JPEG", truncated, true},
		{"too many pixels", encodeJPEG(t, maxPhotoSide+1, 8), true},
		{"over 200 KB", append(append([]byte{}, valid...), make([]byte, MaxPhotoBytes)...), true},
	}
	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			out, err := normalizePhoto(tc.in)
			if tc.wantErr {
				if !errors.Is(err, ErrInvalidPhoto) {
					t.Fatalf("want ErrInvalidPhoto, got %v", err)
				}
				return
			}
			if err != nil {
				t.Fatal(err)
			}
			if _, err := jpeg.Decode(bytes.NewReader(out)); err != nil {
				t.Fatalf("output is not a JPEG: %v", err)
			}
		})
	}
}
