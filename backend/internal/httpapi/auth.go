package httpapi

import (
	"encoding/json"
	"errors"
	"net/http"

	"github.com/ferdyhape/nearly/backend/internal/auth"
)

type authHandlers struct {
	service *auth.Service
}

type emailRequest struct {
	Email       string `json:"email"`
	Password    string `json:"password"`
	Code        string `json:"code"`
	NewPassword string `json:"new_password"`
	IDToken     string `json:"id_token"`
}

type tokenResponse struct {
	DeviceToken string `json:"device_token"`
}

func decodeAuth(w http.ResponseWriter, r *http.Request) (emailRequest, bool) {
	var req emailRequest
	if err := json.NewDecoder(http.MaxBytesReader(w, r.Body, 8<<10)).Decode(&req); err != nil {
		writeError(w, http.StatusBadRequest, "invalid request")
		return req, false
	}
	return req, true
}

// authError maps service errors to HTTP answers; it returns false when err is nil.
func authError(w http.ResponseWriter, what string, err error) bool {
	switch {
	case err == nil:
		return false
	case errors.Is(err, auth.ErrInvalidEmail):
		writeError(w, http.StatusBadRequest, "invalid email")
	case errors.Is(err, auth.ErrWeakPassword):
		writeError(w, http.StatusBadRequest, "password must be 8 to 72 characters")
	case errors.Is(err, auth.ErrEmailTaken):
		writeError(w, http.StatusConflict, "email already has an account")
	case errors.Is(err, auth.ErrBadCredentials):
		writeError(w, http.StatusUnauthorized, "wrong email or password")
	case errors.Is(err, auth.ErrBadCode):
		writeError(w, http.StatusBadRequest, "code is wrong or expired")
	case errors.Is(err, auth.ErrTooSoon):
		writeError(w, http.StatusTooManyRequests, "wait a minute before asking for another code")
	case errors.Is(err, auth.ErrNotConfigured):
		writeError(w, http.StatusServiceUnavailable, "this sign-in method is not available")
	case errors.Is(err, auth.ErrGoogleToken), errors.Is(err, auth.ErrGoogleNeedsMethod):
		writeError(w, http.StatusUnauthorized, "google sign-in was refused")
	default:
		internalError(w, what, err)
	}
	return true
}

func (h *authHandlers) register(w http.ResponseWriter, r *http.Request) {
	req, ok := decodeAuth(w, r)
	if !ok {
		return
	}
	if authError(w, "register", h.service.Register(r.Context(), req.Email, req.Password)) {
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *authHandlers) verify(w http.ResponseWriter, r *http.Request) {
	req, ok := decodeAuth(w, r)
	if !ok {
		return
	}
	token, err := h.service.VerifyRegister(r.Context(), req.Email, req.Code)
	if authError(w, "verify register", err) {
		return
	}
	writeJSON(w, http.StatusCreated, tokenResponse{DeviceToken: token})
}

func (h *authHandlers) login(w http.ResponseWriter, r *http.Request) {
	req, ok := decodeAuth(w, r)
	if !ok {
		return
	}
	token, err := h.service.Login(r.Context(), req.Email, req.Password)
	if authError(w, "login", err) {
		return
	}
	writeJSON(w, http.StatusOK, tokenResponse{DeviceToken: token})
}

func (h *authHandlers) google(w http.ResponseWriter, r *http.Request) {
	req, ok := decodeAuth(w, r)
	if !ok {
		return
	}
	token, err := h.service.Google(r.Context(), req.IDToken)
	if authError(w, "google sign-in", err) {
		return
	}
	writeJSON(w, http.StatusOK, tokenResponse{DeviceToken: token})
}

func (h *authHandlers) forgot(w http.ResponseWriter, r *http.Request) {
	req, ok := decodeAuth(w, r)
	if !ok {
		return
	}
	if authError(w, "forgot password", h.service.Forgot(r.Context(), req.Email)) {
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *authHandlers) reset(w http.ResponseWriter, r *http.Request) {
	req, ok := decodeAuth(w, r)
	if !ok {
		return
	}
	token, err := h.service.Reset(r.Context(), req.Email, req.Code, req.NewPassword)
	if authError(w, "reset password", err) {
		return
	}
	writeJSON(w, http.StatusOK, tokenResponse{DeviceToken: token})
}

func (h *authHandlers) me(w http.ResponseWriter, r *http.Request) {
	me, err := h.service.Account(r.Context(), userIDFromContext(r.Context()))
	if authError(w, "account", err) {
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"email": me.Email, "has_password": me.HasPassword, "has_google": me.HasGoogle})
}

func (h *authHandlers) logout(pairs *pairingHandlers) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		token, _ := bearerToken(r)
		if err := pairs.service.SignOut(r.Context(), token); err != nil {
			internalError(w, "sign out", err)
			return
		}
		w.WriteHeader(http.StatusNoContent)
	}
}
