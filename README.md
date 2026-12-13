# Nearly

A quiet little Android app for two people. See where your partner is, how their battery is doing, and their status, without ads, analytics, or tracking SDKs, and with as little battery use as possible.

Nearly is a personal project for exactly one couple. It is open so you can read it, install it, or run your own copy.

- Android 10 or newer
- Native Kotlin app, Go backend, MySQL-compatible database, FCM for push
- Precise location is only used during a live session you or your partner start

## Install the app

1. Open the latest release on the [Releases page](https://github.com/ferdyhape/nearly/releases) and download `app-release.apk`.
2. On your phone, open the file. If Android asks, allow "Install unknown apps" for your browser or file manager, then continue.
3. Open Nearly and allow the permissions it asks for (location, notifications). For steady updates, also set battery use for Nearly to "Unrestricted" or "Not optimized".
4. Create your account on one phone, save the recovery key it shows, then tap "Create a code for my partner" and enter that 6-character code on your partner's phone.

Only two people can be paired. If you reinstall or change phone, use "Restore with recovery key" on the first screen.

## Build the app yourself

Requirements: Android Studio (or JDK 17+ and the Android SDK).

1. Create `android/local.properties` (it is gitignored) and add:
   ```properties
   sdk.dir=<path to your Android SDK>
   nearly.baseUrl=http://10.0.2.2:8085/          # debug builds; 10.0.2.2 is the emulator's host
   nearly.releaseBaseUrl=https://your-domain/     # release builds must be https
   nearly.mapKey=<your MapTiler key>              # optional, the map shows a hint without it
   ```
2. Debug build: `cd android` then `./gradlew installDebug`.
3. Release build: add a signing key with `nearly.signing.storeFile`, `nearly.signing.storePassword`, `nearly.signing.keyAlias`, and `nearly.signing.keyPassword` (or the `NEARLY_SIGNING_*` environment variables), then `./gradlew assembleRelease`. The APK ends up in `android/app/build/outputs/apk/release/`.
4. Push notifications need your own `google-services.json` from a Firebase project, placed at `android/app/google-services.json` (gitignored).
5. Optional: put a photo at `android/app/src/main/res/drawable-nodpi/loading_photo.jpg` for the loading screen. It is gitignored; without it the frame stays plain.

Never commit keys, passwords, or `google-services.json`.

## Run the backend

Requirements: Go 1.26+ and a MySQL or MariaDB database.

```bash
cd backend
export DATABASE_URL='nearly:PASSWORD@tcp(127.0.0.1:3306)/nearly?parseTime=true'
export NEARLY_ADDR='127.0.0.1:8085'   # optional
go run ./cmd/server
```

Migrations run on start. Put it behind HTTPS (a reverse proxy such as nginx or Cloudflare) before pointing a release build at it. `GET /` serves a small landing page, `GET /healthz` reports health, and every other route is the authenticated API used by the app.

For local testing with two emulators, see [docs/development/local-testing.md](docs/development/local-testing.md).

## Docs

Start at [docs/INDEX.md](docs/INDEX.md): product requirements, architecture, and the roadmap.
