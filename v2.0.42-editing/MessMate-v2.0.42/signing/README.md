# Permanent Android signing

`debug.jks` is deliberately committed as the shared development key. It prevents Gradle from generating a random `$HOME/.android/debug.keystore` on each new build machine.

| Permanent fallback certificate | Fingerprint |
| --- | --- |
| SHA-1 | `CB:CC:98:D6:05:48:6F:43:39:EF:FB:F2:2E:CE:00:36:9C:FD:9F:BC` |
| SHA-256 | `66:86:90:77:40:BC:8F:B3:20:B0:63:18:D3:F7:0A:E6:63:29:94:9E:DE:70:4F:DF:32:ED:B9:CE:D2:04:C1:34` |

The self-signed RSA certificate uses SHA256withRSA and is valid until 10 November 2126. Its alias is `messmate-debug`; both passwords are `android`.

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
