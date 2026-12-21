/**
 * Framework adapters answer one question: which source location produced this element? They live in
 * `framework-adapters/<name>/` and are only asked for elements without a `data-vi-src` attribute.
 * Bridge, overlay, highlighting and editor navigation stay shared.
 */
import type { ElementLike, Location } from "./core.ts";

export interface SourceMatch {
  /** Project-relative. Untrusted like everything from the page: the core validates it again. */
  location: Location;
  /** Component name for tooltip and label. */
  component?: string;
  /** Identity of the rendered instance; elements sharing it count as one instance. */
  instance?: object;
}

export interface FrameworkAdapter {
  locate(element: ElementLike): SourceMatch | null;
}
