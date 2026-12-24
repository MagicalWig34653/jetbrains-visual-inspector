# DOM tree view: design proposal (2026-12-24, card F5BC2797)

**Not built.** These are rendered HTML mockups (`mockup.html`), not screenshots of the plugin. The interface is
built only after the owner accepts the design. Captions are German because they address the owner.

Real in the pictures: the preview (inspector bundle in Chromium on `test-fixtures/php-site/shop.php`), the page's
elements, the rules that apply to `p.lead` and their source lines. Drawn: the IDE frame, the tree and the panes.
Not verified in an IDE.

| File | Check here |
| --- | --- |
| `2-narrow-*.png` | The whole flow at phone width: preview, tree, code, origin of the styles |
| `1-overview-*.png` | The same in a wide tool window, styles beside the tree |
| `3-states-*.png` | Nothing selected, loading, page not loaded, rule without a line, element without a source location, rule not applied right now |
| `4-long-page-*.png` | Long tree and many rules: both scroll on their own, the selection is scrolled into view |

Both directions: a click in the preview marks tree and code; a click in the tree frames the element in the
preview and goes to its line.

Kept from today's interface: "strongest first", the `@media` condition, "not applied right now", the computed
values, "Revoke trust" and the notice for an element without a source location (tree marked, editor stays,
offer to go to the nearest ancestor with a location).

Proposed: the existing rule list and property list (ADR 0013, 0014) become the one "Styles" pane beside the
tree. No second list stays.

Prepared without interface: `inheritedStyles` in `browser-extension/src/inspector/styles.ts` (which ancestor
rules reach the element, and what is overridden; `inherit`, `unset` and `revert` override nothing). Not sent
to the IDE yet. Limit: browser default styles are
not rules, so where they win over an inherited value the ancestor's declaration still looks in effect.
