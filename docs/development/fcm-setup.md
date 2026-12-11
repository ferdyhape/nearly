# FCM setup: what only the owner can do

The code can wake a phone through FCM, but these steps need your Google, server, and device access. Nothing here is committed to the repository.

## 1. Firebase / Google (browser)

1. Open Firebase Console, project of Nearly, then **Project settings > Service accounts**.
2. Click **Generate new private key**. A JSON file downloads. Treat it as a password.
3. Confirm **Cloud Messaging API (V1)** is enabled (Project settings > Cloud Messaging). If it says disabled, enable it in Google Cloud Console > APIs & Services.
4. Confirm `google-services.json` (already in `android/app/`, gitignored) belongs to the same project and to package `com.ferdyhape.nearly`. SHA fingerprints are not needed for FCM; leave them empty.

## 2. Server (aaPanel / VPS)

1. Upload the service-account JSON to a folder outside the web root, for example `/www/wwwroot/nearly-secrets/fcm.json`, with `chmod 600` and the backend user as owner.
2. Add the environment variable to the backend process (aaPanel > Go project > environment): `FCM_SERVICE_ACCOUNT_FILE=/www/wwwroot/nearly-secrets/fcm.json`.
3. Deploy the new backend build and restart it. The new migration (`00007_push_tokens`) runs on start; take a database backup first.
4. Make sure the server can reach `fcm.googleapis.com` and `oauth2.googleapis.com` over HTTPS (outbound).

## 3. Devices

1. Install the new APK on both phones (push needs Google Play services; use an emulator image with the Play Store icon).
2. Open the app once while online so it registers its token.
3. Test: close the app on phone B (swipe away, not force stop), tap request live on phone A, and check B starts sharing within a few seconds.
4. On some brands (Xiaomi, Oppo, Vivo, Samsung) allow auto-start and set battery to Unrestricted for Nearly, or push can be delayed.

## 4. Release and housekeeping

1. Upload the new APK to the GitHub Release.
2. Push the branch and open the pull request (the agent does not push).
3. Back up the release keystore (`nearly-release.jks`) and its password somewhere safe; losing it blocks updates.
4. Cloudflare: SSL/TLS > Overview > **Full (strict)**, and SSL/TLS > Edge Certificates > **Always Use HTTPS**.
5. Restrict the MapTiler key to the app and domain in the MapTiler dashboard.
6. If the service-account key ever leaks, delete it in Firebase > Service accounts and generate a new one.
