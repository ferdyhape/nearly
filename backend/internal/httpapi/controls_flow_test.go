package httpapi

import (
	"net/http"
	"strconv"
	"testing"
	"time"
)

func placeBody(name string, lat, lng float64) map[string]any {
	return map[string]any{"name": name, "latitude": lat, "longitude": lng}
}

func (e *flowEnv) inboxKinds(a account) []string {
	e.t.Helper()
	_, body := e.call(http.MethodGet, "/inbox", a.token, nil)
	var kinds []string
	for _, it := range body["items"].([]any) {
		kinds = append(kinds, it.(map[string]any)["kind"].(string))
	}
	return kinds
}

func TestFlowPlacesCRUDAndEvents(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.pairTwo()
	solo := e.newAccount()

	if st, _ := e.call(http.MethodPost, "/places", solo.token, placeBody("Home", -6.2, 106.8)); st != http.StatusConflict {
		t.Fatalf("unpaired add: %d, want 409", st)
	}
	for name, body := range map[string]map[string]any{
		"empty name": placeBody("  ", 0, 0),
		"bad lat":    placeBody("X", 95, 0),
		"bad radius": {"name": "X", "latitude": 1.0, "longitude": 1.0, "radius_m": 5},
		"bad icon":   {"name": "X", "latitude": 1.0, "longitude": 1.0, "icon": "rocket"},
	} {
		if st, _ := e.call(http.MethodPost, "/places", a.token, body); st != http.StatusBadRequest {
			t.Errorf("%s: %d, want 400", name, st)
		}
	}

	st, created := e.call(http.MethodPost, "/places", a.token, placeBody("Home", -6.2, 106.8))
	if st != http.StatusCreated || created["radius_m"].(float64) != 150 {
		t.Fatalf("create: %d %v", st, created)
	}
	id := created["id"].(string)

	// The list is shared by both partners.
	_, list := e.call(http.MethodGet, "/places", b.token, nil)
	if len(list["places"].([]any)) != 1 {
		t.Fatalf("partner list: %v", list)
	}
	if st, _ := e.call(http.MethodPut, "/places/"+id, b.token, map[string]any{"name": "Our home", "latitude": -6.2, "longitude": 106.8, "radius_m": 300, "icon": "home"}); st != http.StatusOK {
		t.Fatalf("update: %d", st)
	}
	_, list = e.call(http.MethodGet, "/places", b.token, nil)
	pl := list["places"].([]any)[0].(map[string]any)
	if pl["icon"] != "home" || pl["created_by_me"] != false {
		t.Fatalf("icon/creator as partner: %v", pl)
	}
	_, list = e.call(http.MethodGet, "/places", a.token, nil)
	if list["places"].([]any)[0].(map[string]any)["created_by_me"] != true {
		t.Fatalf("creator should see created_by_me: %v", list)
	}
	if st, _ := e.call(http.MethodGet, "/places", solo.token, nil); st != http.StatusConflict {
		t.Fatalf("outsider list: %d, want 409", st)
	}

	// Arrive reaches only the partner; a bad event or place is refused.
	if st, _ := e.call(http.MethodPost, "/places/events", a.token, map[string]any{"place_id": id, "event": "arrive"}); st != http.StatusNoContent {
		t.Fatalf("event: %d", st)
	}
	if st, _ := e.call(http.MethodPost, "/places/events", a.token, map[string]any{"place_id": id, "event": "dance"}); st != http.StatusBadRequest {
		t.Fatalf("bad event: %d", st)
	}
	if st, _ := e.call(http.MethodPost, "/places/events", a.token, map[string]any{"place_id": "nope", "event": "arrive"}); st != http.StatusNotFound {
		t.Fatalf("bad place: %d", st)
	}
	if k := e.inboxKinds(a); len(k) != 0 {
		t.Fatalf("sender inbox: %v", k)
	}
	if k := e.inboxKinds(b); len(k) != 1 || k[0] != "arrive" {
		t.Fatalf("partner inbox: %v", k)
	}

	// Acknowledging removes the message.
	_, body := e.call(http.MethodGet, "/inbox", b.token, nil)
	last := int(body["items"].([]any)[0].(map[string]any)["id"].(float64))
	if st, _ := e.call(http.MethodDelete, "/inbox?up_to="+strconv.Itoa(last), b.token, nil); st != http.StatusNoContent {
		t.Fatalf("ack: %d", st)
	}
	if k := e.inboxKinds(b); len(k) != 0 {
		t.Fatalf("after ack: %v", k)
	}

	if st, _ := e.call(http.MethodDelete, "/places/"+id, a.token, nil); st != http.StatusNoContent {
		t.Fatalf("delete: %d", st)
	}
	if st, _ := e.call(http.MethodDelete, "/places/"+id, a.token, nil); st != http.StatusNotFound {
		t.Fatalf("delete twice: %d", st)
	}
}

