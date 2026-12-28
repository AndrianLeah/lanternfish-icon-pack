// What is sent of a report.
import { filledIn } from "../issue.js";

// GitHub writes the address of its form once more into that of its sign-in page. Tried in a browser on 2026-12-27, 5,800
// characters came through and 6,000 gave only an error: they count together with what else a browser sends, such as cookies.
const LONGEST_ADDRESS = 5000;
const LONGEST_TITLE = 80;
const PASTE = "Paste the report here. If nothing was copied, copy it from its page first.";

export const isCrash = (report) => report.lines.length > 0;

/** What was `written`, then the report, between marks that keep its lines apart on GitHub and in many chats. */
export function whole(report, written) {
  const facts = report.facts.map(([name, said], i) => (i === 0 ? `${name} ${said}` : `${name}: ${said}`));
  return [...(written ? [written, ""] : []), "```", ...facts, ...(isCrash(report) ? ["", ...report.lines] : []), "```"].join("\n");
}

/** A crash is named by its error and the version, a problem by the first line of what was written. */
export function titleOf(report, written) {
  if (isCrash(report)) return `Crash: ${report.lines[0].split(":")[0]} in Lanternfish Icon Pack ${report.facts[0][1]}`;
  const letters = [...written.split("\n")[0]];
  if (letters.length <= LONGEST_TITLE) return letters.join("");
  return `${letters.slice(0, LONGEST_TITLE - 1).join("").replace(/\s+\S*$/, "")}…`;
}

/** The address of GitHub's `form` with all of it filled in; where that is too long, `fits` is false and the form only asks to paste it. */
export function issueAddress(form, report, written) {
  const addressOf = (body) => filledIn(form, { title: titleOf(report, written), body });
  const address = addressOf(whole(report, written));
  const fits = encodeURIComponent(address).length <= LONGEST_ADDRESS;
  return { address: fits ? address : addressOf(PASTE), fits };
}
