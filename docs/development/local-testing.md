# Local Testing on Emulators

**Status:** Living document · **Related:** [codebase-map.md](codebase-map.md), [checklist.md](checklist.md)

How to run the backend and the Android app locally and test with one or two emulators from Android Studio. Windows, no admin rights needed.

## One-time setup

1. Local MySQL 8 with a dedicated `nearly_dev` user and database (never the shared account, never the production VPS).
2. Copy `scripts\env.dev.example` to `scripts\.env.dev` (gitignored, never commit it) and put your local `DATABASE_URL` in it.
3. In `android\local.properties` (gitignored) add `nearly.baseUrl=http://localhost:8085/`. The emulator reaches your computer through `adb reverse`, so no firewall change is needed. Then Sync and do a full Run in Android Studio (not Apply Changes) so the setting is picked up.
4. For the partner map, add your MapTiler key as `nearly.mapKey=<key>` in the same file. It is read at build time; never commit it. Without it the map shows a "map key missing" message.

## Every session

Open one terminal, start the menu, and leave it open:

```powershell
powershell -ExecutionPolicy Bypass -File "<repo>\scripts\dev-emulators.ps1"
```

(Replace `<repo>` with your checkout, for example `D:\Research\nearly`.) The menu shows the status of the backend and devices, then waits for a number. Press a number, watch the progress lines, and you are back at the menu. While the menu is idle it re-applies `adb reverse tcp:8085 tcp:8085` to every device every few seconds, so it survives Android Studio reinstalling the app or an emulator restarting.

Typical start: press **2** (start backend) and **5** (install the app on all devices). Then Run from Android Studio only if you want debugging. For two emulators, create a second one in Device Manager first.

## Menu

| Key | Action |
| --- | --- |
| 1 | Status: backend up/down, each device's `adb reverse` state and app build time. |
| 2 | Start or restart the backend (builds to TEMP, listens on `127.0.0.1:8085`, log in TEMP). |
| 3 | Stop the backend this menu started (an external backend is left alone). |
| 4 | Fix `adb reverse` now on all devices. |
| 5 | Build and install the debug app on **all** connected devices, so none keeps an old build. It always compiles the code on disk, so uncommitted edits are included; the menu header shows how many files are uncommitted. |
| 6 | **Install the latest app, then reset** app data (account, token) on all devices. Asks to confirm. |
| 7 | **Reset** the local database's data tables. Asks to confirm. Needs `MYSQL_PWD` in `scripts\.env.dev`. |
| 8 | **Reset** everything: database, then install the latest app and clear app data (full fresh start). Asks to confirm. |
| 9 | Show the last lines of the backend log. |
| L | Move every emulator to a random place in Indonesia (a city plus a small offset), refresh the mock position and trigger one send. Reopen the map or tap Refresh to see it. |
| S | Scenarios sub menu (needs a linked pair and `MYSQL_PWD`). Seeds the partner (member #2 by default, `s` swaps) straight into the dev database: moving, stationary, old position, paused, nothing shared, unreachable prep, low battery, arrive/leave at "Cafe Lumen", live request, address. Alerts are queued in the viewer's inbox; the apps are reopened so they show them. |
| 0 | Quit; stops the backend this menu started. |

Nothing is reset unless you choose 6, 7 or 8 and answer `y`.

## Automated pairing flow tests (PRD 01)

`backend/internal/httpapi/pairing_flow_test.go` covers link, unlink, wrong/expired/used codes, a third account, recovery, pair isolation and auth over real HTTP. It needs a separate database whose name ends in `_test` (the tests wipe every table and refuse other names). Never use `nearly_dev`.

```powershell
cd backend
$env:TEST_DATABASE_URL = 'user:pass@tcp(127.0.0.1:3306)/nearly_test?parseTime=true&charset=utf8mb4'
go test ./... -p 1 -count=1
```

`-p 1` is required: packages share one database. Without `TEST_DATABASE_URL` these tests are skipped.

## Manual pairing test (PRD 01)

A creates an account, saves the recovery key and creates a link code; B creates an account and enters A's code. While A's code screen is visible it updates to "paired" by itself within about 3 seconds (spec Decision #47). Also try: wrong, expired and reused codes; a third account using a used code; unlink; recovery with the recovery key after menu item 6 (reset app data).

## Manual location test (PRD 02, debug build)

Emulators have no real GPS, and `adb emu geo fix` / the Extended controls map do not reach Google Play Services. Use a test provider instead (replace the coordinates each time, and use `emulator-5556` / `-5558` for the other devices):

```powershell
adb -s emulator-5554 shell appops set com.android.shell android:mock_location allow
adb -s emulator-5554 shell cmd location providers add-test-provider network
adb -s emulator-5554 shell cmd location providers set-test-provider-enabled network true
adb -s emulator-5554 shell am force-stop com.google.android.gms
adb -s emulator-5554 shell "cmd location providers set-test-provider-location network --location -6.2,106.8 --accuracy 10"
```

Run `force-stop` of Google Play Services whenever you change the location, or an old cached point is sent again (the backend ignores a repeated time silently). Then press "[debug] Send location now" on the Paired screen, or run `adb -s emulator-5554 shell am broadcast -n com.ferdyhape.nearly/.debug.SyncNowReceiver`; allow about 30 seconds (the emulator never gives a fresh fix, so the app waits, then uses the stored one). Read the outcome with `adb logcat -d -s NearlyLocation:D` and check the `location_points` table. Offline is simulated by stopping the backend (airplane mode and Wi-Fi do not cut the emulator's route to the host).

## Troubleshooting

- "Couldn't reach the server": the backend is not running (check `http://localhost:8085/healthz`, menu item 1/2) or `adb reverse` is missing (item 4).
- "Couldn't reach the server" on only one device: that device may have an old build (Android Studio installs only to the selected device). Use item 5.
- "Port already in use" when starting the backend: another process holds 8085 (for example an old terminal running `go run`); stop it first.
- `.env.dev` settings: `DATABASE_URL` (start the backend), `MYSQL_PWD` (database reset), optional `NEARLY_DB_USER` and `NEARLY_DB_NAME` (default `nearly_dev`).
