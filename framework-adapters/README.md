# Framework adapters

Each adapter will be one npm workspace at `framework-adapters/<name>/` and will only answer
"which source location produced this DOM element?". Bridge, UI, highlighting and editor navigation
stay shared. See [`docs/architecture.md`](../docs/architecture.md).

**Status:** `vue/` exists (component-level, [ADR 0012](../docs/decisions/0012-vue-adapter.md), [usage](../docs/vue.md)); the
interface is `browser-extension/src/inspector/adapter.ts`. React and Svelte are planned for phase 3, PHP
templates for phase 4.
