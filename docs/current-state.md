# Current state

Last updated: 2026-12-14 (PHP section below); before that 2026-12-03, state taken from code, tests and git (commit 8eb1f28), plus the phase 2 status below.

Repository: <https://github.com/MagicalWig34653/jetbrains-visual-inspector>

Phase: 0 and 1 finished. Phase 2 (MVP for static HTML) is functionally done and covered by automated
tests; only the exit criterion's remaining manual/real-engine checks and PhpStorm are open (see
"Phase 2 status" below). The owner's product decisions are in ADR 0008 and 0009 (raw answers:
`docs/research/owner-answers.json`).

## Vue adapter (2026-12-21, ADR 0012, `docs/vue.md`)

Phase 3, first adapter. On a Vue 3 Vite dev server the preview names the component under the pointer, a click
opens its `.vue` file, and "Highlight" from a `.vue` editor frames every instance. Component level only.
A component with several root elements (also teleported) counts and highlights as one instance (2026-12-22,
fixture `test-fixtures/vue-site/multi-root.html`; `verify.sh --full` passed with `VI_PHP_IMAGE=none`).
Interface: `browser-extension/src/inspector/adapter.ts`; adapter: `framework-adapters/vue/`.
Tests: `framework-adapters/vue/src` (unit), `framework-adapters/vue/e2e` (real Vite, Vue and Chromium,
`npm run test:e2e`, part of `verify.sh` and CI), `VueMessagesTest` (the E2E messages open the files).
Run in the local test IDE with screenshots: `docs/research/vue-adapter/`.

Verified 2026-12-22 (macOS arm64): `VI_PHP_IMAGE=none ./scripts/verify.sh --full` green, including the Plugin
Verifier (PhpStorm 2026.2.3 and WebStorm 2026.3 Compatible). The former macOS failure for WebStorm was the
undeclared dependency on `com.intellij.xml`. `VI_PHP_IMAGE=none` uses the host PHP: colima does not mount
worktrees on external volumes, so the PHP container cannot start there.

## Phase 2 status (2026-12-03)

| Roadmap item | Status | Evidence |
| --- | --- | --- |
| JCEF preview in a tool window, static HTML loading | Done, confirmed by the owner in WebStorm (2026-11-08) | `PreviewPanel`, `InspectorToolWindowFactory`; JCEF itself is not testable headlessly |
| Hover highlighting (overlay) | Done | `browser-extension/src/inspector/inspector.ts`, 27+ tests in `inspector.test.ts` |
| Click navigation into HTML source, feedback for unmappable elements | Done | `PageMessageHandlerTest`, fixture tests (`tbody` unmappable), `ProjectPathResolver` |
| Editor-to-preview highlight and next instance | Done, explicit action only (ADR 0009: no caret listener, so "debounced" does not apply) | `HighlightTargetTest`, `InspectorActions` |
| Exit: both directions on `static-html` with automated tests incl. unmappable | Met on 2026-11-21 | `docs/research/test-report.md` matrix, golden file `index.injected.html` |

The test chain stops at the JCEF transport, the real `OpenFileDescriptor` call and a real browser
engine; the owner covered those by hand. Open: PhpStorm by hand, an automated test for the JCEF
transport, and the deprecated-API findings of the Plugin Verifier. Remaining work is the backlog
(items 11 and following). The sections below are dated logs; the newest facts are in this table and
in "Verification status".

## Implemented

- Plugin scaffold in `plugin/`: loads in the IDE and registers a placeholder tool window.
- TypeScript toolchain in `browser-extension/`: a protocol version constant and a smoke test.
- Project tooling: agents, skills, hooks, verification scripts, CI.

**Not implemented:** JCEF preview, DOM inspector, highlighting, navigation in either direction,
bridge protocol, browser extensions, framework adapters. The design in `docs/architecture.md` is
preliminary; ADR 0004 and 0005 are `Proposed`.

## Verification status

Results of 2026-11-08 on macOS (arm64), superseded by the latest runs in the dated sections and by the run recorded in "Latest full verification" below:

