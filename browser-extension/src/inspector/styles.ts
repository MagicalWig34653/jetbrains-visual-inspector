/**
 * CSS side of the inspector: which style rules apply to an element (and where the IDE can find them),
 * which elements a selector matches, and keeping linked stylesheets in step with the editor.
 */
import { labelOf, locationOf } from "./core.ts";

/** One rule that applies to the clicked element. */
export interface RuleRef {
  /** Selector text of the rule, preceded by the selectors it is nested in. */
  selector: string[];
  /** How many rules with the same selector chain come before it in the same stylesheet. */
  nth: number;
  /** Address path of a stylesheet file, or `src`: "path:offset" of the `<style>` tag. */
  href?: string;
  src?: string;
  media?: string;
  /** Longhand properties the browser holds for this rule. */
  set: string[];
  /** Those of them another declaration overrides on this element. */
  lost: string[];
  /** The rule does not style the element itself right now (pseudo element, or a state such as `:focus`). */
  inactive?: boolean;
}

export interface RuleState {
  set: string[];
  lost: string[];
}

export interface StylesReport {
  tag: string;
  label?: string;
  /** Web root inside the project, as the PHP script reports it. */
  docroot?: string;
  /** Project files that own elements on the page. */
  sources: string[];
  /** "path:offset" of the element, when it has one. */
  element?: string;
  inline: boolean;
  /** Strongest first. */
  rules: RuleRef[];
  /** The same for the `style` attribute. */
  inlineState?: RuleState;
  /** Shorthands whose longhands all occur above, with the longhands the browser expands them to. */
  shorthands: Record<string, string[]>;
  /** Computed values of the element for every property above. */
  computed: Record<string, string>;
}

const MAX_RULES = 40;
const MAX_PROPERTIES = 200;
const MAX_COMPUTED = 400;
const MAX_VALUE = 200;
const SHORTHANDS = (
  "all animation background background-position border border-block border-block-color border-block-end " +
  "border-block-start border-block-style border-block-width border-bottom border-color border-image " +
  "border-inline border-inline-color border-inline-end border-inline-start border-inline-style " +
  "border-inline-width border-left border-radius border-right border-style border-top border-width " +
  "column-rule columns contain-intrinsic-size container flex flex-flow font font-synthesis font-variant gap " +
  "grid grid-area grid-column grid-row grid-template inset inset-block inset-inline list-style margin " +
  "margin-block margin-inline mask offset outline overflow overscroll-behavior padding padding-block " +
  "padding-inline place-content place-items place-self scroll-margin scroll-margin-block " +
  "scroll-margin-inline scroll-padding scroll-padding-block scroll-padding-inline text-decoration " +
  "text-emphasis text-wrap transition white-space"
).split(" ");
const MAX_WALKED = 20000;
const LIVE = "data-vi-live";
// Pseudo elements and user-action states: the rule still belongs to the element, so they always match here.
const DYNAMIC = /::?(?:before|after|first-line|first-letter)\b|::[a-z-]+(?:\([^)]*\))?|:(?:hover|focus-visible|focus-within|focus|active|visited)\b/g;

export function matchable(selector: string): string {
  return selector.replace(DYNAMIC, ":not(#vi-none)");
}

function matches(el: Element, selector: string): boolean {
  try {
    return el.matches(matchable(selector));
  } catch {
    return false;
  }
}

/** Splits a selector list at its top-level commas. */
export function splitList(selector: string): string[] {
  const parts: string[] = [];
  let depth = 0;
  let start = 0;
  for (let i = 0; i < selector.length; i++) {
    const c = selector[i];
    if (c === "(" || c === "[") depth++;
    else if (c === ")" || c === "]") depth--;
    else if (c === "," && depth === 0) {
      parts.push(selector.slice(start, i).trim());
      start = i + 1;
    }
  }
  parts.push(selector.slice(start).trim());
  return parts;
}