func TestFlowPauseHidesPartnerAndSilencesAlerts(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.pairTwo()
	now := time.Now()
	e.upload(a, point(-6.2, 106.8, now.Add(-time.Minute)))

	if st, _ := e.call(http.MethodPut, "/controls/pause", a.token, map[string]any{"minutes": -5}); st != http.StatusBadRequest {
		t.Fatalf("bad pause: %d", st)
	}
	if st, c := e.call(http.MethodPut, "/controls/pause", a.token, map[string]any{"minutes": 60}); st != http.StatusOK || c["paused"] != true {
		t.Fatalf("pause: %d %v", st, c)
	}
	_, view := e.call(http.MethodGet, "/locations/partner", b.token, nil)
	if view["paused"] != true || view["latitude"] != nil {
		t.Fatalf("partner must see only paused: %v", view)
	}

	// Uploads while paused are dropped, alerts and live requests do nothing.
	e.upload(a, point(-7, 107, now))
	_, id := e.call(http.MethodPost, "/places", b.token, placeBody("Cafe", -7, 107))
	e.call(http.MethodPost, "/places/events", a.token, map[string]any{"place_id": id["id"], "event": "arrive"})
	if k := e.inboxKinds(b); len(k) != 0 {
		t.Fatalf("alert while paused: %v", k)
	}
	if st, _ := e.call(http.MethodPost, "/live", b.token, nil); st != http.StatusLocked {
		t.Fatalf("live on paused partner: %d, want 423", st)
	}
	if st, _ := e.call(http.MethodPost, "/live", a.token, nil); st != http.StatusConflict {
		t.Fatalf("live while self paused: %d, want 409", st)
	}

	e.call(http.MethodDelete, "/controls/pause", a.token, nil)
	_, view = e.call(http.MethodGet, "/locations/partner", b.token, nil)
	if view["paused"] != false || view["latitude"].(float64) != -6.2 {
		t.Fatalf("after resume: %v", view)
	}
}

func TestFlowLiveSession(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.pairTwo()

	_, first := e.call(http.MethodPost, "/live", a.token, nil)
	if first["started"] != true {
		t.Fatalf("first: %v", first)
	}
	// A second request during the session is ignored (Decision #38).
	_, second := e.call(http.MethodPost, "/live", a.token, nil)
	if second["started"] != false {
		t.Fatalf("second: %v", second)
	}
	if k := e.inboxKinds(b); len(k) != 1 || k[0] != "live" {
		t.Fatalf("tracked phone inbox: %v", k)
	}
	if k := e.inboxKinds(a); len(k) != 0 {
		t.Fatalf("requester must not be notified: %v", k)
	}
	_, c := e.call(http.MethodGet, "/controls", b.token, nil)
	if c["live_until"] == nil {
		t.Fatalf("tracked phone should see live window: %v", c)
	}
	_, c = e.call(http.MethodGet, "/controls", a.token, nil)
	if c["live_until"] != nil {
		t.Fatalf("requester has no live window of its own: %v", c)
	}
}

func TestFlowLiveStop(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.pairTwo()

	if st, _ := e.call(http.MethodDelete, "/live", a.token, nil); st != http.StatusNoContent {
		t.Fatalf("stop with none running: %d, want 204", st)
	}
	e.call(http.MethodPost, "/live", a.token, nil)
	if _, c := e.call(http.MethodGet, "/controls", b.token, nil); c["live_until"] == nil {
		t.Fatalf("live window should be open: %v", c)
	}
	if st, _ := e.call(http.MethodDelete, "/live", a.token, nil); st != http.StatusNoContent {
		t.Fatalf("stop: %d, want 204", st)
	}
	if _, c := e.call(http.MethodGet, "/controls", b.token, nil); c["live_until"] != nil {
		t.Fatalf("live window should be closed: %v", c)
	}
}

func TestFlowRetentionSetting(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.pairTwo()
	if _, c := e.call(http.MethodGet, "/controls", a.token, nil); c["retention_days"] != float64(30) {
		t.Fatalf("default retention: %v", c)
	}
	for _, bad := range []int{0, -1, 181} {
		if st, _ := e.call(http.MethodPut, "/controls/retention", a.token, map[string]any{"days": bad}); st != http.StatusBadRequest {
			t.Fatalf("days %d: want 400, got %d", bad, st)
		}
	}
	if st, c := e.call(http.MethodPut, "/controls/retention", a.token, map[string]any{"days": 180}); st != http.StatusOK || c["retention_days"] != float64(180) {
		t.Fatalf("set: %d %v", st, c)
	}
	if _, c := e.call(http.MethodGet, "/controls", b.token, nil); c["retention_days"] != float64(180) {
		t.Fatalf("partner sees shared setting: %v", c)
	}
}

func TestFlowBatteryAlertHistoryAndDelete(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.pairTwo()
	now := time.Now()
	withBattery := func(pct int, at time.Time) map[string]any {
		p := point(-6.2, 106.8, at)
		p["battery_pct"] = pct
		return p
	}

	e.upload(a, withBattery(50, now.Add(-30*time.Minute)))
	if k := e.inboxKinds(b); len(k) != 0 {
		t.Fatalf("no alert at 50%%: %v", k)
	}
	e.upload(a, withBattery(14, now.Add(-20*time.Minute)))
	e.upload(a, withBattery(13, now.Add(-10*time.Minute)))
	if k := e.inboxKinds(b); len(k) != 1 || k[0] != "battery_low" {
		t.Fatalf("one alert on crossing: %v", k)
	}

	_, view := e.call(http.MethodGet, "/locations/partner", b.token, nil)
	if view["battery_pct"].(float64) != 13 {
		t.Fatalf("battery: %v", view)
	}

	_, h := e.call(http.MethodGet, "/locations/history?who=partner&hours=2", b.token, nil)
	if len(h["points"].([]any)) != 3 {
		t.Fatalf("history: %v", h)
	}
	if st, _ := e.call(http.MethodDelete, "/locations/me", a.token, nil); st != http.StatusNoContent {
		t.Fatalf("delete data: %d", st)
	}
	if st, _ := e.call(http.MethodGet, "/locations/partner", b.token, nil); st != http.StatusNotFound {
		t.Fatalf("after delete: %d, want 404", st)
	}
}
