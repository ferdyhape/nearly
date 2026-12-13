package auth

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"net/http"
	"net/url"
	"strings"
	"time"
)

// GoogleTokenInfo verifies ID tokens through Google's tokeninfo endpoint
// and accepts only tokens issued for our own Web client id.
type GoogleTokenInfo struct {
	ClientID string
	Client   *http.Client
	endpoint string
}

// NewGoogleTokenInfo returns a verifier for clientID.
func NewGoogleTokenInfo(clientID string) *GoogleTokenInfo {
	return &GoogleTokenInfo{
		ClientID: clientID,
		Client:   &http.Client{Timeout: 10 * time.Second},
		endpoint: "https://oauth2.googleapis.com/tokeninfo",
	}
}

// Verify implements GoogleVerifier.
func (g *GoogleTokenInfo) Verify(ctx context.Context, idToken string) (GoogleClaims, error) {
	if idToken == "" || len(idToken) > 4096 {
		return GoogleClaims{}, errors.New("empty or oversized token")
	}
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, g.endpoint+"?id_token="+url.QueryEscape(idToken), nil)
	if err != nil {
		return GoogleClaims{}, err
	}
	res, err := g.Client.Do(req)
	if err != nil {
		return GoogleClaims{}, err
	}
	defer func() { _ = res.Body.Close() }()
	if res.StatusCode != http.StatusOK {
		return GoogleClaims{}, fmt.Errorf("tokeninfo status %d", res.StatusCode)
	}
	var info struct {
		Aud           string `json:"aud"`
		Iss           string `json:"iss"`
		Sub           string `json:"sub"`
		Email         string `json:"email"`
		EmailVerified string `json:"email_verified"`
	}
	if err := json.NewDecoder(res.Body).Decode(&info); err != nil {
		return GoogleClaims{}, err
	}
	if info.Aud != g.ClientID {
		return GoogleClaims{}, errors.New("token was issued for another app")
	}
	if info.Iss != "accounts.google.com" && info.Iss != "https://accounts.google.com" {
		return GoogleClaims{}, errors.New("unexpected issuer")
	}
	return GoogleClaims{Sub: info.Sub, Email: info.Email, EmailVerified: strings.EqualFold(info.EmailVerified, "true")}, nil
}
