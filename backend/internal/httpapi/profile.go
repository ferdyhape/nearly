package httpapi

import (
	"encoding/json"
	"errors"
	"io"
	"net/http"

	"github.com/ferdyhape/nearly/backend/internal/profile"
)

type profileHandlers struct {
	service *profile.Service
}

type profileJSON struct {
	Name         string `json:"name"`
	PhotoVersion int64  `json:"photo_version"`
}

type setNameRequest struct {
	Name string `json:"name"`
}

func (h *profileHandlers) me(w http.ResponseWriter, r *http.Request) {
	p, err := h.service.Me(r.Context(), userIDFromContext(r.Context()))
	if err != nil {
		writeError(w, http.StatusInternalServerError, "internal error")
		return
	}
	writeJSON(w, http.StatusOK, profileJSON(p))
}

func (h *profileHandlers) setName(w http.ResponseWriter, r *http.Request) {
	var req setNameRequest
	r.Body = http.MaxBytesReader(w, r.Body, 4<<10)
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		writeError(w, http.StatusBadRequest, "invalid request body")
		return
	}
	err := h.service.SetName(r.Context(), userIDFromContext(r.Context()), req.Name)
	switch {
	case err == nil:
		w.WriteHeader(http.StatusNoContent)
	case errors.Is(err, profile.ErrInvalidName):
		writeError(w, http.StatusBadRequest, "name must be 1 to 30 characters")
	default:
		writeError(w, http.StatusInternalServerError, "internal error")
	}
}

func (h *profileHandlers) partner(w http.ResponseWriter, r *http.Request) {
	p, err := h.service.Partner(r.Context(), userIDFromContext(r.Context()))
	if errors.Is(err, profile.ErrNotPaired) {
		writeError(w, http.StatusNotFound, "not paired yet")
		return
	}
	if err != nil {
		writeError(w, http.StatusInternalServerError, "internal error")
		return
	}
	writeJSON(w, http.StatusOK, profileJSON(p))
}

func (h *profileHandlers) setPhoto(w http.ResponseWriter, r *http.Request) {
	r.Body = http.MaxBytesReader(w, r.Body, profile.MaxPhotoBytes)
	data, err := io.ReadAll(r.Body)
	if err != nil {
		writeError(w, http.StatusRequestEntityTooLarge, "photo is larger than 200 KB")
		return
	}
	err = h.service.SetPhoto(r.Context(), userIDFromContext(r.Context()), data)
	switch {
	case err == nil:
		w.WriteHeader(http.StatusNoContent)
	case errors.Is(err, profile.ErrInvalidPhoto):
		writeError(w, http.StatusBadRequest, "photo must be a JPEG of at most 200 KB")
	default:
		writeError(w, http.StatusInternalServerError, "internal error")
	}
}

func (h *profileHandlers) deletePhoto(w http.ResponseWriter, r *http.Request) {
	if err := h.service.DeletePhoto(r.Context(), userIDFromContext(r.Context())); err != nil {
		writeError(w, http.StatusInternalServerError, "internal error")
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *profileHandlers) myPhoto(w http.ResponseWriter, r *http.Request) {
	data, err := h.service.Photo(userIDFromContext(r.Context()))
	writePhoto(w, data, err)
}

func (h *profileHandlers) partnerPhoto(w http.ResponseWriter, r *http.Request) {
	data, err := h.service.PartnerPhoto(r.Context(), userIDFromContext(r.Context()))
	writePhoto(w, data, err)
}

func writePhoto(w http.ResponseWriter, data []byte, err error) {
	switch {
	case err == nil:
		w.Header().Set("Content-Type", "image/jpeg")
		w.Header().Set("Cache-Control", "private, no-cache")
		_, _ = w.Write(data)
	case errors.Is(err, profile.ErrNoPhoto), errors.Is(err, profile.ErrNotPaired):
		writeError(w, http.StatusNotFound, "no photo")
	default:
		writeError(w, http.StatusInternalServerError, "internal error")
	}
}
