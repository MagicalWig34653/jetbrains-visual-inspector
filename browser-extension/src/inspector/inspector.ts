/**
 * Inspector overlay (DOM layer). Read-only toward the page apart from its own overlay, which lives
 * in a closed shadow root. The only entry point is `startInspector(transport)`.
 */
import { buildHello } from "../protocol.ts";
import { buildSelection, findMapped, groupInstances, instancesOf, interpretIdeMessage, labelOf, resolve, SRC_ATTRIBUTE } from "./core.ts";
import { applyCss, matchable, reloadStyles, stylesReport } from "./styles.ts";
import type { Location } from "./core.ts";
import type { FrameworkAdapter } from "./adapter.ts";

/** Supplied by the host (for example a function wrapping JCEF's query object). Never taken from the page. */
export interface Transport {
  /** Sends one serialized protocol message to the IDE. Must not throw. */
  send(message: string): void;
  /** Optional: register a receiver for serialized IDE messages. Returns an unsubscribe function. */
  subscribe?(receive: (message: string) => void): () => void;
  /** Optional: told whenever inspect mode changes (Alt+click or setInspectMode), so a host toolbar can follow. */
  modeChanged?(on: boolean): void;
  /** Optional: told which CSS rules apply to a clicked element (JSON of `StylesReport`). */
  styles?(report: string): void;
  /** Optional: told after every highlight how many visible places were framed (0: nothing to see). */
  highlighted?(count: number): void;
}

export interface InspectorHandle {
  setInspectMode(on: boolean): void;
  isInspectMode(): boolean;
  /** Project-relative files that own elements on the page, so the host can match editor files. */
  paths(): string[];
  /** Feeds a raw IDE message (validated here). */
  receive(raw: string): void;
  /** Frames every element the CSS selector applies to. */
  highlightSelector(selector: string): void;
  /** Shows unsaved stylesheet text for the project file `path`. */
  applyCss(path: string, text: string): void;
  /** Reads stylesheets from the server again; false when `path` is not a linked stylesheet of this page. */
  reloadStyles(path?: string): boolean;
  dispose(): void;
}

const MAX_BOXES = 200;
const MAX_SCANNED = 20000;
const STYLE = `
:host { all: initial; }
.root { position: absolute; top: 0; left: 0; width: 0; height: 0; pointer-events: none; z-index: 2147483647; }
.box { position: absolute; box-sizing: border-box; pointer-events: none; border: 2px solid #3d7eff; background: rgba(61,126,255,.18); }
.box.hl { border-color: #ff8a1f; background: rgba(255,138,31,.2); }
.box.em { border-width: 3px; background: rgba(255,138,31,.35); }
.tip { position: absolute; z-index: 1; pointer-events: none; font: 12px/1.3 ui-monospace, monospace; color: #fff; background: #1e1f22; padding: 3px 6px; border-radius: 3px; white-space: nowrap; max-width: 80vw; overflow: hidden; text-overflow: ellipsis; }
`;