/** Ids, classes (with attributes and pseudo classes) and types of one complex selector, as one number. */
export function specificity(selector: string): number {
  let rest = selector.replace(/:where\([^()]*\)/g, "").replace(/:(?:is|not|has)\(/g, " ").replace(/\)/g, " ");
  const count = (pattern: RegExp) => {
    const found = rest.match(pattern)?.length ?? 0;
    rest = rest.replace(pattern, " ");
    return found;
  };
  const attributes = count(/\[[^\]]*\]/g);
  const elements = count(/::[\w-]+/g);
  const ids = count(/#[\w-]+/g);
  const classes = count(/\.[\w-]+|:[\w-]+/g);
  const types = count(/(?<![\w-])[a-zA-Z][\w-]*/g);
  return ids * 10000 + (classes + attributes) * 100 + types + elements;
}

/** The full selector of a nested rule. */
function compose(parent: string, selector: string): string {
  if (!parent) return selector;
  return selector.includes("&") ? selector.replaceAll("&", `:is(${parent})`) : `:is(${parent}) ${selector}`;
}

interface Found extends Omit<RuleRef, "set" | "lost" | "inactive"> {
  weight: number;
  order: number;
  style: CSSStyleDeclaration;
  layer: number[];
  /** Specificity of the selectors that match the element right now; -1 when none does. */
  active: number;
}

/** What decides between two declarations of one property. */
interface Rank {
  important: boolean;
  inline: boolean;
  layer: number[];
  weight: number;
  order: number;
}

/** Positive when `a` beats `b` in the cascade. */
function compare(a: Rank, b: Rank): number {
  if (a.important !== b.important) return a.important ? 1 : -1;
  const direction = a.important ? -1 : 1;
  if (a.inline !== b.inline) return a.inline ? 1 : -1;
  for (let i = 0; i < Math.max(a.layer.length, b.layer.length); i++) {
    // Outside a layer is stronger than inside one; `!important` turns the layer order around.
    const difference = (a.layer[i] ?? Number.MAX_SAFE_INTEGER) - (b.layer[i] ?? Number.MAX_SAFE_INTEGER);
    if (difference) return difference * direction;
  }
  return a.weight - b.weight || a.order - b.order;
}

function propertiesOf(style: CSSStyleDeclaration): string[] {
  return Array.from(style).slice(0, MAX_PROPERTIES);
}