| Check | Command | Result |
| --- | --- | --- |
| Repository check, secret scan | `npm run check:repo`, `npm run check:secrets` | Passed |
| Hook tests | `npm run test:hooks` | Passed, 57 of 57 |
| TypeScript typecheck | `npm run typecheck` | Passed |
| TypeScript tests | `npm test` | Passed, 1 of 1 (toolchain smoke test only) |
| Plugin build and platform tests | `cd plugin && ./gradlew clean build verifyPlugin` (Gradle 9.8.1 wrapper) | Passed, 2 of 2 |
| Plugin Verifier | same run | Compatible with PhpStorm 2026.2.3 (262.10968.76) and WebStorm 2026.3 (263.7307.202) |
| All local checks | `JDK25_HOME=<jdk> ./scripts/verify.sh --full` | Passed |
| CI on GitHub | `.github/workflows/ci.yml`, run 42470457728 for commit `393209b` | Passed: both jobs, including Plugin Verifier (Foojay provisioning worked on CI) |

**Limitation:** Foojay could not download JDK 25 locally because GitHub release downloads returned
HTTP 504 at that point. The run used a checksum-verified Azul Zulu JDK 25.0.5, passed in through
`-Porg.gradle.java.installations.paths=<jdk-home>`.

## Latest full verification (2026-12-03, macOS arm64, branch `k5/stand-aufnehmen`, docs-only changes on top of 8eb1f28)

`./scripts/verify.sh --full` was run twice: repo check, secret scan, hook tests, TypeScript typecheck and
tests, inspector bundle, PHP check and `./gradlew build` (plugin tests) all passed; the final step
`verifyPlugin` **failed locally**: PhpStorm 2026.2.3 Compatible, WebStorm 2026.3 reports
`com.intellij.lang.html.HTMLLanguage` and `com.intellij.psi.xml` as unresolved (from
`HighlightTarget.tagOffsetAt`). The cause looks like the locally cached macOS aarch64 WebStorm layout
(the verifier does not find the bundled `com.intellij.xml` plugin; adding
`<depends>com.intellij.modules.xml</depends>` only turned it into "missing mandatory dependency", so it
was reverted). The same code passed the Linux CI Verifier (run 44912241696, 2026-11-21). A re-run on Linux
in Docker failed with "No space left on device" (Docker VM disk). CI on Linux after the push and the merge of Dependabot #3 and #4 (squash, 2026-12-03): run 47206583305, both jobs
success, including the Plugin Verifier. Open: decide whether the local macOS WebStorm verification needs a workaround (backlog 12a).

## Known problems

- Plugin Verifier warnings from the `ToolWindowFactory` bridge methods are fixed (2026-12-04):
  `jvmDefault = NO_COMPATIBILITY` in `plugin/build.gradle.kts` stops Kotlin from generating them.
  Before: PhpStorm 4 deprecated and 6 experimental usages. After (Docker, `--rerun-tasks`): PhpStorm
  2026.2.3 and WebStorm 2026.3 Compatible, no usages. Host tests 87 of 87, npm tests 264 of 264.
  The Docker VM (4 GB) can OOM-kill (exit 137) the test JVM when other containers run; use the host
  `./gradlew test` then, and `-Dorg.gradle.jvmargs=-Xmx768m` for `verifyPlugin`.

## Phase 1 progress

The feasibility analysis is written (`docs/research/feasibility.md`; ADR 0004 and 0005 carry its
findings and stay `Proposed`). It was produced by the `architect` agent from documentation and
platform sources; no code or tests were run for it. The owner answered all eight follow-up
questions (ADR 0009); ADR 0004 and 0005 carry the decisions and stay `Proposed`.

## Spike 2 result (2026-11-08)

Feasible with caveats, recorded in ADR 0004. A `webServerFileHandler` (order first) injects location
attributes in memory, from the unsaved editor buffer, without writing the file. Fallback not needed.
Verified in this session with `scripts/gradle-docker.sh test verifyPlugin`: 12 of 12 tests passed
(`LocationInjectorTest` 7, `PsiOffsetTest` 1, `BuiltInServerInjectionTest` 2, `PluginSmokeTest` 2);
Plugin Verifier: Compatible with PhpStorm 2026.2.3 and WebStorm 2026.3, no new warnings. Caveats:
undocumented Netty-typed API; handler not yet gated to inspector previews; untrusted-project and
real-browser behavior unverified.

