# Development Guide

## Prerequisites - Linux

1. Install [mise](https://mise.jdx.dev/) (manages linting tools):

   ```bash
   curl https://mise.run | sh
   ```

2. Activate mise in your shell:

   ```bash
   # For bash - add to ~/.bashrc
   eval "$(mise activate bash)"

   # For zsh - add to ~/.zshrc
   eval "$(mise activate zsh)"

   # For fish - add to ~/.config/fish/config.fish
   mise activate fish | source
   ```

   Then restart your terminal.

3. Install pipx (needed for reuse license linting):

   ```bash
   # Debian/Ubuntu
   sudo apt install pipx
   ```

4. Install Android Studio and Java 21

5. Install project tools:

   ```bash
   mise install
   ```

## Prerequisites - macOS

1. Install [mise](https://mise.jdx.dev/) (manages linting tools):

   ```bash
   brew install mise
   ```

2. Activate mise in your shell:

   ```bash
   # For zsh - add to ~/.zshrc
   eval "$(mise activate zsh)"

   # For bash - add to ~/.bashrc
   eval "$(mise activate bash)"

   # For fish - add to ~/.config/fish/config.fish
   mise activate fish | source
   ```

   Then restart your terminal.

3. Install newer bash than macOS default:

   ```bash
   brew install bash
   ```

4. Install pipx (needed for reuse license linting):

   ```bash
   brew install pipx
   ```

5. Install Android Studio and Java 21

6. Install project tools:

   ```bash
   mise install
   ```

## Compose design tokens

Wrap screens and previews in `WalletTheme` or `WalletPreview`. The app preference
selects both the Material scheme and the wallet palette. Use these APIs inside
composables.

- Use `MaterialTheme.colorScheme` for standard roles. Pair each container with
  its content color, such as `primary` and `onPrimary`.
- Import `se.digg.wallet.core.designsystem.theme.walletColors` for wallet roles.
  For example, pass `MaterialTheme.walletColors.notice.background` and
  `notice.foreground` from the same palette to a Material `Surface`.
- Use `MaterialTheme.typography` for Inter text styles. The display, heading,
  subtitle, body, small and caption tokens map to `headlineLarge`,
  `headlineMedium`, `titleLarge`, `bodyLarge`, `bodyMedium` and `bodySmall`.
- Prefer component dimensions such as `WalletTokens.Components.Notice.padding`.
  Use `WalletTokens.Spacing`, `Radius`, `Border` and `Size` for shared values.

Update shared values in `wallet-design-system` and republish the library as
described in the [setup instructions](../README.md). Check both appearances
and large text in previews or on an emulator.

## Quality Checks

### Setup

```shell
# Install all development tools
mise install

# Show all just jovs
just

# Setup shared linting tools
just setup-devtools

# Run all quality checks
just verify
```

### Available Commands

Run `just` to see all available commands. Key commands:

| Command | Description |
|---------|-------------|
| `just verify` | Run all checks (lint + test) |
| `just lint-all` | Run all linters |
| `just lint-fix` | Auto-fix linting issues |
| `just test` | Run tests |
| `just build` | Build project |
| `just clean` | Clean build artifacts |

### Linting Commands

| Command | Tool | Description |
|---------|------|-------------|
| `just lint-commits` | gommitlint | Validate commit messages |
| `just lint-secrets` | gitleaks | Scan for secrets |
| `just lint-yaml` | yamlfmt | Lint YAML files |
| `just lint-markdown` | rumdl | Lint markdown files |
| `just lint-shell` | shellcheck | Lint shell scripts |
| `just lint-shell-fmt` | shfmt | Check shell formatting |
| `just lint-actions` | actionlint | Lint GitHub Actions |
| `just lint-license` | reuse | Check license compliance |

### Fix Commands

| Command | Description |
|---------|-------------|
| `just lint-yaml-fix` | Fix YAML formatting |
| `just lint-markdown-fix` | Fix markdown formatting |
| `just lint-shell-fmt-fix` | Fix shell formatting |

---

## Workflows Overview

This project uses two main workflows for building and releasing Android applications.

## Workflow Comparison Matrix

```text
┌─────────────────────────────┬──────────────┬──────────────┐
│ Feature                     │ snapshot     │ release      │
├─────────────────────────────┼──────────────┼──────────────┤
│ TRIGGER                     │              │              │
├─────────────────────────────┼──────────────┼──────────────┤
│ When runs                   │ Manual only  │ Request tag  │
│                             │ (dispatch)   │ push         │
│ Auto trigger                │ ✗            │ ✓            │
├─────────────────────────────┼──────────────┼──────────────┤
│ WORKFLOW CALLED             │              │              │
├─────────────────────────────┼──────────────┼──────────────┤
│ Forge CI workflow           │ build-gradle-│ release-     │
│                             │ android      │ orchestrator │
├─────────────────────────────┼──────────────┼──────────────┤
│ CONFIGURATION               │              │              │
├─────────────────────────────┼──────────────┼──────────────┤
│ Config source               │ Inline       │ artifacts.yml│
│ Java version                │ Image JDK    │ Image JDK    │
│ Product flavor              │ demo         │ demo (file)  │
├─────────────────────────────┼──────────────┼──────────────┤
│ BUILDS GENERATED            │              │              │
├─────────────────────────────┼──────────────┼──────────────┤
│ Debug APK                   │ ✗            │ ✗            │
│ Release APK                 │ ✓            │ ✓            │
│ AAB (App Bundle)            │ ✓            │ ✓            │
│ Total artifacts             │ 2            │ 2            │
├─────────────────────────────┼──────────────┼──────────────┤
│ ARTIFACT FEATURES           │              │              │
├─────────────────────────────┼──────────────┼──────────────┤
│ Date stamping               │ ✗            │ ✗            │
│ Custom prefix               │ ✓            │ ✗            │
│ Flavor in name              │ ✓            │ ✗            │
│ Example name                │ snapshot -   │ Release      │
│                             │ wallet-app-  │ asset        │
│                             │ android -    │              │
│                             │ demo - APK   │              │
│                             │ release      │              │
├─────────────────────────────┼──────────────┼──────────────┤
│ SECURITY                    │              │              │
├─────────────────────────────┼──────────────┼──────────────┤
│ Android signing             │ ✓            │ ✓            │
│ GPG signing                 │ ✗            │ ✓            │
│ SBOM                        │ Build        │ ✓            │
│ SLSA attestation            │ ✗            │ ✓            │
│ Checksums                   │ ✗            │ ✓            │
├─────────────────────────────┼──────────────┼──────────────┤
│ RELEASE FEATURES            │              │              │
├─────────────────────────────┼──────────────┼──────────────┤
│ GitHub Release              │ ✗            │ ✓            │
│ CHANGELOG update            │ ✗            │ ✓            │
│ Version bump                │ ✗            │ ✓            │
│ Release notes               │ ✗            │ ✓            │
├─────────────────────────────┼──────────────┼──────────────┤
│ STORAGE                     │              │              │
├─────────────────────────────┼──────────────┼──────────────┤
│ Location                    │ Actions      │ Releases     │
│ Google Play internal track  │ ✓            │ ✓            │
│ Retention                   │ 7 days       │ Permanent    │
│ Public access               │ ✗            │ ✓            │
├─────────────────────────────┼──────────────┼──────────────┤
│ PERMISSIONS                 │              │              │
├─────────────────────────────┼──────────────┼──────────────┤
│ contents: write             │ ✗            │ ✓            │
│ packages: write             │ ✗            │ ✓            │
│ id-token: write             │ ✗            │ ✓            │
│ attestations: write         │ ✗            │ ✗            │
│ security-events: write      │ ✗            │ ✗            │
│ actions: read               │ ✓            │ ✓            │
├─────────────────────────────┼──────────────┼──────────────┤
│ USE CASE                    │              │              │
├─────────────────────────────┼──────────────┼──────────────┤
│ Purpose                     │ Manual test  │ Production   │
│                             │ builds       │ release      │
│ Frequency                   │ On-demand    │ 1-5x/month   │
│ Audience                    │ Internal QA  │ Public users │
├─────────────────────────────┼──────────────┼──────────────┤
│ WORKFLOW                    │              │              │
├─────────────────────────────┼──────────────┼──────────────┤
│ Duration                    │ 5-10 min     │ 15-25 min    │
│ Complexity                  │ Simple       │ Complex      │
│ Steps                       │ ~10          │ ~30+         │
└─────────────────────────────┴──────────────┴──────────────┘
```

## Workflows in Detail

### 1. release-snapshot-workflow.yml

**Purpose:** Create test builds for internal QA and development testing.

**When it runs:**

- Manual trigger only (workflow_dispatch)
- From GitHub Actions → Run workflow button

**What it builds:**

- Release APK (signed)
- AAB (Android App Bundle, signed)

**Where artifacts go:**

- GitHub Actions → Artifacts tab
- Retention: 7 days
- Access: Team members only
- The AAB is also uploaded to the Google Play internal track

**Artifact naming:**

```text
snapshot - wallet-app-android - demo - APK release
snapshot - wallet-app-android - demo - AAB release
```

**How to use:**

1. Go to GitHub Actions tab
2. Select "Release Snapshot Workflow"
3. Click "Run workflow" button
4. Wait 5-10 minutes
5. Download artifacts from the workflow run

**Use cases:**

- QA testing before release
- Internal demos
- Testing new features
- Development builds

---

### 2. release-workflow.yml

**Purpose:** Create official production releases for public distribution.

**When it runs:**

- Automatically when you push a signed release-request tag; the release
  creates the final `vX.Y.Z` tag itself
- Examples:
  - `release-request/v1.0.0` (stable release)
  - `release-request/v1.0.0-alpha.1` (alpha release)
  - `release-request/v1.0.0-beta.1` (beta release)
  - `release-request/v1.0.0-rc.1` (release candidate)

**What it builds:**

- Release APK (signed)
- AAB (Android App Bundle, signed)

**Where artifacts go:**

- GitHub Releases page (permanent)
- Public download links
- Access: Everyone

**What else it does:**

1. Bumps version in `gradle.properties`
2. Updates `CHANGELOG.md` with release notes
3. Generates SBOM (Software Bill of Materials)
4. Creates SLSA attestation
5. Generates checksums (SHA256)
6. Creates GitHub Release with all artifacts
7. Uploads the AAB to the Google Play internal track

**How to use:**

1. Ensure code is ready for release

2. Create and push a signed release-request tag:

   ```bash
   git tag -s release-request/v1.0.0 -m "Release v1.0.0"
   git push origin release-request/v1.0.0
   ```

3. Wait 15-25 minutes

4. GitHub Release is created automatically

5. Download APK/AAB from Releases page

**Use cases:**

- Production releases
- Public distribution
- Play Store publishing
- Official versioned releases

---

## Artifact Distribution

### release-snapshot-workflow Artifacts

**Storage:** GitHub Actions Artifacts tab

**Access:**

1. Go to repository → Actions tab
2. Click on the workflow run
3. Scroll down to "Artifacts" section
4. Download ZIP files

**Retention:** 7 days (automatically deleted)

**Visibility:** Repository members only

---

### release-workflow Artifacts

**Storage:** GitHub Releases page

**Access:**

1. Go to repository → Releases
2. Find the version (e.g., v1.0.0)
3. Download files from "Assets" section

**Retention:** Permanent

**Visibility:** Public (everyone can download)

---

## Play Store Publishing

**Important:** Both workflows upload the signed AAB of
`se.digg.wallet.demo` to the Google Play **internal** track, with
status `completed`. Neither publishes to the production track.

### Promoting a Release to Production

1. **Create the release:**

   ```bash
   git tag -s release-request/v1.0.0 -m "Release v1.0.0"
   git push origin release-request/v1.0.0
   ```

2. **Wait for release-workflow to complete** (~15-25 minutes); the AAB
   is then on the internal track

3. **Promote in Play Console:**
   - Go to Google Play Console
   - Select your app
   - Open the internal track release of that version
   - Promote it to production
   - Fill in release notes
   - Submit for review

4. **Wait for Google review** (typically 1-3 days)

---

## Configuration Files

### `.github/workflows/release-snapshot-workflow.yml`

Configures development builds:

```yaml
with:
  build-module: app
  product-flavor: demo
  build-types: release
  include-aab: true
  enable-signing: true
  artifact-name-prefix: snapshot
  include-date-stamp: false
```

The JDK comes from the forge-ci Android runtime image; the app compiles
with the Gradle toolchain the build sets (`jvmToolchain`).

### `.github/workflows/release-workflow.yml`

Configures production releases:

```yaml
with:
  artifacts-config: .forge-ci/artifacts.yml
  release-publisher: github-cli
```

### `.forge-ci/artifacts.yml`

Defines build configuration for releases:

```yaml
artifacts:
  - name: wallet-android-demo
    project-type: gradle-android
    working-directory: .
    build-type: application
    sboms: build
    publish-to:
      - google-play
    config:
      java-version: 21
      build-module: app
      product-flavor: demo
      build-types: release
      gradle-version-file: gradle.properties
      enable-android-signing: true
      package-name: se.digg.wallet.demo
      google-play-track: internal
      google-play-status: completed
```

---

## Security Features

### Development Builds (release-snapshot-workflow)

- ✓ Android app signing (keystore), as Google Play requires
- ✗ No GPG signing
- ✓ Build SBOM only (an Actions artifact)
- ✗ No SLSA attestation
- ✗ No checksums

**Why:** Speed and simplicity for testing

### Production Releases (release-workflow)

- ✓ Android app signing (keystore)
- ✓ GPG signing (optional)
- ✓ SBOM generation
- ✓ SLSA attestation
- ✓ SHA256 checksums

**Why:** Security and trust for public distribution

---

## Required Secrets

### For release-workflow (production signing)

Configure these in GitHub Settings → Secrets:

- `ANDROID_KEYSTORE` - Base64-encoded keystore file
- `ANDROID_KEYSTORE_PASSWORD` - Keystore password
- `ANDROID_KEY_ALIAS` - Key alias
- `ANDROID_KEY_PASSWORD` - Key password

### Release signing and publishing

- `RELEASE_TOKEN` - Pushes the release commit and tag
- `RELEASE_GPG_PRIVATE_KEY` - GPG key that signs the release files, commit and tag
- `RELEASE_GPG_PASSPHRASE` - Passphrase of that key
- `RELEASE_GPG_PUBLIC_KEY` - Public half of that key
- `SECRETS_PROPERTIES_BASE64` - Base64-encoded `secrets.properties` for the build
- `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` - Uploads the AAB to Google Play

### Optional secrets

- `CODE_SCANNING_TOKEN` - Uploads scan results to Code Scanning

---

## Best Practices

### Development workflow

- Use release-snapshot-workflow frequently for testing
- Always test snapshot builds before creating a release
- Keep artifact retention at 7 days to save storage

### Release workflow

- Always create signed tags for releases
- Follow semantic versioning (v1.0.0, v1.1.0, v2.0.0)
- Test thoroughly before creating release tag
- Use pre-release tags for testing (v1.0.0-rc.1)

### Versioning

- Stable releases: `v1.0.0`, `v1.1.0`, `v2.0.0`
- Alpha releases: `v1.0.0-alpha.1`
- Beta releases: `v1.0.0-beta.1`
- Release candidates: `v1.0.0-rc.1`

---

## Quick Reference

### Create dev build

```bash
# Manual trigger via GitHub UI
GitHub Actions → Release Snapshot Workflow → Run workflow
```

### Create production release

```bash
git tag -s release-request/v1.0.0 -m "Release v1.0.0"
git push origin release-request/v1.0.0
```

### Download dev builds

```text
Repository → Actions → Workflow run → Artifacts
```

### Download production release

```text
Repository → Releases → Version → Assets
```

### Publish to Play Store

```text
Play Console → Internal testing → the release whose version matches the tag → Promote release to Production
```

---

## Additional Resources

- [Android Gradle Plugin Documentation](https://developer.android.com/build)
- [Google Play Console](https://play.google.com/console)
- [Forge CI Documentation](https://github.com/diggsweden/forge-ci)
- [Semantic Versioning](https://semver.org/)
