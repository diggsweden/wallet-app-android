# Wallet Android

---

[![REUSE](https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fapi.reuse.software%2Fstatus%2Fgithub.com%2Fdiggsweden%2Fwallet-app-android&query=status&style=for-the-badge&label=REUSE)](https://api.reuse.software/info/github.com/diggsweden/wallet-app-android)

[![Tag](https://img.shields.io/github/v/tag/diggsweden/wallet-app-android?style=for-the-badge&color=green)](https://github.com/diggsweden/wallet-app-android/tags)

[![OpenSSF Scorecard](https://api.scorecard.dev/projects/github.com/diggsweden/wallet-app-android/badge?style=for-the-badge)](https://scorecard.dev/viewer/?uri=github.com/diggsweden/wallet-app-android)

## Getting started

---

You must add the API keys by copying the secrets.properties.example file and renaming it to
secrets.properties in the root folder of the project.

```bash
cp secrets.properties.example secrets.properties
```

Or using just:

```bash
just setup-secrets
```

Open secrets.properties and fill in the missing API keys.

---

## Android Studio sync with design tokens

If Android Studio reports `Unknown build name: ': (:android)'` during Gradle sync, check out
`wallet-design-tokens` at the version in `gradle/libs.versions.toml` and add this to
`local.properties`. Adjust the path if your checkout is elsewhere.

```properties
walletDesignTokensBuild=../wallet-design-tokens/android
```

In Android Studio, run **File > Sync Project with Gradle Files**. Remove the property to return
to the Git source dependency.

## Build Flavours

The project defines these two product flavours:

- **local** – Local development/testing environment
- **demo** – Demo environment

### Build a Specific Flavour

In Android Studio:

Open Build

Select Build Variant

Choose the desired variant from the dropdown menu

- **localDebug**
- **demoDebug**

---

## Running the Android app against a local setup

To run the app against a local setup of wallet-ecosystem you have to fetch and follow the steps
described [in the wallet-ecosystem repository](https://github.com/diggsweden/wallet-ecosystem).
After you have successfully got the wallet-ecosystem running on your machine build the Android app
with the localDebug build variant on your emulator.

### Setup platform-tools

Make sure that the path to your platform-tools is added in the ~/.zshrc.

```bash
nano ~/.zshrc
```

If you do not have a path to your platform-tools add it here. If you are using the default install
location you can add the following line, otherwise locate your installation and add that path
instead:

```bash
export PATH=$PATH:$HOME/Library/Android/sdk/platform-tools
```

To verify that it is correctly setup this command (it should return adb version) if correctly setup.

```bash
adb version
```

### Installing the CA certificate on the emulator

The local setup uses TLS certificates issued by a local CA (
via [mkcert](https://github.com/FiloSottile/mkcert)). To make the emulator trust these certificates,
run:

```bash
just emulator-install-cert
```

Or directly:

```bash
./scripts/emulator-install-cert.sh
```

This pushes the mkcert root CA certificate to the emulator and opens the certificate settings.
Follow the on-screen instructions to install it as a trusted CA certificate.

You can also pass a custom certificate path:

```bash
just emulator-install-cert /path/to/cert.pem
```

**To install the certificate click:**
CA Certificate -> CA Certificate (on "Install a certificate" page) -> "Install anyway" -> Select "
Downloads" from the hamburger menu -> Now click on the file "rootCA.pem"

Your device is now ready to connect to your local services.

### HSM e2e test

`HsmOperationsE2ETest` runs the onboarding, signing and HSM key operations
against a running
[wallet-ecosystem](https://github.com/diggsweden/wallet-ecosystem).
Start the ecosystem with `just up` there, then run:

```bash
just hsm-test
```

This boots a headless emulator (`google_apis` image), installs the mkcert root
CA without UI and runs the test with the `local` flavor. Tests skip if the
gateway is unreachable.

## Local Testing with JaCoCo

---

JaCoCo (Java Code Coverage) is used to measure unit test coverage locally. Follow the steps below to
run tests and generate a coverage report.

### Step 1 — Discover available coverage tasks (optional)

To list all available coverage-related Gradle tasks:

```bash
./gradlew tasks --all | grep -i coverage
```

### Step 2 — Run the unit tests and generate the coverage report

Run tests and produce the HTML/XML coverage report in one step. Choose the variant that matches your
build:

**localDebug** (default for local development):

```bash
./gradlew createLocalDebugUnitTestCoverageReport
```

**demoDebug** (demo flavor):

```bash
./gradlew createDemoDebugUnitTestCoverageReport
```

Or run both at once:

```bash
./gradlew createLocalDebugUnitTestCoverageReport createDemoDebugUnitTestCoverageReport
```

Or using just:

```bash
just test
```

### Step 3 — View the report

Open the generated HTML report in a browser:

**localDebug:**

```bash
open app/build/reports/coverage/test/local/debug/index.html
```

**demoDebug:**

```bash
open app/build/reports/coverage/test/demo/debug/index.html
```

The report shows overall coverage percentages and highlights which lines, branches, and methods are
covered or missed.

---

## Licenses

---

Source code is EUPL-1.2. Most other assets are CC0-1.0

Copies from Google Play Store are licensed under their store EULA plus our Terms of Use; that
doesn’t change the EUPL license for the source.
