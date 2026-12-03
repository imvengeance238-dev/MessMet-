# Permanent Android signing

`debug.jks` is deliberately committed as the shared development key. It prevents Gradle from generating a random `$HOME/.android/debug.keystore` on each new build machine.

| Permanent fallback certificate | Fingerprint |
| --- | --- |
| SHA-1 | `EE:B5:2E:39:F7:12:D0:AA:82:35:9C:E9:C1:5B:79:AB:BD:CC:CC:18` |
| SHA-256 | `E0:01:A2:A7:3B:62:83:DB:72:7B:F5:AD:1F:66:23:69:17:06:CE:F5:51:DF:4B:F3:5D:90:D0:1B:1D:A9:7C:CE` |

The self-signed RSA certificate uses SHA256withRSA and is valid until 9 November 2126. Its alias is `messmate-debug`; both passwords are `android`.

## Behavior without GitHub Secrets

When `KEYSTORE_BASE64` is absent, **both** `debug` and `release` builds use this exact `signing/debug.jks`. The workflow also runs `apksigner verify --print-certs` on both APKs and fails if either fingerprint differs from the table above.

This fallback is deterministic and suitable for development. Because the development key is public, configure a private release key below before distributing a production release.

## Optional private release signing

To use a separate production certificate, configure all four repository Actions Secrets:

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded private release keystore |
| `KEYSTORE_PASSWORD` | Release keystore password |
| `KEY_ALIAS` | Release private-key alias |
| `KEY_PASSWORD` | Release private-key password |

When `KEYSTORE_BASE64` is present, the workflow decodes it to `$RUNNER_TEMP/release.jks`, sets `KEYSTORE_PATH`, uses it only for release signing, and deletes it at the end of the job. Debug continues to use the permanent development key. Keep an offline backup of any production keystore and credentials; never commit them to this public repository.
