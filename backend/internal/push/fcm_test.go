package push

import (
	"context"
	"crypto/rand"
	"crypto/rsa"
	"crypto/x509"
	"encoding/json"
	"encoding/pem"
	"errors"
	"net/http"
	"net/http/httptest"
	"testing"
)

func testFCM(t *testing.T, fcmStatus int) (*FCM, *map[string]any) {
	t.Helper()
	key, err := rsa.GenerateKey(rand.Reader, 2048)
	if err != nil {
		t.Fatal(err)
	}
	der, _ := x509.MarshalPKCS8PrivateKey(key)
	pemKey := pem.EncodeToMemory(&pem.Block{Type: "PRIVATE KEY", Bytes: der})

	var sent map[string]any
	mux := http.NewServeMux()
	mux.HandleFunc("/token", func(w http.ResponseWriter, _ *http.Request) {
		_, _ = w.Write([]byte(`{"access_token":"abc","expires_in":3600}`))
	})
	mux.HandleFunc("/send", func(w http.ResponseWriter, r *http.Request) {
		if r.Header.Get("Authorization") != "Bearer abc" {
			t.Errorf("missing bearer token")
		}
		_ = json.NewDecoder(r.Body).Decode(&sent)
		w.WriteHeader(fcmStatus)
	})
	srv := httptest.NewServer(mux)
	t.Cleanup(srv.Close)

	raw, _ := json.Marshal(map[string]string{
		"project_id": "p", "client_email": "a@b.c", "private_key": string(pemKey), "token_uri": srv.URL + "/token",
	})
	f, err := NewFCM(raw)
	if err != nil {
		t.Fatal(err)
	}
	f.sendURL = srv.URL + "/send"
	return f, &sent
}

func TestWakeSendsDataOnlyMessage(t *testing.T) {
	f, sent := testFCM(t, http.StatusOK)
	if err := f.Wake(context.Background(), "tok"); err != nil {
		t.Fatal(err)
	}
	msg := (*sent)["message"].(map[string]any)
	if _, has := msg["notification"]; has {
		t.Fatal("wake message must not carry a notification or content")
	}
	if msg["token"] != "tok" || msg["data"].(map[string]any)["wake"] != "1" {
		t.Fatalf("unexpected message: %v", msg)
	}
}

func TestWakeReportsInvalidToken(t *testing.T) {
	f, _ := testFCM(t, http.StatusNotFound)
	if err := f.Wake(context.Background(), "tok"); !errors.Is(err, ErrTokenInvalid) {
		t.Fatalf("got %v, want ErrTokenInvalid", err)
	}
}