export function startInspector(transport: Transport, adapters: readonly FrameworkAdapter[] = []): InspectorHandle {
  const doc = document;
  const win = window;
  let inspect = false;
  let disposed = false;
  let pending: Element | null = null;
  let frame = 0;
  let unsubscribe: (() => void) | undefined;

  const host = doc.createElement("div");
  const shadow = host.attachShadow({ mode: "closed" });
  const style = doc.createElement("style");
  style.textContent = STYLE;
  const root = doc.createElement("div");
  root.className = "root";
  const hoverBox = doc.createElement("div");
  hoverBox.className = "box";
  hoverBox.style.display = "none";
  const tip = doc.createElement("div");
  tip.className = "tip";
  tip.style.display = "none";
  root.append(hoverBox, tip);
  shadow.append(style, root);
  const hlBoxes: { box: HTMLElement; el: Element }[] = [];

  const mapped = (el: Element) => findMapped(el, adapters);
  // Adapters read element state no selector can express, so with them every element is a candidate.
  const allMapped = () => doc.querySelectorAll(adapters.length ? "*" : `[${SRC_ATTRIBUTE}]`);

  function place(box: HTMLElement, el: Element): void {
    const r = el.getBoundingClientRect();
    box.style.left = `${r.left + win.scrollX}px`;
    box.style.top = `${r.top + win.scrollY}px`;
    box.style.width = `${r.width}px`;
    box.style.height = `${r.height}px`;
    box.style.display = "block";
  }

  function hideHover(): void {
    hoverBox.style.display = "none";
    tip.style.display = "none";
  }

  function paintHover(): void {
    frame = 0;
    const el = pending;
    pending = null;
    if (disposed || !inspect || !el || !el.isConnected) return hideHover();
    const m = mapped(el);
    place(hoverBox, el);
    const where = m?.component ? `<${m.component}>  ${m.location.path}` : m?.location.path;
    const name = labelOf(el) ?? el.tagName.toLowerCase();
    tip.textContent = m
      ? `${name}  ${where}${m.element === el ? "" : "  (parent element)"}`
      : `${name}  (no source location)`;
    tip.style.display = "block";
    const r = el.getBoundingClientRect();
    tip.style.left = `${Math.max(0, r.left + win.scrollX)}px`;
    tip.style.top = `${Math.max(0, r.top + win.scrollY - 24)}px`;
  }

  function targetOf(event: Event): Element | null {
    const t = event.target;
    return t instanceof Element && t !== host ? t : null;
  }

  function onMove(event: Event): void {
    if (!event.isTrusted) return;
    pending = targetOf(event);
    if (!frame) frame = win.requestAnimationFrame(paintHover);
  }

  function onClick(event: MouseEvent): void {
    if (!event.isTrusted) return; // page scripts cannot synthesize selections
    if (event.altKey) {
      event.preventDefault();
      event.stopPropagation();
      setInspectMode(!inspect);
      return;
    }
    if (!inspect) return;
    event.preventDefault();
    event.stopPropagation();
    const el = targetOf(event);
    if (!el) return;
    const message = buildSelection(el, () => allMapped() as Iterable<Element>, adapters);
    if (message) safeSend(message);
    try {
      transport.styles?.(JSON.stringify(stylesReport(el, paths())));
    } catch {
      // neither the page nor a host failure may break the click
    }
  }

  function safeSend(message: string): void {
    try {
      transport.send(message);
    } catch {
      // host transport failure must not break the page
    }
  }

  function clearHighlights(): void {
    for (const { box } of hlBoxes) box.remove();
    hlBoxes.length = 0;
  }

  function highlight(location: Location, index?: number): void {
    clearHighlights();
    const found = groupInstances(instancesOf(allMapped() as Iterable<Element>, location, adapters), adapters);
    const emphasized = index !== undefined && index < found.length ? index : -1;
    frameElements(found.flatMap((roots, i) => roots.map((el) => ({ el, emphasized: i === emphasized }))));
    report(found.filter((roots) => roots.some(visible)).length);
    if (emphasized >= 0) found[emphasized]?.[0]?.scrollIntoView({ block: "center", inline: "nearest" });
  }

  function highlightSelector(selector: string): void {
    if (disposed) return;
    clearHighlights();
    let found: Element[];
    try {
      found = [...doc.querySelectorAll(matchable(selector))];
    } catch {
      return report(0);
    }
    frameElements(found.map((el) => ({ el, emphasized: false })));
    report(found.filter(visible).length);
  }

  function visible(el: Element): boolean {
    const r = el.getBoundingClientRect();
    return r.width > 0 || r.height > 0;
  }

  function report(count: number): void {
    try {
      transport.highlighted?.(count);
    } catch {
      // host failure must not break the page
    }
  }

  function frameElements(boxes: { el: Element; emphasized: boolean }[]): void {
    for (const entry of boxes.slice(0, MAX_BOXES)) {
      const box = doc.createElement("div");
      box.className = entry.emphasized ? "box hl em" : "box hl";
      place(box, entry.el);
      root.append(box);
      hlBoxes.push({ box, el: entry.el });
    }
  }

  /** Changed styles move elements: frames follow, and the hover frame waits for the next pointer move. */
  function applyLive(path: string, text: string): void {
    applyCss(path, text, replaceFrames);
    hideHover();
    replaceFrames();
  }

  /** Also runs when a resource arrives (an @import of the live copy, an image), which moves elements too. */
  function replaceFrames(): void {
    for (const { box, el } of hlBoxes) place(box, el);
  }

  function receive(raw: string): void {
    if (disposed) return;
    const action = interpretIdeMessage(raw);
    if (action.kind === "clear") clearHighlights();
    else if (action.kind === "highlight") highlight(action.location, action.index);
  }

  function paths(): string[] {
    const found = new Set<string>();
    let scanned = 0;
    for (const el of allMapped() as Iterable<Element>) {
      if (++scanned > MAX_SCANNED) break;
      const match = resolve(el, adapters);
      if (match) found.add(match.location.path);
    }
    return [...found];
  }

  function setInspectMode(on: boolean): void {
    if (disposed || on === inspect) return;
    inspect = on;
    try {
      transport.modeChanged?.(on);
    } catch {
      // host failure must not break the page
    }
    if (on) {
      win.addEventListener("pointermove", onMove, true);
    } else {
      win.removeEventListener("pointermove", onMove, true);
      if (frame) win.cancelAnimationFrame(frame);
      frame = 0;
      pending = null;
      hideHover();
    }
  }

  function dispose(): void {
    if (disposed) return;
    setInspectMode(false);
    disposed = true;
    win.removeEventListener("click", onClick, true);
    doc.removeEventListener?.("load", replaceFrames, true);
    unsubscribe?.();
    clearHighlights();
    host.remove();
  }

  win.addEventListener("click", onClick, true);
  doc.addEventListener?.("load", replaceFrames, true); // element loads never reach the window
  (doc.documentElement ?? doc.body).append(host);
  try {
    unsubscribe = transport.subscribe?.(receive);
  } catch {
    // no receiver: page-to-IDE still works
  }
  const hello = buildHello();
  if (hello) safeSend(hello);

  return { setInspectMode, isInspectMode: () => inspect, paths, receive, highlightSelector, applyCss: applyLive, reloadStyles, dispose };
}