export function collectRules(
  el: Element,
  sheets: Iterable<CSSStyleSheet> = document.styleSheets,
  /** Filled with the properties whose winning declaration only hands the parent's value through. */
  passing?: Set<string>,
): { rules: RuleRef[]; inlineState?: RuleState } {
  const found: Found[] = [];
  let walked = 0;
  const layers = new Map<string, number>();
  let anonymous = 0;

  /** The rank path of a layer inside `parent`; layers are ordered by their first appearance. */
  function layerOf(name: string, parent: { name: string; rank: number[] }): { name: string; rank: number[] } {
    let full = parent.name;
    const rank = [...parent.rank];
    for (const part of name ? name.split(".") : [`#${++anonymous}`]) {
      full = `${full}.${part}`;
      if (!layers.has(full)) layers.set(full, layers.size);
      rank.push(layers.get(full)!);
    }
    return { name: full, rank };
  }
  const unlayered = { name: "", rank: [] as number[] };

  function sheetRef(sheet: CSSStyleSheet): { href: string } | { src: string } | null {
    const owner = sheet.ownerNode as Element | null;
    const live = owner?.getAttribute?.(LIVE);
    if (live) return { href: live };
    if (sheet.href) {
      const url = new URL(sheet.href, location.href);
      return url.origin === location.origin ? { href: url.pathname } : null;
    }
    const at = owner ? locationOf(owner) : null;
    return at ? { src: `${at.path}:${at.offset}` } : null;
  }

  function walkSheet(sheet: CSSStyleSheet, active: boolean, media?: string, layer = unlayered): void {
    const ref = sheetRef(sheet);
    let rules: CSSRuleList;
    try {
      rules = sheet.cssRules; // throws for stylesheets of other origins
    } catch {
      return;
    }
    const seen = new Map<string, number>();

    function walk(list: CSSRuleList, chain: string[], parent: string, on: boolean, query?: string, within = layer): void {
      for (const rule of list as unknown as Iterable<any>) {
        if (++walked > MAX_WALKED) return;
        if (typeof rule.selectorText === "string") {
          const next = [...chain, rule.selectorText as string];
          const key = next.join("\n");
          const nth = seen.get(key) ?? 0;
          seen.set(key, nth + 1);
          const full = compose(parent, rule.selectorText);
          if (on && ref) {
            const hit = splitList(full).filter((part) => matches(el, part));
            if (hit.length) {
              found.push({
                selector: next, nth, ...ref, ...(query ? { media: query } : {}),
                weight: Math.max(...hit.map(specificity)), order: found.length, style: rule.style, layer: within.rank,
                active: Math.max(-1, ...hit.filter((part) => matchesNow(el, part)).map(specificity)),
              });
            }
          }
          if (rule.cssRules?.length) walk(rule.cssRules, next, full, on, query, within);
        } else if (rule.styleSheet) {
          const imported = typeof rule.layerName === "string" ? layerOf(rule.layerName, within) : within;
          walkSheet(rule.styleSheet, on && applies(rule.media?.mediaText), query, imported);
        } else if (on && rule.nameList) {
          for (const name of rule.nameList) layerOf(name, within);
        } else if (rule.cssRules) {
          const mediaText: string | undefined = rule.media?.mediaText;
          const supported = mediaText !== undefined || rule.containerName !== undefined || supports(rule.conditionText);
          const inner = on && rule.constructor.name === "CSSLayerBlockRule" ? layerOf(rule.name, within) : within;
          walk(rule.cssRules, chain, parent, on && applies(mediaText) && supported, mediaText || query, inner);
        }
      }
    }

    walk(rules, [], "", active, media);
  }

  for (const sheet of sheets) {
    if (!sheet.disabled) walkSheet(sheet, applies(sheet.media?.mediaText), sheet.media?.mediaText || undefined);
  }
  found.sort((a, b) => b.weight - a.weight || b.order - a.order);

  const inline = (el as HTMLElement).style;
  const winners = new Map<string, { rank: Rank; owner: CSSStyleDeclaration }>();
  const enter = (style: CSSStyleDeclaration, rank: Omit<Rank, "important">) => {
    for (const name of propertiesOf(style)) {
      const next = { ...rank, important: style.getPropertyPriority(name) === "important" };
      const best = winners.get(name);
      if (!best || compare(next, best.rank) > 0) winners.set(name, { rank: next, owner: style });
    }
  };
  for (const rule of found) {
    if (rule.active >= 0) enter(rule.style, { inline: false, layer: rule.layer, weight: rule.active, order: rule.order });
  }
  if (inline) enter(inline, { inline: true, layer: [], weight: 0, order: 0 });
  if (passing) {
    for (const [name, { owner }] of winners) {
      if (/^(inherit|unset|revert)$/.test(owner.getPropertyValue(name).trim())) passing.add(name);
    }
  }

  const stateOf = (style: CSSStyleDeclaration, active: boolean): RuleState => {
    const set = propertiesOf(style);
    return { set, lost: active ? set.filter((name) => winners.get(name)!.owner !== style) : [] };
  };
  return {
    rules: found.slice(0, MAX_RULES).map(({ weight: _weight, order: _order, style, layer: _layer, active, ...rule }) => ({
      ...rule,
      ...stateOf(style, active >= 0),
      ...(active >= 0 ? {} : { inactive: true }),
    })),
    ...(el.hasAttribute("style") && inline ? { inlineState: stateOf(inline, true) } : {}),
  };
}

function matchesNow(el: Element, selector: string): boolean {
  try {
    return el.matches(selector);
  } catch {
    return false;
  }
}

/** Shorthands that can be judged from `present`, and the computed value of everything. */
function values(el: Element, present: Set<string>): Pick<StylesReport, "shorthands" | "computed"> {
  const scratch = document.createElement("div").style;
  const shorthands: Record<string, string[]> = {};
  for (const name of SHORTHANDS) {
    scratch.cssText = "";
    scratch.setProperty(name, "initial");
    const longhands = Array.from(scratch);
    if (longhands.length && longhands.length <= MAX_PROPERTIES && longhands.every((l) => present.has(l))) {
      shorthands[name] = longhands;
    }
  }
  const style = getComputedStyle(el);
  const computed: Record<string, string> = {};
  for (const name of [...Object.keys(shorthands), ...present].slice(0, MAX_COMPUTED)) {
    const value = style.getPropertyValue(name).trim();
    if (value) computed[name] = value.slice(0, MAX_VALUE);
  }
  return { shorthands, computed };
}

