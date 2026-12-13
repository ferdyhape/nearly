// Package push wakes a phone through Firebase Cloud Messaging (spec Decision #7).
// The message is data-only and carries no user content: the phone reacts by
// pulling its inbox over HTTPS. It uses only the standard library.
package push

import (
	"bytes"
	"context"
	"crypto"
	"crypto/rand"
	"crypto/rsa"
	"crypto/sha256"
	"crypto/x509"
	"encoding/base64"
	"encoding/json"
	"encoding/pem"
	"errors"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"strings"
	"sync"
	"time"
)

// ErrTokenInvalid means FCM no longer accepts the registration token.
var ErrTokenInvalid = errors.New("push: token is no longer valid")

const (
	scope       = "https://www.googleapis.com/auth/firebase.messaging"
	defaultAuth = "https://oauth2.googleapis.com/token"
	sendURLFmt  = "https://fcm.googleapis.com/v1/projects/%s/messages:send"
)

type serviceAccount struct {
	ProjectID   string `json:"project_id"`
	ClientEmail string `json:"client_email"`
	PrivateKey  string `json:"private_key"`
	TokenURI    string `json:"token_uri"`
}

// FCM sends wake-up messages with a Firebase service account.
type FCM struct {
	account serviceAccount
	key     *rsa.PrivateKey
	client  *http.Client
	sendURL string

	mu      sync.Mutex
	access  string
	expires time.Time
}

// NewFCM reads a service-account JSON document (from the environment or a
// file outside the repository, never committed).
func NewFCM(credentialsJSON []byte) (*FCM, error) {
	var acc serviceAccount
	if err := json.Unmarshal(credentialsJSON, &acc); err != nil {
		return nil, fmt.Errorf("push: parse service account: %w", err)
	}
	if acc.ProjectID == "" || acc.ClientEmail == "" || acc.PrivateKey == "" {
		return nil, errors.New("push: service account needs project_id, client_email and private_key")
	}
	if acc.TokenURI == "" {
		acc.TokenURI = defaultAuth
	}
	block, _ := pem.Decode([]byte(acc.PrivateKey))
	if block == nil {
		return nil, errors.New("push: service account private key is not PEM")
	}
	parsed, err := x509.ParsePKCS8PrivateKey(block.Bytes)
	if err != nil {
		return nil, fmt.Errorf("push: parse private key: %w", err)
	}
	key, ok := parsed.(*rsa.PrivateKey)
	if !ok {
		return nil, errors.New("push: private key is not RSA")
	}
	return &FCM{
		account: acc,
		key:     key,
		client:  &http.Client{Timeout: 10 * time.Second},
		sendURL: fmt.Sprintf(sendURLFmt, url.PathEscape(acc.ProjectID)),
	}, nil
}

// Wake sends a high-priority, content-free data message to token.
func (f *FCM) Wake(ctx context.Context, token string) error {
	access, err := f.accessToken(ctx)
	if err != nil {
		return err
	}
	body, _ := json.Marshal(map[string]any{"message": map[string]any{
		"token":   token,
		"data":    map[string]string{"wake": "1"},
		"android": map[string]any{"priority": "HIGH"},
	}})
	req, err := http.NewRequestWithContext(ctx, http.MethodPost, f.sendURL, bytes.NewReader(body))
	if err != nil {
		return err
	}
	req.Header.Set("Authorization", "Bearer "+access)
	req.Header.Set("Content-Type", "application/json")
	resp, err := f.client.Do(req)
	if err != nil {
		return err
	}
	defer func() { _ = resp.Body.Close() }()
	if resp.StatusCode == http.StatusOK {
		return nil
	}
	detail, _ := io.ReadAll(io.LimitReader(resp.Body, 2048))
	if resp.StatusCode == http.StatusNotFound || strings.Contains(string(detail), "UNREGISTERED") {
		return ErrTokenInvalid
	}
	return fmt.Errorf("push: fcm status %d", resp.StatusCode)
}

func (f *FCM) accessToken(ctx context.Context) (string, error) {
	f.mu.Lock()
	defer f.mu.Unlock()
	if f.access != "" && time.Now().Before(f.expires.Add(-time.Minute)) {
		return f.access, nil
	}
	assertion, err := f.signedJWT(time.Now())
	if err != nil {
		return "", err
	}
	form := url.Values{
		"grant_type": {"urn:ietf:params:oauth:grant-type:jwt-bearer"},
		"assertion":  {assertion},
	}
	req, err := http.NewRequestWithContext(ctx, http.MethodPost, f.account.TokenURI, strings.NewReader(form.Encode()))
	if err != nil {
		return "", err
	}
	req.Header.Set("Content-Type", "application/x-www-form-urlencoded")
	resp, err := f.client.Do(req)
	if err != nil {
		return "", err
	}
	defer func() { _ = resp.Body.Close() }()
	if resp.StatusCode != http.StatusOK {
		return "", fmt.Errorf("push: token endpoint status %d", resp.StatusCode)
	}
	var out struct {
		AccessToken string `json:"access_token"`
		ExpiresIn   int    `json:"expires_in"`
	}
	if err := json.NewDecoder(io.LimitReader(resp.Body, 1<<16)).Decode(&out); err != nil || out.AccessToken == "" {
		return "", errors.New("push: bad token response")
	}
	f.access = out.AccessToken
	f.expires = time.Now().Add(time.Duration(out.ExpiresIn) * time.Second)
	return f.access, nil
}

func (f *FCM) signedJWT(now time.Time) (string, error) {
	enc := base64.RawURLEncoding
	header := enc.EncodeToString([]byte(`{"alg":"RS256","typ":"JWT"}`))
	claims, _ := json.Marshal(map[string]any{
		"iss":   f.account.ClientEmail,
		"scope": scope,
		"aud":   f.account.TokenURI,
		"iat":   now.Unix(),
		"exp":   now.Add(time.Hour).Unix(),
	})
	signing := header + "." + enc.EncodeToString(claims)
	sum := sha256.Sum256([]byte(signing))
	sig, err := rsa.SignPKCS1v15(rand.Reader, f.key, crypto.SHA256, sum[:])
	if err != nil {
		return "", fmt.Errorf("push: sign: %w", err)
	}
	return signing + "." + enc.EncodeToString(sig), nil
}
