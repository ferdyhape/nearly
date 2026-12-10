package httpapi

import (
	"bytes"
	"image"
	"image/jpeg"
	"io"
	"net/http"
	"testing"
)

func testJPEG(t *testing.T) []byte {
	t.Helper()
	var buf bytes.Buffer
	if err := jpeg.Encode(&buf, image.NewRGBA(image.Rect(0, 0, 64, 64)), nil); err != nil {
		t.Fatal(err)
	}
	return buf.Bytes()
}

// raw sends a non-JSON body and returns the status, content type and body.
func (e *flowEnv) raw(method, path, token string, body []byte) (int, string, []byte) {
	e.t.Helper()
	req, err := http.NewRequest(method, e.server.URL+path, bytes.NewReader(body))
	if err != nil {
		e.t.Fatal(err)
	}
	req.Header.Set("Authorization", "Bearer "+token)
	res, err := http.DefaultClient.Do(req)
	if err != nil {
		e.t.Fatalf("%s %s: %v", method, path, err)
	}
	defer func() { _ = res.Body.Close() }()
	out, _ := io.ReadAll(res.Body)
	return res.StatusCode, res.Header.Get("Content-Type"), out
}

func TestFlowProfileNameAndPhoto(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.pairTwo()

	if status, body := e.call(http.MethodGet, "/profile/me", a.token, nil); status != http.StatusOK || body["name"] != "" {
		t.Fatalf("new profile: %d %v, want 200 and an empty name", status, body)
	}
	for _, bad := range []string{"", "   ", "ABCDEFGHIJKLMNOPQRSTUVWXYZ01234"} {
		if status, _ := e.call(http.MethodPut, "/profile/me", a.token, map[string]string{"name": bad}); status != http.StatusBadRequest {
			t.Fatalf("name %q: %d, want 400", bad, status)
		}
	}
	if status, _ := e.call(http.MethodPut, "/profile/me", a.token, map[string]string{"name": "  Sari "}); status != http.StatusNoContent {
		t.Fatalf("set name: %d, want 204", status)
	}

	status, body := e.call(http.MethodGet, "/profile/partner", b.token, nil)
	if status != http.StatusOK || body["name"] != "Sari" || body["photo_version"].(float64) != 0 {
		t.Fatalf("partner profile: %d %v", status, body)
	}
	if status, _, _ := e.raw(http.MethodGet, "/profile/partner/photo", b.token, nil); status != http.StatusNotFound {
		t.Fatalf("photo before upload: %d, want 404", status)
	}

	if status, _, _ := e.raw(http.MethodPut, "/profile/photo", a.token, []byte("not a jpeg")); status != http.StatusBadRequest {
		t.Fatalf("non-JPEG: %d, want 400", status)
	}
	if status, _, _ := e.raw(http.MethodPut, "/profile/photo", a.token, make([]byte, 201<<10)); status != http.StatusRequestEntityTooLarge {
		t.Fatalf("oversized: %d, want 413", status)
	}
	if status, _, _ := e.raw(http.MethodPut, "/profile/photo", a.token, testJPEG(t)); status != http.StatusNoContent {
		t.Fatalf("upload: %d, want 204", status)
	}

	status, body = e.call(http.MethodGet, "/profile/partner", b.token, nil)
	if status != http.StatusOK || body["photo_version"].(float64) == 0 {
		t.Fatalf("partner profile after upload: %d %v", status, body)
	}
	status, contentType, data := e.raw(http.MethodGet, "/profile/partner/photo", b.token, nil)
	if status != http.StatusOK || contentType != "image/jpeg" {
		t.Fatalf("partner photo: %d %s", status, contentType)
	}
	if _, err := jpeg.Decode(bytes.NewReader(data)); err != nil {
		t.Fatalf("served photo is not a JPEG: %v", err)
	}

	if status, _, _ := e.raw(http.MethodDelete, "/profile/photo", a.token, nil); status != http.StatusNoContent {
		t.Fatalf("delete photo: %d, want 204", status)
	}
	if status, _, _ := e.raw(http.MethodGet, "/profile/partner/photo", b.token, nil); status != http.StatusNotFound {
		t.Fatalf("photo after delete: %d, want 404", status)
	}
}

func TestFlowProfileIsPairScoped(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.pairTwo()
	outsider := e.newAccount()

	if status, _ := e.call(http.MethodPut, "/profile/me", a.token, map[string]string{"name": "Sari"}); status != http.StatusNoContent {
		t.Fatalf("set name: %d", status)
	}
	if status, _, _ := e.raw(http.MethodPut, "/profile/photo", a.token, testJPEG(t)); status != http.StatusNoContent {
		t.Fatalf("upload: %d", status)
	}

	if status, _ := e.call(http.MethodGet, "/profile/partner", outsider.token, nil); status != http.StatusNotFound {
		t.Fatalf("outsider partner profile: %d, want 404", status)
	}
	if status, _, _ := e.raw(http.MethodGet, "/profile/partner/photo", outsider.token, nil); status != http.StatusNotFound {
		t.Fatalf("outsider partner photo: %d, want 404", status)
	}
	if status, _ := e.call(http.MethodGet, "/profile/me", "", nil); status != http.StatusUnauthorized {
		t.Fatalf("no token: %d, want 401", status)
	}

	// After unlinking, the former partner can no longer read the profile.
	if status, _ := e.call(http.MethodDelete, "/pairs/me", a.token, nil); status != http.StatusNoContent {
		t.Fatalf("unlink: %d", status)
	}
	if status, _ := e.call(http.MethodGet, "/profile/partner", b.token, nil); status != http.StatusNotFound {
		t.Fatalf("after unlink: %d, want 404", status)
	}
}
