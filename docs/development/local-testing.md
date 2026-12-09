# Local Testing on Emulators

**Status:** Living document · **Related:** [codebase-map.md](codebase-map.md), [checklist.md](checklist.md)

How to run the backend and the Android app locally and test with one or two emulators from Android Studio. Windows, no admin rights needed.

## One-time setup

1. Local MySQL 8 with a dedicated `nearly_dev` user and database (never the shared account, never the production VPS).
2. Copy `scripts\env.dev.example` to `scripts\.env.dev` (gitignored, never commit it) and put your local `DATABASE_URL` in it.
3. In `android\local.properties` (gitignored) add `nearly.baseUrl=http://localhost:8085/`. The emulator reaches your computer through `adb reverse`, so no firewall change is needed. Then Sync and do a full Run in Android Studio (not Apply Changes) so the setting is picked up.

## Every session

Open one terminal and leave it running:

```powershell
powershell -ExecutionPolicy Bypass -File "<repo>\scripts\dev-emulators.ps1" -Watch
```

It starts the backend on `127.0.0.1:8085` (unless one is already running), applies `adb reverse tcp:8085 tcp:8085` to every emulator, and re-applies it after Android Studio reinstalls the app or an emulator restarts. Ctrl+C stops the backend and the watcher.

Then Run the app from Android Studio on each emulator (two emulators: create a second one in Device Manager, pick the device in the dropdown, Run).

## Other commands

| Command | Effect |
| --- | --- |
| `dev-emulators.ps1` | One-off: apply `adb reverse` and check `/healthz`. |
| `dev-emulators.ps1 -Install` | Build and install the debug app on **all** connected devices (avoids one device keeping an old build). Can be combined with `-Watch`. |
| `dev-emulators.ps1 -ResetApp` | **Opt-in.** Clear app data (account, token) on all devices. |
| `dev-emulators.ps1 -ResetDb` | **Opt-in.** Empty the local database's data tables. Needs `MYSQL_PWD` (in `.env.dev` or the shell). |

Nothing is reset unless a reset flag is given.

## Manual pairing test (PRD 01)

A creates an account, saves the recovery key and creates a link code; B creates an account and enters A's code. While A's code screen is visible it updates to "paired" by itself within about 3 seconds (spec Decision #47). Also try: wrong, expired and reused codes; a third account using a used code; unlink; recovery with the recovery key after `-ResetApp`.

## Troubleshooting

- "Couldn't reach the server": the backend is not running (check `http://localhost:8085/healthz`) or `adb reverse` is missing; run the script again.
- "Couldn't reach the server" on only one device: that device may have an old build (Android Studio installs only to the selected device). Run the script with `-Install`.
- Each terminal can run only one long-running command; use a second terminal for anything else.
