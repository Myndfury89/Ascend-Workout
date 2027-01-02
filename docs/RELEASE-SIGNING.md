# Release signing

Play uploads need a signed `bundleRelease` AAB. Signing is optional for local
and CI builds: if any upload-key value is missing, Gradle leaves the release
variant unsigned and debug / existing CI keep working.

Never commit a keystore, password, or base64 keystore blob.

## Secret and property names

Gradle reads each value from the environment first, then from a Gradle property
of the same name (or the dotted alias).

| Purpose | Environment / Gradle property | Dotted alias |
| --- | --- | --- |
| Keystore file path | `ASCEND_UPLOAD_KEYSTORE_PATH` | `ascend.upload.keystore.path` |
| Keystore password | `ASCEND_UPLOAD_KEYSTORE_PASSWORD` | `ascend.upload.keystore.password` |
| Key alias | `ASCEND_UPLOAD_KEY_ALIAS` | `ascend.upload.key.alias` |
| Key password | `ASCEND_UPLOAD_KEY_PASSWORD` | `ascend.upload.key.password` |

GitHub Actions also needs:

| Purpose | Actions secret |
| --- | --- |
| Base64 of the upload keystore file | `ASCEND_UPLOAD_KEYSTORE_BASE64` |
| Keystore password | `ASCEND_UPLOAD_KEYSTORE_PASSWORD` |
| Key alias | `ASCEND_UPLOAD_KEY_ALIAS` |
| Key password | `ASCEND_UPLOAD_KEY_PASSWORD` |

The **Release bundle** workflow (`.github/workflows/release-bundle.yml`) is
manual (`workflow_dispatch`) and also runs on `v*` tags. It does not run on
pull requests. When the four Actions secrets are absent, the job prints a
notice, builds an unsigned AAB, and still succeeds.

## Create the upload key

Matt creates the keystore locally. Use a unique alias and store the file
outside the repo.

```bash
keytool -genkeypair -v \
  -keystore ascend-upload.jks \
  -alias ascend-upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

`keytool` prompts for the keystore password, key password, and certificate
identity. Keep those values in a password manager. Do not paste them into the
repo, a PR, or chat.

Encode the keystore for the GitHub secret (the output is the secret value):

```bash
base64 -w 0 ascend-upload.jks
```

On macOS use `base64 -i ascend-upload.jks` instead of `-w 0`.

## Local signed bundle

```bash
export ASCEND_UPLOAD_KEYSTORE_PATH=/absolute/path/to/ascend-upload.jks
export ASCEND_UPLOAD_KEYSTORE_PASSWORD=...
export ASCEND_UPLOAD_KEY_ALIAS=ascend-upload
export ASCEND_UPLOAD_KEY_PASSWORD=...
./gradlew :app:bundleRelease
```

The AAB is written to `app/build/outputs/bundle/release/app-release.aab`.