Local builds: no JDK 25 on this machine and downloads fail, so the checks above ran in Docker
(`scripts/gradle-docker.sh`, see `docs/development.md`). `./scripts/verify.sh` was not re-run.

## Spike 3 result (2026-11-08)

Coded and compiled, details in ADR 0004: product guard (WebStorm, PhpStorm), JCEF preview panel
limited to localhost URLs, `JBCefJSQuery` ping and a closed message validator, dependency on
`com.intellij.modules.jcef`. Verified in this session with `scripts/gradle-docker.sh test verifyPlugin`:
27 of 27 tests passed; Plugin Verifier Compatible with PhpStorm 2026.2.3 and WebStorm 2026.3, still
4 deprecated and 6 experimental usages from the old `ToolWindowFactory` scaffold.

**Not verified:** real JCEF rendering, the bridge round trip, the navigation veto and behavior in
PhpStorm. No test builds `PreviewPanel`; this needs `runIde` by hand (backlog item 3).

## Bridge protocol v1 (2026-11-08)

Specified in `docs/protocol.md`; implemented in `browser-extension/src/protocol.ts` and
`plugin/.../bridge/BridgeMessage.kt`, both tested against the shared `test-fixtures/protocol/vectors.json`
(202 vectors). `ProjectPathResolver` confines paths to the project, including symlink escapes.
Verified in this session: `npm test` 214 of 214, `npm run typecheck` clean,
`scripts/gradle-docker.sh test verifyPlugin` 34 of 34 tests, Plugin Verifier Compatible with both
products. ADR 0005 is now `Accepted`. Known difference: Kotlin rejects `1.0` and duplicate keys, TS
accepts `1.0` (no vector covers it).

## Phase 2 MVP wiring (2026-11-08)

Coded: in-page overlay (`browser-extension/src/inspector/`), gated injection (`PreviewGate`), click to
source (`PageMessageHandler`, `ProjectPathResolver`, `OpenFileDescriptor`), editor actions
"Highlight in Visual Inspector Preview", "Next Instance ..." and "Open Current HTML File in Visual
Inspector" (no default shortcut, no caret listener, ADR 0009). Verified in this session:
`npm test` 224 of 224, `npm run typecheck` clean, `scripts/gradle-docker.sh test verifyPlugin`
41 of 41 Kotlin tests, Plugin Verifier Compatible with PhpStorm 2026.2.3 and WebStorm 2026.3.

**Not verified (needs `runIde` by hand):** real JCEF rendering, bootstrap JS and query transport,
Alt+click navigation, highlight and next-instance on the page, the unmappable balloon, cookie-based
link following, the Open action, the missing-bundle message. The overlay DOM layer has no test.
The Phase 2 exit criterion (automated tests of both directions on the fixture) is therefore not met.

## PHP spike (2026-11-08)

Verdict feasible with caveats (ADR 0004, "Spike 5 result"). `php-support/visual-inspector-prepend.php`
rewrites static markup of included `.php` files in memory. Verified in this session with
`sh php-support/tests/check.sh` (Docker `php:8.5-cli`, opcache off and on): PASS, 23 tags and 31
attributes match independently computed offsets; HTML echoed from PHP strings gets no location. Limits:
offsets come from the file on disk, not the unsaved buffer; a UTF-8 BOM may shift offsets; opcache keeps
rewritten code, so toggling needs a restart. Not yet integrated into the plugin. `./scripts/verify.sh`
was not re-run.

## Phase 2 exit coverage (2026-11-21)

Both directions and the unmappable case are now covered by automated tests on the static-html fixture,
tied together by a golden file; the matrix with test names is in `docs/research/test-report.md`.
Verified in this session: `npm test` 264 of 264, `npm run typecheck` clean, `npm run test:hooks` 57 of 57,
`scripts/gradle-docker.sh test verifyPlugin --rerun-tasks` 87 of 87 Kotlin tests, Verifier Compatible
with both products, `php-support/tests/check.sh` PASS. Still manual:
JCEF transport, real editor open, real browser `tbody`, PhpStorm. `./scripts/verify.sh` and CI were not run.

