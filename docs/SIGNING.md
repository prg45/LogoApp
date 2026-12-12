# Signing (installing new builds as updates)

Android installs a new APK over an existing app only if both are signed with the same key.
Otherwise the old app has to be removed first, and with it all its data (progress, photos,
settings).

- `signing/logoapp.p12.enc` is the app's signing key (PKCS #12, alias `logoapp`), encrypted
  with AES-256 (`openssl enc -aes-256-cbc -pbkdf2 -iter 200000`). It is useless without the
  passphrase.
- The passphrase is stored as the repository secret **`SIGNING_PASSPHRASE`**
  (GitHub › Settings › Secrets and variables › Actions). It is also the password of the key
  itself. Keep a copy in a password manager: GitHub never shows secrets again, and without
  the passphrase future builds cannot update the installed app.
- CI decrypts the key into a temporary folder for each build (`.github/workflows/build.yml`),
  and `app/build.gradle.kts` signs the APK with it. Each CI build also gets a higher
  `versionCode` (the run number).
- Local builds and builds without the secret use the usual debug key; CI then shows a warning.

To replace the key (e.g. if the passphrase is lost): create a new PKCS #12 key with alias
`logoapp`, encrypt it as above, replace the file and the secret. The installed app must then be
removed once more.
