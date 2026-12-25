import { cronJobs } from "convex/server";
import { internal } from "./_generated/api";

const crons = cronJobs();
crons.interval("remove expired sessions and old demo families", { hours: 6 }, internal.families.cleanup, {});
export default crons;
