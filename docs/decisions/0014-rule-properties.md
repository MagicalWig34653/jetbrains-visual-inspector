# 0014: Properties of the chosen CSS rule

Status: Accepted (2026-12-23)

## Context

The rule list (ADR 0013) says which rules apply, not what they set. The properties of the chosen rule should
stand next to it, overridden ones struck through, with the computed values, and lead to their line.

## Decision

- The properties are a second list beside the rule list. The strongest rule is chosen at once.
- Names, values and lines come from the IDE's own text of the file (`css/CssRules.kt`), as written.
- Which declaration wins is decided in the page, which knows the cascade: `!important`, the `style`
  attribute, cascade layers, specificity, order. The `styles` message names per rule the longhands it sets
  and those it loses, how shorthands expand (asked from the browser) and the computed values.
- A shorthand is struck through only when all of its longhands are overridden. A name the browser does not
  hold for the rule is shown unjudged: nothing is claimed.
- The state is that of the click. A rule for a pseudo element, or for a state the element is not in, is
  marked "not applied right now". After a property is edited, the computed values go until the next click.

## Consequences

- Not judged: `@scope` proximity, animations and transitions, a logical property against its physical twin.
- Two declarations of one property in one rule: the later one counts, even if the browser rejects its value.
- The specificity of `:is()`, `:not()` and `:has()` adds up their arguments instead of taking the strongest
  (as before, ADR 0013), so a rare selector can win wrongly.
