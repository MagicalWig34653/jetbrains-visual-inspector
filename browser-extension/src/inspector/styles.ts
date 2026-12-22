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
}

const MAX_RULES = 40;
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

interface Found extends RuleRef {
  weight: number;
  order: number;
}

export function collectRules(el: Element, sheets: Iterable<CSSStyleSheet> = document.styleSheets): RuleRef[] {
  const found: Found[] = [];
  let walked = 0;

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

  function walkSheet(sheet: CSSStyleSheet, active: boolean, media?: string): void {
    const ref = sheetRef(sheet);
    let rules: CSSRuleList;
    try {
      rules = sheet.cssRules; // throws for stylesheets of other origins
    } catch {
      return;
    }
    const seen = new Map<string, number>();

    function walk(list: CSSRuleList, chain: string[], parent: string, on: boolean, query?: string): void {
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
                weight: Math.max(...hit.map(specificity)), order: found.length,
              });
            }
          }
          if (rule.cssRules?.length) walk(rule.cssRules, next, full, on, query);
        } else if (rule.styleSheet) {
          walkSheet(rule.styleSheet, on && applies(rule.media?.mediaText), query);
        } else if (rule.cssRules) {
          const mediaText: string | undefined = rule.media?.mediaText;
          const supported = mediaText !== undefined || rule.containerName !== undefined || supports(rule.conditionText);
          walk(rule.cssRules, chain, parent, on && applies(mediaText) && supported, mediaText || query);
        }
      }
    }

    walk(rules, [], "", active, media);
  }

  for (const sheet of sheets) {
    if (!sheet.disabled) walkSheet(sheet, applies(sheet.media?.mediaText), sheet.media?.mediaText || undefined);
  }
  found.sort((a, b) => b.weight - a.weight || b.order - a.order);
  return found.slice(0, MAX_RULES).map(({ weight: _weight, order: _order, ...rule }) => rule);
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
  return {
    tag: el.tagName.toLowerCase(),
    ...(label ? { label } : {}),
    ...(root ? { docroot: root } : {}),
    sources: sources.slice(0, 50),
    ...(at ? { element: `${at.path}:${at.offset}` } : {}),
    inline: el.hasAttribute("style"),
    rules: collectRules(el),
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
