import type { NextConfig } from "next";
import { withSentryConfig } from "@sentry/nextjs/config";
import path from "node:path";

const config: NextConfig = {
  serverExternalPackages: ["@mastra/core"],
  turbopack: { root: path.resolve(__dirname) },
  headers: async () => [{
    // One day, not longer: this rule also covers a missing file, and that shouldn't be remembered for long.
    source: "/voice/:file*",
    headers: [{ key: "Cache-Control", value: "public, max-age=86400" }],
  }, {
    source: "/:path*",
    headers: [
      { key: "X-Content-Type-Options", value: "nosniff" },
      { key: "X-Frame-Options", value: "DENY" },
      { key: "Referrer-Policy", value: "no-referrer" },
      { key: "Permissions-Policy", value: "microphone=(), camera=(), geolocation=()" },
    ],
  }],
};
export default withSentryConfig(config, { silent: true, telemetry: false, sourcemaps: { disable: true } });
