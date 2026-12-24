# Backlog

Ordered by priority. Move finished items out via `/update-project-state`; history stays in git.

## Done (state of 2026-12-03, evidence in `docs/current-state.md` and `docs/research/test-report.md`)

- Phase 1 closed: analysis, ADR 0004/0005 accepted, spikes 2, 3 and PHP (items 1, 2, 6, 10).
- Phase 2 MVP for static HTML: preview tool window (5), overlay hover (7), click-to-source with
  unmappable feedback (8), editor-to-preview highlight and next instance (9; explicit action, ADR 0009).
- JCEF preview verified by hand by the owner in WebStorm (3).
- Phase 2 exit coverage: both directions and unmappable on `static-html`, golden file.

## Now: rest of Phase 2

Each card: write the test first and see it fail, then implement. DoD = acceptance criterion met, test
run shown green, `./scripts/verify.sh --full` green, CI green, `docs/current-state.md` updated.

11. **PhpStorm smoke.** Owner runs `docs/php.md` steps in PhpStorm and records the result in
    `docs/current-state.md`. Acceptance: preview, click-to-source and highlight work on one `.php`
    file, or each failure is a backlog card.
12. **Remove the Plugin Verifier deprecated/experimental findings** (4 deprecated, 6 experimental,
    all from `ToolWindowFactory` defaults). Test first: a Verifier check that expects zero such
    findings (extend `verifyPlugin` assertions or a script over its report). Acceptance: zero findings
    on PhpStorm 2026.2.3 and WebStorm 2026.3.
12a. ~~Local `verifyPlugin` fails for WebStorm 2026.3 on macOS~~ fixed 2026-12-22: `plugin.xml` declares the
    XML plugin (`com.intellij.xml`, optional) whose classes the plugin uses.
13. **Headless test for the JCEF bridge transport** (`PreviewPanel`, `IdeBridgeSupport`). Test first:
    a platform test with `JBCefApp.isSupported()` guard that sends a navigate message through the
    real `JBCefJSQuery`. Acceptance: round trip runs in CI or is skipped with a stated reason;
    otherwise the manual `runIde` checklist in `test-report.md` stays the gate.
14. **Test the real `OpenFileDescriptor` navigation** (replace the fake opener in one test with a
    `BasePlatformTestCase` fixture editor). Acceptance: after `navigate`, the editor caret is at the
    mapped offset.
15. **Restrict `plugin.xml` to WebStorm and PhpStorm** (ADR 0008; ADR 0009 chose a runtime guard, so this may be closed: open question to the owner, 2026-12-04; currently only
    `com.intellij.modules.platform`). Test first: product-guard/Verifier test that other products
    are reported incompatible or the plugin refuses to load. Acceptance: Verifier matrix unchanged
    for the two products.

## Next: Phase 3

16. ~~Integration of `php-support/` into the plugin~~ done 2026-12-14 (ADR 0011). The adapter interface moves
    to item 17.
17. ~~Adapter interface with the Vue adapter~~ done 2026-12-21 (ADR 0012). Then Svelte and React; dev servers and HMR; repeated component instances.
18. Chrome and Firefox extension with an authenticated local channel.

## Next: Dreamweaver parity (owner, 2026-12-22; detail and acceptance in `docs/dreamweaver-parity.md`)

In this order: 19. properties of the selected CSS rule. 20. related files bar. 21. window widths and
media queries. 22. from a tag in the code to its CSS rules. 23. page structure tree (design waits for the owner, `docs/research/dom-tree/`). 24. external browsers
(item 18). 25. editing in the preview, blocked: needs the owner's decision against ADR 0008.

## Later

- Twig and Blade evaluation.
- CI: browser-extension build once a manifest exists.
- CI: dependency audit once runtime dependencies exist. Dependabot is active already.
- Expand the Plugin Verifier matrix to all supported product and version combinations.
- Plugin icon, and a trademark review of the product name before any Marketplace submission.
- Migrate the plugin to a newer platform baseline as JetBrains retires old branches.
