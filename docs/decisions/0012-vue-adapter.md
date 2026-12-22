# 0012: Vue adapter reads Vue's development data; component-level mapping

Status: Accepted (2026-12-21, taken by the agent within the task; the owner may overrule)

## Context

Vue templates are compiled in the browser's module graph; the IDE cannot inject attributes into a dev server's
responses (ADR 0004). ADR 0011 postponed the adapter interface until this second implementation.

## Decision

- Interface `FrameworkAdapter.locate(element)` in `browser-extension/src/inspector/adapter.ts`. Overlay, bridge,
  highlighting and navigation stay shared; a `data-vi-src` attribute wins over adapters.
- The Vue adapter (`framework-adapters/vue/`) reads `el.__vnode.ctx` (the component whose template wrote the
  element, also for slot content), falling back to `__vueParentComponent`, and the `__file` the Vite plugin records.
- Nothing is added to the user's project (no Vite inspector plugin).
- One instance is one component instance, not one root element: instances are grouped by the Vue
  instance, so fragments and teleported roots count and highlight together.
- The host passes the project roots to the page; only `.vue` files below them, outside `node_modules`, are
  mapped, and the IDE validates the path again.

## Consequences

- Granularity is the component file (offset 0). Line-level mapping would need build instrumentation.
- Vue 3 development builds with Vite only. Production builds, Vue 2 and dev servers whose file paths differ from
  the IDE's (containers, VMs) stay unmapped. webpack or Vue CLI builds that record relative `__file` values are
  unmapped too.
- `__vnode` and `__file` are Vue internals; the E2E test against a real Vue app guards them.
