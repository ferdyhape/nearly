package location

import (
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"net/url"
	"strings"
	"time"
)

// Geocoder turns coordinates into a readable address (PRD 02 F4).
type Geocoder interface {
	Lookup(ctx context.Context, lat, lng float64) (string, error)
}

// Nominatim looks addresses up on OpenStreetMap's public service, one
// request at a time and only for a point that is actually displayed (spec
// Decision #42). The result is cached in the database by the caller.
type Nominatim struct {
	Client  *http.Client
	BaseURL string
}

// NewNominatim builds a Nominatim client with a short timeout.
func NewNominatim() *Nominatim {
	return &Nominatim{Client: &http.Client{Timeout: 4 * time.Second}, BaseURL: "https://nominatim.openstreetmap.org"}
}

// Lookup returns a short address, or an empty string when none is known.
func (n *Nominatim) Lookup(ctx context.Context, lat, lng float64) (string, error) {
	q := url.Values{
		"format": {"jsonv2"}, "lat": {fmt.Sprint(lat)}, "lon": {fmt.Sprint(lng)}, "zoom": {"17"},
	}
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, n.BaseURL+"/reverse?"+q.Encode(), nil)
	if err != nil {
		return "", err
	}
	// Nominatim's usage policy requires an identifying user agent.
	req.Header.Set("User-Agent", "Nearly/1.0 (personal couple app)")
	resp, err := n.Client.Do(req)
	if err != nil {
		return "", err
	}
	defer func() { _ = resp.Body.Close() }()
	if resp.StatusCode != http.StatusOK {
		return "", fmt.Errorf("nominatim status %d", resp.StatusCode)
	}
	var out struct {
		Name    string            `json:"name"`
		Display string            `json:"display_name"`
		Address map[string]string `json:"address"`
	}
	if err := json.NewDecoder(resp.Body).Decode(&out); err != nil {
		return "", err
	}
	return shortAddress(out.Address, out.Display), nil
}

func shortAddress(a map[string]string, display string) string {
	var parts []string
	for _, k := range []string{"road", "suburb", "village", "city_district", "city", "town", "county"} {
		if v := a[k]; v != "" && len(parts) < 3 {
			parts = append(parts, v)
		}
	}
	if len(parts) == 0 {
		parts = strings.Split(display, ", ")
		if len(parts) > 3 {
			parts = parts[:3]
		}
	}
	return strings.Join(parts, ", ")
}
