# SPDX-FileCopyrightText: 2025 Digg - Agency for Digital Government
#
# SPDX-License-Identifier: CC0-1.0

# Quality checks and automation for Wallet App Android
# Run 'just' to see available commands

# Color variables
CYAN_BOLD := "\\033[1;36m"
GREEN := "\\033[1;32m"
BLUE := "\\033[1;34m"
NC := "\\033[0m"

# ==================================================================================== #
# DEFAULT - Show available recipes
# ==================================================================================== #

# Display available recipes
default:
    @printf "{{ CYAN_BOLD }} Wallet App Android{{ NC }}\n\n"
    @printf "Quick start: {{ GREEN }}just setup-devtools{{ NC }} | {{ BLUE }}just verify{{ NC }}\n\n"
    @just --list --unsorted

# ==================================================================================== #
# SETUP - Development environment setup
# ==================================================================================== #

# ▪ Install devtools and tools
[group('setup')]
install: tools-install setup-secrets

# ▪ Install the pinned development tools
[group('setup')]
setup-devtools:
    @mise install

# Copy secrets.properties.example to secrets.properties if it doesn't exist
[group('setup')]
setup-secrets:
    @[ -f "secrets.properties" ] || cp secrets.properties.example secrets.properties

# ▪ Fetch the latest Wallet Client Gateway OpenAPI spec
[group('setup')]
update-openapi-spec:
    @scripts/update-openapi-spec.sh

# Check required tools are installed
[group('setup')]
check-tools:
    @mise exec -- nanolinter check-tools --required-for-plan

# Install tools via mise
[group('setup')]
tools-install:
    @mise install

# ==================================================================================== #
# VERIFY - Quality assurance
# ==================================================================================== #

# ▪ Run all checks (linters + tests)
[group('verify')]
verify: check-tools
    @mise exec -- nanolinter verify
    @just test

# ==================================================================================== #
# LINT - Code quality checks
# ==================================================================================== #

# ▪ Run all linters with summary
[group('lint')]
lint-all:
    @mise exec -- nanolinter verify

# Validate version control
[group('lint')]
lint-version-control:
    @mise exec -- nanolinter lint version-control

# Validate commit messages
[group('lint')]
lint-commits:
    @mise exec -- nanolinter lint commits

# Scan for secrets
[group('lint')]
lint-secrets:
    @mise exec -- nanolinter lint secrets

# Lint YAML files
[group('lint')]
lint-yaml:
    @mise exec -- nanolinter lint yaml

# Lint markdown files
[group('lint')]
lint-markdown:
    @mise exec -- nanolinter lint markdown

# Lint shell scripts
[group('lint')]
lint-shell:
    @mise exec -- nanolinter lint shell

# Check shell formatting
[group('lint')]
lint-shell-fmt:
    @mise exec -- nanolinter lint shell-format

# Lint GitHub Actions
[group('lint')]
lint-actions:
    @mise exec -- nanolinter lint actions

# Check license compliance
[group('lint')]
lint-license:
    @mise exec -- nanolinter lint license

# Lint XML files
[group('lint')]
lint-xml:
    @mise exec -- nanolinter lint xml

# Lint containers (no-op for this project)
[group('lint')]
lint-container:
    @mise exec -- nanolinter lint container

# ==================================================================================== #
# LINT-FIX - Auto-fix code issues
# ==================================================================================== #

# ▪ Fix all auto-fixable issues
[group('lint-fix')]
lint-fix: lint-yaml-fix lint-markdown-fix lint-shell-fmt-fix
    #!/usr/bin/env bash
    set -euo pipefail
    printf '%s\n' "All auto-fixes completed"

# Fix YAML formatting
[group('lint-fix')]
lint-yaml-fix:
    @mise exec -- nanolinter lint yaml --fix

# Fix markdown formatting
[group('lint-fix')]
lint-markdown-fix:
    @mise exec -- nanolinter lint markdown --fix

# Fix shell formatting
[group('lint-fix')]
lint-shell-fmt-fix:
    @mise exec -- nanolinter lint shell-format --fix

# ==================================================================================== #
# TEST - Run tests
# ==================================================================================== #

# ▪ Run tests
[group('test')]
test:
    #!/usr/bin/env bash
    set -euo pipefail
    printf '%s\n' "Running tests" "./gradlew test"
    ./gradlew test
    printf '%s\n' "Tests passed"

# ==================================================================================== #
# BUILD - Build project
# ==================================================================================== #

# ▪ Build project
[group('build')]
build:
    #!/usr/bin/env bash
    set -euo pipefail
    printf '%s\n' "Building" "./gradlew build"
    ./gradlew build
    printf '%s\n' "Build completed"

# Clean build artifacts
[group('build')]
clean:
    #!/usr/bin/env bash
    set -euo pipefail
    printf '%s\n' "Cleaning" "./gradlew clean"
    ./gradlew clean
    printf '%s\n' "Clean completed"

# ==================================================================================== #
# EMULATOR - Emulator utilities
# ==================================================================================== #

# ▪ Install CA certificate on running emulator
[group('emulator')]
emulator-install-cert *ARGS:
    @scripts/emulator-install-cert.sh {{ ARGS }}

# ==================================================================================== #
# HSM E2E - Instrumented HSM test against a running wallet-ecosystem (`just up` there)
# ==================================================================================== #

# ▪ Boot emulator, install CA, run the HSM e2e test
[group('hsm-e2e')]
hsm-test *CA: hsm-emulator (hsm-install-ca CA) hsm-check

# Run the HSM e2e test on the running emulator
[group('hsm-e2e')]
hsm-check:
    @scripts/hsm-e2e/run.sh

# Boot a headless emulator
[group('hsm-e2e')]
hsm-emulator:
    @scripts/hsm-e2e/emulator.sh boot

# Stop running emulators
[group('hsm-e2e')]
hsm-emulator-stop:
    @scripts/hsm-e2e/emulator.sh stop

# Install the ecosystem CA (default: mkcert root) on the emulator without UI
[group('hsm-e2e')]
hsm-install-ca *CA:
    @scripts/hsm-e2e/install-ca.sh {{ CA }}

# ==================================================================================== #
# INTERNAL
# ==================================================================================== #
