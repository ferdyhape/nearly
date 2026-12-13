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
| B | **Backend** sub menu: 1 start or restart (builds to TEMP, listens on `127.0.0.1:8085`, log in TEMP), 2 stop (an external backend is left alone), 3 show the last log lines. |
| E | **Emulators** sub menu: 1 start (pick AVD numbers or `A`; waits until booted, sets `adb reverse`, skips running ones), 2 stop (kill), 3 restart (same AVD, same port), 4 fix `adb reverse` now. |
| A | **App** sub menu: 1 build and install the debug app on **all** devices (compiles the code on disk, so uncommitted edits are included), 2 install the latest app and **reset app data**. Asks to confirm. |
| D | **Database** sub menu: 1 **reset** the local database's data tables (needs `MYSQL_PWD` in `scripts\.env.dev`), 2 reset everything: database, latest app and app data. Asks to confirm. |
| T | **Test tools** sub menu: 1 move every emulator to a random place in Indonesia and send once; 2 **Scenarios** (a sub menu in the sub menu; needs a linked pair and `MYSQL_PWD`): seeds the partner (member #2 by default, `s` swaps) into the dev database: moving, stationary, old position, paused, nothing shared, unreachable prep, low battery, arrive/leave at "Cafe Lumen", live request, address; alerts are queued in the viewer's inbox and the apps are reopened; 3 hold the loading screen; 4 restore it; 5 **quick login**: types the test accounts (`audit@example.com`, `audit2@example.com`) into the open sign-in screen, first device then second. The accounts must exist in the dev database. |
| 0 | Quit; stops the backend this menu started. In a sub menu, `x` or `0` goes back. |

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
