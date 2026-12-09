package httpapi

import (
	"encoding/json"
	"errors"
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
			writeError(w, http.StatusInternalServerError, "internal error")
			return
		}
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
		writeError(w, http.StatusInternalServerError, "internal error")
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
		writeError(w, http.StatusInternalServerError, "internal error")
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
		writeError(w, http.StatusInternalServerError, "internal error")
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
		writeError(w, http.StatusInternalServerError, "internal error")
		return
	}
	writeJSON(w, http.StatusOK, pairResponse{PairID: pairID})
}

func writeJSON(w http.ResponseWriter, status int, body any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(body)
}

func writeError(w http.ResponseWriter, status int, message string) {
	writeJSON(w, status, map[string]string{"error": message})
}
