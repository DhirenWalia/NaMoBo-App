/* eslint-disable */
/**
 * Generated `api` utility.
 *
 * THIS CODE IS AUTOMATICALLY GENERATED.
 *
 * To regenerate, run `npx convex dev`.
 * @module
 */

import type * as coach from "../coach.js";
import type * as crons from "../crons.js";
import type * as devices from "../devices.js";
import type * as families from "../families.js";
import type * as http from "../http.js";
import type * as lib from "../lib.js";
import type * as parent from "../parent.js";
import type * as plan from "../plan.js";
import type * as plans from "../plans.js";
import type * as play from "../play.js";
import type * as questions from "../questions.js";
import type * as say from "../say.js";
import type * as stats from "../stats.js";

import type {
  ApiFromModules,
  FilterApi,
  FunctionReference,
} from "convex/server";

declare const fullApi: ApiFromModules<{
  coach: typeof coach;
  crons: typeof crons;
  devices: typeof devices;
  families: typeof families;
  http: typeof http;
  lib: typeof lib;
  parent: typeof parent;
  plan: typeof plan;
  plans: typeof plans;
  play: typeof play;
  questions: typeof questions;
  say: typeof say;
  stats: typeof stats;
}>;

/**
 * A utility for referencing Convex functions in your app's public API.
 *
 * Usage:
 * ```js
 * const myFunctionReference = api.myModule.myFunction;
 * ```
 */
export declare const api: FilterApi<
  typeof fullApi,
  FunctionReference<any, "public">
>;

/**
 * A utility for referencing Convex functions in your app's internal API.
 *
 * Usage:
 * ```js
 * const myFunctionReference = internal.myModule.myFunction;
 * ```
 */
export declare const internal: FilterApi<
  typeof fullApi,
  FunctionReference<any, "internal">
>;

export declare const components: {};
