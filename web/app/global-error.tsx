"use client";
import * as Sentry from "@sentry/nextjs";
import { useEffect } from "react";

export default function GlobalError({ error }: { error: Error }) {
  useEffect(() => { Sentry.captureException(error); }, [error]);
  return <html lang="en"><body style={{ fontFamily: "sans-serif", padding: 32 }}><h1>Something went wrong</h1><p>Reload the page to carry on. Your stars are saved.</p><a href="/">Go to the start page</a></body></html>;
}
