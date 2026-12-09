# Releasing

Everything is built on GitHub Actions. Nothing is installed locally.

## One-time: create the release key

The key lives only in GitHub repository secrets. It never passes through a chat, a log or the repo.

1. Create a long random password (at least 20 characters, from a password manager).
2. Settings -> Secrets and variables -> Actions -> New repository secret: name `KEYSTORE_PASSWORD`,
   value the password.
3. Actions -> **Generate release keystore** -> Run workflow. It refuses to run if
   `KEYSTORE_BASE64` already exists.
4. Open the finished run, download the artifact `keystore-base64`, open `keystore.b64` and copy its
   whole content.
5. New repository secret: name `KEYSTORE_BASE64`, value the copied text. Then delete the artifact
   from the run page.
6. **Back up** the keystore and the password in your password manager (decode with
   `base64 -d keystore.b64 > release.p12`). If both the secrets and the backup are lost, the next
   release has to use a new key and everyone must uninstall before updating.
7. The run log prints the certificate fingerprints. They are public; keep the SHA-256 for the
   README.

## Every release

1. Edit `VERSION` (for example `0.2.0`), update `CHANGELOG.md`, commit to `main`.
2. Actions -> **Release** -> Run workflow, leave the tag empty. It tags `v<VERSION>`, builds the
   minified release APK, signs it, verifies the signature and permissions, and publishes the
   release with the APK, its SHA-256 and the signing certificate fingerprint.

`versionCode` is the workflow run number, so it only ever goes up. Without the secrets the same
workflow publishes a debug-signed pre-release instead.