function applies(mediaText: string | undefined): boolean {
  return !mediaText || matchMedia(mediaText).matches;
}

function supports(condition: string | undefined): boolean {
  if (!condition) return true;
  try {
    return CSS.supports(condition);
  } catch {
    return true;
  }
}

function docroot(): string | undefined {
  const value = /(?:^|;\s*)vi_docroot=([^;]*)/.exec(document.cookie)?.[1];
  if (!value) return undefined;
  try {
    return decodeURIComponent(value);
  } catch {
    return undefined;
  }
}

export function stylesReport(el: Element, sources: string[]): StylesReport {
  const at = locationOf(el);
  const label = labelOf(el);
  const root = docroot();
  const collected = collectRules(el);
  const present = new Set([...collected.rules, ...(collected.inlineState ? [collected.inlineState] : [])].flatMap((r) => r.set));
  return {
    tag: el.tagName.toLowerCase(),
    ...(label ? { label } : {}),
    ...(root ? { docroot: root } : {}),
    sources: sources.slice(0, 50),
    ...(at ? { element: `${at.path}:${at.offset}` } : {}),
    inline: el.hasAttribute("style"),
    ...collected,
    ...values(el, present),
  };
}

/** Linked stylesheets that show the project file `path`. */
function linksTo(path: string): HTMLLinkElement[] {
  const root = docroot();
  return [...document.querySelectorAll<HTMLLinkElement>('link[rel~="stylesheet"]')].filter((link) => {
    const url = new URL(link.href, location.href);
    if (url.origin !== location.origin) return false;
    let file: string;
    try {
      file = decodeURIComponent(url.pathname);
    } catch {
      return false;
    }
    if (root) return (root === "." ? file : `/${root}${file}`) === `/${path}`;
    // The IDE's own web server puts the project name in front.
    return `/${path}`.endsWith(file) || file.slice(file.indexOf("/", 1) + 1) === path;
  });
}

