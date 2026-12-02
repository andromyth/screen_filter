# Signing key

`screen-filter-release.jks` is the **permanent** signing key for this app. It is committed
on purpose so every future rebuild keeps the same signature and can update an installed copy
in place.

| | |
|---|---|
| Keystore | `keystore/screen-filter-release.jks` |
| Alias | `screenfilter` |
| Store password | `ScreenFilterKey2026` |
| Key password | `ScreenFilterKey2026` |
| Algorithm | RSA 2048 / SHA-256 |
| Validity | 100 years (until 2126) |

Rebuild a signed APK:

```bash
./gradlew assembleRelease
# app/build/outputs/apk/release/app-release.apk
```

Verify:

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

> **Security note:** the keystore and password are public in this repository. That is fine
> for a personal/sideloaded app, but do **not** use this key for a Play Store release you
> care about — anyone with repo access could sign an update with it.
