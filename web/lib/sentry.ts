import type { ErrorEvent } from "@sentry/nextjs";

/** Error reports may come from a child's screen, so everything except the error itself is removed. */
export function scrub(event: ErrorEvent): ErrorEvent {
  delete event.user;
  delete event.request;
  delete event.extra;
  delete event.breadcrumbs;
  delete event.server_name;
  return event;
}
export const sentryOptions = {
  dsn: process.env.NEXT_PUBLIC_SENTRY_DSN,
  enabled: Boolean(process.env.NEXT_PUBLIC_SENTRY_DSN),
  beforeSend: scrub,
  tracesSampleRate: 0,
};
