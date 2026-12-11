package httpapi

import (
	"encoding/json"
	"errors"
	"log"
	"net/http"
	"strings"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/pairing"
)

// pairingHandlers holds the HTTP handlers for the Pairing & Account module
// (PRD 01). Rules live in pairing.Service; handlers only translate between
// HTTP and the service.
type pairingHandlers struct {
	service *pairing.Service
}

type contextKey string

const userIDContextKey contextKey = "userID"

// requireAuth resolves the Authorization: Bearer <device token> header to a
// user id before calling next; every other handler in this file assumes it
// ran first.
func (h *pairingHandlers) requireAuth(next http.HandlerFunc) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		token, ok := bearerToken(r)
		if !ok {
			writeError(w, http.StatusUnauthorized, "missing bearer token")
			return
		}
		userID, err := h.service.Authenticate(r.Context(), token)
		if errors.Is(err, pairing.ErrUnauthorized) {
			writeError(w, http.StatusUnauthorized, "invalid device token")
			return
		}
		if err != nil {
			internalError(w, "authenticate", err)
			return
		}
		noteUser(r.Context(), userID)
		next(w, r.WithContext(contextWithUserID(r.Context(), userID)))
	}
}

func bearerToken(r *http.Request) (string, bool) {
	const prefix = "Bearer "
	h := r.Header.Get("Authorization")
	if !strings.HasPrefix(h, prefix) {
		return "", false
	}
	return strings.TrimPrefix(h, prefix), true
}

type createAccountResponse struct {
	DeviceToken string `json:"device_token"`
	RecoveryKey string `json:"recovery_key"`
}

// createAccount handles F1: create an account and its first device.
func (h *pairingHandlers) createAccount(w http.ResponseWriter, r *http.Request) {
	account, err := h.service.CreateAccount(r.Context())
	if err != nil {
		internalError(w, "create account", err)
		return
	}
	writeJSON(w, http.StatusCreated, createAccountResponse{
		DeviceToken: account.DeviceToken,
		RecoveryKey: account.RecoveryKey,
	})
}

type createLinkCodeResponse struct {
	Code      string    `json:"code"`
	ExpiresAt time.Time `json:"expires_at"`
}

// createLinkCode handles the first half of F2: issue a link code for the
// authenticated user's partner to redeem.
func (h *pairingHandlers) createLinkCode(w http.ResponseWriter, r *http.Request) {
	userID := userIDFromContext(r.Context())
	code, expiresAt, err := h.service.CreateLinkCode(r.Context(), userID)
	if err != nil {
		internalError(w, "create link code", err)
		return
	}
	writeJSON(w, http.StatusCreated, createLinkCodeResponse{Code: code, ExpiresAt: expiresAt})
}

type redeemLinkCodeRequest struct {
	Code string `json:"code"`
}

// redeemLinkCode handles the second half of F2: the other partner enters
// the code to complete the pair.
func (h *pairingHandlers) redeemLinkCode(w http.ResponseWriter, r *http.Request) {
	var req redeemLinkCodeRequest
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil || req.Code == "" {
		writeError(w, http.StatusBadRequest, "code is required")
		return
	}
	userID := userIDFromContext(r.Context())

	err := h.service.RedeemLinkCode(r.Context(), req.Code, userID)
	switch {
	case err == nil:
		w.WriteHeader(http.StatusNoContent)
	case errors.Is(err, pairing.ErrInvalidCode), errors.Is(err, pairing.ErrCodeExpired), errors.Is(err, pairing.ErrCodeUsed):
		writeError(w, http.StatusBadRequest, "link code is invalid, expired, or already used")
	case errors.Is(err, pairing.ErrSelfPair):
		writeError(w, http.StatusBadRequest, "cannot redeem your own link code")
	case errors.Is(err, pairing.ErrAlreadyPaired):
		writeError(w, http.StatusConflict, "a user in this exchange is already paired")
	default:
		internalError(w, "redeem link code", err)
	}
}

type pairResponse struct {
	PairID string `json:"pair_id"`
}

// getPair handles F3 for this module's own data: a user can only ever read
// their own pair, resolved from their own auth, never an arbitrary pair id.
func (h *pairingHandlers) getPair(w http.ResponseWriter, r *http.Request) {
	userID := userIDFromContext(r.Context())
	pairID, err := h.service.Pair(r.Context(), userID)
	if errors.Is(err, pairing.ErrNotPaired) {
		writeError(w, http.StatusNotFound, "not paired yet")
		return
	}
	if err != nil {
		internalError(w, "get pair", err)
		return
	}
	writeJSON(w, http.StatusOK, pairResponse{PairID: pairID})
}

// unlinkPair handles F4: end the authenticated user's active pair. Both
// former partners keep their own access to the pair's data elsewhere; this
// endpoint only answers "is my pair still active".
func (h *pairingHandlers) unlinkPair(w http.ResponseWriter, r *http.Request) {
	userID := userIDFromContext(r.Context())
	err := h.service.Unlink(r.Context(), userID)
	if errors.Is(err, pairing.ErrNotPaired) {
		writeError(w, http.StatusNotFound, "not paired")
		return
	}
	if err != nil {
		internalError(w, "unlink pair", err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

type recoverDeviceRequest struct {
	RecoveryKey string `json:"recovery_key"`
}

type recoverDeviceResponse struct {
	DeviceToken string `json:"device_token"`
}

// recoverDevice handles F5: add a new device to an existing account using
// its recovery key (moving to a new phone). Not authenticated by a device
// token — the recovery key is the credential here.
func (h *pairingHandlers) recoverDevice(w http.ResponseWriter, r *http.Request) {
	var req recoverDeviceRequest
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil || req.RecoveryKey == "" {
		writeError(w, http.StatusBadRequest, "recovery_key is required")
		return
	}

	device, err := h.service.RecoverDevice(r.Context(), req.RecoveryKey)
	if errors.Is(err, pairing.ErrUnauthorized) {
		writeError(w, http.StatusUnauthorized, "invalid recovery key")
		return
	}
	if err != nil {
		internalError(w, "recover device", err)
		return
	}
	writeJSON(w, http.StatusCreated, recoverDeviceResponse{DeviceToken: device.DeviceToken})
}

func writeJSON(w http.ResponseWriter, status int, body any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(body)
}

// internalError logs the cause (never shown to the client) and replies 500.
func internalError(w http.ResponseWriter, what string, err error) {
	log.Printf("%s: %v", what, err)
	writeError(w, http.StatusInternalServerError, "internal error")
}

func writeError(w http.ResponseWriter, status int, message string) {
	writeJSON(w, status, map[string]string{"error": message})
}
