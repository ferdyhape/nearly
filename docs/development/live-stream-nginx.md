# Live stream: owner handoff (nginx)

Status: prepared for the owner. **Nothing here has been applied to the server** (AGENTS.md rule 10).

The live stream (spec Decision #59) is optional. Without it the app polls once a second during live and works as before.

## What the backend does

- `GET /locations/partner/stream` exists only when the environment has `NEARLY_LIVE_STREAM=1`. Off by default.
- It sends `event: point` with the same JSON as `GET /locations/partner`, only when the point changes, and `: ping` every 25 s.
- It closes after 6 minutes. The app reconnects only while live runs and the map is visible.
- If the endpoint is missing (404), the app remembers it for the session and polls.

## nginx block to add (owner applies)

Inside the existing `server` block for the Nearly API, next to the other `location` blocks:

```nginx
location = /locations/partner/stream {
    proxy_pass http://127.0.0.1:8085;   # same upstream as the other API routes
    proxy_http_version 1.1;
    proxy_set_header Connection "";
    proxy_buffering off;
    proxy_cache off;
    proxy_read_timeout 360s;
    gzip off;
}
```

The backend also sends `X-Accel-Buffering: no`, so buffering stays off even if the block is missed. `proxy_read_timeout` must be longer than the 25 s ping and should cover the 6-minute lifetime.

## Turning it on

1. Add the `location` block above, then `nginx -t` and reload.
2. Set `NEARLY_LIVE_STREAM=1` in the backend environment and restart it.
3. To turn it off, remove the variable and restart; the app falls back to polling by itself.

## Checked locally

Go flow test `TestFlowLiveStream`: a new point reaches an open stream within about a second. Not yet checked behind nginx.
