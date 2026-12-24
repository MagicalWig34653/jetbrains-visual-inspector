#!/usr/bin/env bash
# Runs every check that exists today and fails on the first error.
#   ./scripts/verify.sh           repository, hooks, TypeScript, plugin build and tests
#   ./scripts/verify.sh --full    additionally runs the JetBrains Plugin Verifier (large download)
# Set JDK25_HOME to use a specific JDK 25 instead of auto-detection or Foojay download.
set -euo pipefail
cd "$(dirname "$0")/.."

GRADLE_ARGS=(--no-daemon)
if [[ -n "${JDK25_HOME:-}" ]]; then
  GRADLE_ARGS+=("-Porg.gradle.java.installations.paths=${JDK25_HOME}")
fi

CURRENT_STEP="startup"
step() { CURRENT_STEP="$1"; printf '\n==> %s\n' "$1"; }

# Name the failing step; exit 127 means a command is missing in this environment.
on_error() {
  local code=$?
  printf '\nFAILED in step "%s" (exit %s).\n' "$CURRENT_STEP" "$code" >&2
  [[ $code -eq 127 ]] && echo "Exit 127 = command not found: install the missing tool (see docs/development.md, Prerequisites)." >&2
  return 0
}
trap on_error ERR

step "Required tools"
missing=()
for tool in node npm; do command -v "$tool" >/dev/null 2>&1 || missing+=("$tool"); done
if [[ -n "${JDK25_HOME:-}" ]]; then
  [[ -x "$JDK25_HOME/bin/java" ]] || missing+=("java in JDK25_HOME=$JDK25_HOME")
else
  command -v java >/dev/null 2>&1 || [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]] || missing+=("java (JDK 21+ to run Gradle)")
fi
if [[ ${#missing[@]} -gt 0 ]]; then
  echo "verify.sh needs: ${missing[*]}. Node 24+ and a JDK 21+ must be on PATH; see docs/development.md." >&2
  exit 127
fi
[[ -d node_modules ]] || { echo "node_modules missing: run 'npm ci' once first." >&2; exit 1; }

step "Repository and agent setup"
node scripts/check-repo.mjs

step "Secret scan (tracked files)"
node .claude/hooks/secret-scan.mjs --all

step "Hook tests"
npm run --silent test:hooks

step "Release file tests"
npm run --silent test:release

step "TypeScript typecheck"
npm run --silent typecheck

step "TypeScript tests"
npm --silent test

step "Inspector bundle (packaged into the plugin)"
npm run --silent build:inspector -w browser-extension

step "End-to-end tests (PHP pages and a Vue app in a real browser)"
npm run --silent test:e2e

step "PHP support spike check (skips without Docker or php)"
php-support/tests/check.sh

step "Plugin build and tests"
(cd plugin && ./gradlew "${GRADLE_ARGS[@]}" build)

if [[ "${1:-}" == "--full" ]]; then
  step "JetBrains Plugin Verifier"
  (cd plugin && ./gradlew "${GRADLE_ARGS[@]}" verifyPlugin)
fi

printf '\nAll checks passed.\n'