/** Relative addresses inside a stylesheet are relative to the file, not to the page the copy sits in. */
export function rebase(css: string, base: string): string {
  const absolute = (ref: string) => {
    try {
      return new URL(ref, base).href;
    } catch {
      return ref;
    }
  };
  return css
    .replace(/url\(\s*(["']?)(?!data:|#)([^"')]+)\1\s*\)/g, (_m, _q, ref) => `url("${absolute(ref)}")`)
    .replace(/(@import\s+)(["'])([^"']+)\2/g, (_m, at, _q, ref) => `${at}"${absolute(ref)}"`);
}

/** The live copies of `link`, oldest first. */
function liveCopies(link: HTMLLinkElement): Element[] {
  const copies: Element[] = [];
  for (let next = link.nextElementSibling; next?.hasAttribute(LIVE); next = next.nextElementSibling) copies.push(next);
  return copies;
}

/**
 * Shows `text` in place of the linked stylesheet `path`, without touching any file. A `<style>` with `@import`
 * applies only once the import has arrived, so the old styles stay until then; else the page flashes unstyled.
 * `settled` runs once the old styles are gone.
 */
export function applyCss(path: string, text: string, settled?: () => void): void {
  for (const link of linksTo(path)) {
    const url = new URL(link.href, location.href);
    const older = liveCopies(link);
    const style = document.createElement("style");
    style.setAttribute(LIVE, url.pathname);
    if (link.media) style.media = link.media;
    style.onload = style.onerror = () => {
      older.forEach((copy) => copy.remove());
      link.disabled = true;
      settled?.();
    };
    style.textContent = rebase(text, url.href);
    (older.at(-1) ?? link).after(style);
  }
}

/**
 * Loads linked stylesheets from the server again. Returns false when `path` is given and no stylesheet link
 * shows it (an imported file, say), so only reloading the page would show it.
 */
export function reloadStyles(path?: string): boolean {
  const links = path === undefined
    ? [...document.querySelectorAll<HTMLLinkElement>('link[rel~="stylesheet"]')]
    : linksTo(path);
  for (const link of links) {
    const url = new URL(link.href, location.href);
    if (url.origin !== location.origin) continue;
    url.searchParams.set("vi_reload", String(Date.now()));
    const fresh = link.cloneNode() as HTMLLinkElement;
    fresh.href = url.href;
    fresh.disabled = false;
    const copies = liveCopies(link);
    // The old styles stay until the new file has arrived, so the page does not flash.
    fresh.onload = () => {
      link.remove();
      copies.forEach((copy) => copy.remove());
    };
    link.after(fresh);
  }
  return links.length > 0;
}

// The longhands CSS passes on to children. The browser cannot be asked for this, so it is a list.
const INHERITED = new Set((
  "accent-color border-collapse border-spacing caption-side caret-color color color-scheme cursor direction " +
  "empty-cells fill fill-opacity fill-rule font-family font-feature-settings font-kerning font-language-override " +
  "font-optical-sizing font-palette font-size font-size-adjust font-stretch font-style font-synthesis-small-caps " +
  "font-synthesis-style font-synthesis-weight font-variant-alternates font-variant-caps font-variant-east-asian " +
  "font-variant-emoji font-variant-ligatures font-variant-numeric font-variant-position font-variation-settings " +
  "font-weight font-width hyphens image-rendering letter-spacing line-break line-height list-style-image " +
  "list-style-position list-style-type orphans overflow-wrap paint-order pointer-events quotes stroke " +
  "stroke-dasharray stroke-dashoffset stroke-linecap stroke-linejoin stroke-opacity stroke-width tab-size " +
  "text-align text-align-last text-anchor text-indent text-justify text-orientation text-rendering text-shadow " +
  "text-transform text-underline-position text-wrap-mode text-wrap-style visibility white-space-collapse widows " +
  "word-break word-spacing writing-mode"
).split(" "));
const MAX_ANCESTORS = 40;

/** What one ancestor passes on to the element. */
export interface InheritedStyles {
  tag: string;
  label?: string;
  /** "path:offset" of the ancestor, when it has one. */
  element?: string;
  rules: RuleRef[];
  inlineState?: RuleState;
}

/**
 * Where the element's inherited values come from, nearest ancestor first. Only inherited properties are
 * listed; one that the element or a nearer ancestor declares counts as lost, unless that declaration is
 * `inherit`, `unset` or `revert`. Browser default styles are not
 * style rules, so an element they style still shows the ancestor's declaration as in effect.
 */
export function inheritedStyles(el: Element, sheets?: Iterable<CSSStyleSheet>): InheritedStyles[] {
  const taken = new Set<string>();
  const declarations = (node: Element) => {
    const passing = new Set<string>();
    const { rules, inlineState } = collectRules(node, sheets, passing);
    const active = rules.filter((rule) => !rule.inactive);
    const declared = [...active, ...(inlineState ? [inlineState] : [])].flatMap((r) => r.set);
    return { rules: active, inlineState, names: declared.filter((name) => !passing.has(name)) };
  };
  for (const name of declarations(el).names) taken.add(name);

  const found: InheritedStyles[] = [];
  let node = el.parentElement;
  for (let depth = 0; node && depth < MAX_ANCESTORS; node = node.parentElement, depth++) {
    const { rules, inlineState, names } = declarations(node);
    const passed = <S extends RuleState>(state: S): S => {
      const set = state.set.filter((name) => name.startsWith("--") || INHERITED.has(name));
      return { ...state, set, lost: set.filter((name) => taken.has(name) || state.lost.includes(name)) };
    };
    const kept = rules.map(passed).filter((rule) => rule.set.length);
    const inline = inlineState && passed(inlineState);
    if (kept.length || inline?.set.length) {
      const at = locationOf(node);
      const label = labelOf(node);
      found.push({
        tag: node.tagName.toLowerCase(),
        ...(label ? { label } : {}),
        ...(at ? { element: `${at.path}:${at.offset}` } : {}),
        rules: kept,
        ...(inline?.set.length ? { inlineState: inline } : {}),
      });
    }
    for (const name of names) taken.add(name);
  }
  return found;
}