## Test gap closing (2026-11-11)

Details and the manual `runIde` checklist: `docs/research/test-report.md`. Verified in this session:
`npm test` 258 of 258, `npm run test:hooks` 57 of 57, `scripts/gradle-docker.sh test verifyPlugin
--rerun-tasks` 85 of 85 Kotlin tests with the Verifier Compatible for both products, `php-support/tests/check.sh`
PASS. Two bugs found by new tests and fixed: the TS validator accepted `1.0` (now aligned with Kotlin and
the spec, vectors 202 to 207) and a UTF-8 BOM shifted offsets by one for files not open in an editor.
Not testable headlessly: `PreviewPanel`/JCEF, `InspectorActions`, `IdeBridgeSupport`.
`./scripts/verify.sh` and CI were not run.

## PHP in the preview (2026-11-08)

Coded (ADR 0010, `docs/php.md`): external localhost origins run the overlay only after the user
confirms that exact origin once ("Trust this origin", stored per project, revocable); the bridge also
answers `denied` for untrusted origins; highlight works on `.php` files via the HTML PSI view.
Verified in this session: `scripts/gradle-docker.sh test verifyPlugin`, 51 of 51 tests, Verifier
Compatible with both products. **Not verified:** the whole flow in a real IDE, PhpStorm, PHP PSI
view. Test server (from the repo root):
`docker run --rm -p 127.0.0.1:8000:8000 -v "$PWD":/app:ro -w /app/test-fixtures/php-site -e VISUAL_INSPECTOR_DEV=1 -e VISUAL_INSPECTOR_ROOT=/app php:8.5-cli php -d auto_prepend_file=/app/php-support/visual-inspector-prepend.php -S 0.0.0.0:8000`
then open `http://localhost:8000/index.php` in the preview and open the repo root as the project.

## Manual test results (owner, 2026-11-08, `runIde`)

Confirmed by hand: preview renders with styling (after fixing a cookie bug that made the built-in
server answer asset requests with 404; test `testSubresourcesOfPreviewedPageLoadWithCookiesOnly`),
Alt+click toggles inspect mode, hover frame appears, click moves the editor caret to the source.
After the later changes the owner also confirmed (WebStorm, `test-fixtures/demo-site`): highlight and
"Next Instance" from the editor, the unmappable notification and the Inspect toggle. Both directions
work for static HTML. Not yet confirmed: PhpStorm.

Changes after that feedback (verified: `npm test` 224 of 224, `scripts/gradle-docker.sh test verifyPlugin`
43 of 43, Verifier Compatible with both products): inspect mode starts on with a toolbar toggle,
shortcuts Ctrl+Alt+Shift+Period (highlight) and Ctrl+Alt+Shift+Comma (next instance) in the default
and both Mac keymaps (not checked for clashes), status line and notifications for each step. Manual
test project: `test-fixtures/demo-site` (open as its own project).

## PHP integrated into the plugin (2026-12-14, branch `k7/php-integrieren`)

The plugin bundles the prepend script; Tools > "Copy PHP Server Command for Visual Inspector" hands out the
`php -S` command (ADR 0011). Fixed: BOM shifted PHP offsets by one, opcache (also a file cache) kept rewritten
or old code, enabling by ini value never worked. `PhpEndToEndTest` runs that command with a real PHP server and
checks navigation and highlight for every location against IDE documents; highlighting from `.php` now also
works without PHP support (WebStorm). Verified in this session: `./gradlew test` and
`./gradlew test -PtestPhpStorm` 89 of 89, `php-support/tests/check.sh` PASS (host PHP 8.6 and Docker
`php:8.5-cli`), the Docker test server scenario above returns 32 attributes from five files. **Not verified:**
the flow by hand in a running PhpStorm (backlog 11). Limits: `docs/php.md`.

## Next task

Phase 2 remainder, backlog items 11 to 15 (test first, each with a definition of done). The owner
tries PHP in PhpStorm by hand (`docs/php.md`). Phase 3 (backlog 17): the Vue adapter is done; Svelte,
React, dev server/HMR behaviour and repeated instances in them are open.
