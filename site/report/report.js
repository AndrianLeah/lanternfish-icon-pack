// The page of a report: shows what the link has, and helps to send it. Nothing goes anywhere but by the visitor's hand.
import { isCrash, issueAddress, whole } from "./message.js";
import { canUnpack, unpack } from "./unpack.js";

const find = (selector) => document.querySelector(selector);

const page = document.documentElement;
const title = find("h1");
const lead = find(".of-report");
const field = find("#written");
const issue = find("#issue");
const share = find("#share");
const copy = find("#copy");
const lines = find("#lines");
const more = find(".more");
const status = find('[role="status"]');
const byHand = find("#by-hand"); // Shows only where this browser keeps the clipboard from the page.

const FORM = issue.href;
const FIRST_LINES = 3;
const SAYS_COPIED = 3000; // milliseconds

const CRASH = {
  title: "Crash report",
  lead: "Made by Lanternfish Icon Pack on a TV. It goes nowhere until you send it.",
  ask: "What were you doing?",
  hint: "You can leave this empty",
};
const PROBLEM = {
  title: "Report a problem",
  lead: "Write it down, then send it with a few facts from the TV.",
  ask: "What is wrong?",
  hint: "Write it here",
};
const REFUSED = "This browser doesn’t let the page copy. The report is selected: copy it by hand.";

let report = null;
let copied = 0; // The timer that takes "Copied" back.

const written = () => field.value.trim();

/** Gives the link to GitHub its address, and says whether all of the report is in it. */
function addressIssue() {
  const { address, fits } = issueAddress(FORM, report, written());
  issue.href = address;
  return fits;
}

// ---- the ways to send it

/** Without a crash there is nothing to send until something is written. */
function asksFirst() {
  if (isCrash(report) || written()) return false;
  field.focus();
  return true;
}

async function toClipboard(text) {
  try {
    await navigator.clipboard.writeText(text);
    return true;
  } catch {
    return asChosen(text);
  }
}

/** The browser inside another app often keeps the clipboard from a page, but not from who copies what is chosen. */
function asChosen(text) {
  const { activeElement } = document;
  const holder = document.createElement("textarea");
  holder.className = "sr-only";
  holder.readOnly = true; // Or a phone would bring up its keyboard.
  holder.value = text;
  document.body.append(holder);
  holder.select();
  const done = document.execCommand("copy");
  holder.remove();
  activeElement?.focus();
  return done;
}

function sayCopied(is) {
  clearTimeout(copied);
  copy.classList.toggle("done", is);
  status.classList.add("sr-only");
  status.textContent = is ? "Copied" : "";
  if (is) copied = setTimeout(sayCopied, SAYS_COPIED, false);
}

/** Copies what is sent; where the browser doesn't let it, all of it is there and chosen, to be copied by hand. */
async function copyAll() {
  const text = whole(report, written());
  putAway();
  if (await toClipboard(text)) return true;
  status.classList.remove("sr-only");
  status.textContent = REFUSED;
  byHand.value = text;
  byHand.hidden = false;
  byHand.select();
  return false;
}

/** What was to be copied by hand is no longer what is sent, or needn't be. */
function putAway() {
  byHand.hidden = true;
  sayCopied(false);
}

issue.addEventListener("click", async (event) => {
  if (asksFirst()) {
    event.preventDefault();
  } else if (!addressIssue() && byHand.hidden) { // Once it shows, it has been copied by hand, and the form opens.
    event.preventDefault();
    if (await copyAll()) location.assign(issue.href);
  }
});

copy.addEventListener("click", async () => {
  if (!asksFirst() && await copyAll()) sayCopied(true);
});

share.hidden = !navigator.share;
share.addEventListener("click", () => {
  if (!asksFirst()) navigator.share({ text: whole(report, written()) }).catch(() => {}); // It can be left without choosing an app.
});

field.addEventListener("input", () => {
  putAway();
  addressIssue();
});

more.addEventListener("click", () => showLines(!lines.classList.contains("all")));

// ---- what shows

function showLines(all) {
  lines.classList.toggle("all", all);
  more.setAttribute("aria-expanded", all);
  more.textContent = all ? "Show less" : `Show all ${report.lines.length} lines`;
}

/** "32-bit" stays on one line: a mark that doesn't show keeps what is around it together. */
const kept = (text) => text.replaceAll("-", "-\u2060");

const element = (tag, text) => Object.assign(document.createElement(tag), { textContent: text });

function showReport() {
  const words = isCrash(report) ? CRASH : PROBLEM;
  title.textContent = words.title;
  lead.textContent = words.lead;
  find("label").textContent = words.ask;
  field.placeholder = words.hint;
  find(".card dl").replaceChildren(...report.facts.flatMap(([name, said], i) => [element("dt", i ? name : "Icon pack"), element("dd", kept(said))]));
  find(".card hr").hidden = lines.hidden = !isCrash(report);
  more.hidden = report.lines.length <= FIRST_LINES;
  find(".first").textContent = report.lines.slice(0, FIRST_LINES).join("\n");
  find(".rest").textContent = report.lines.slice(FIRST_LINES).map((line) => `\n${line}`).join("");
  showLines(false);
  putAway();
  addressIssue();
}

/** The words of a version, which the page already asks for as it loads. */
async function wordsOf(version) {
  const link = find(`link[data-words="${version}"]`);
  if (!link) return null;
  const answer = await fetch(link.href);
  if (!answer.ok) throw new Error(`${link.href}: ${answer.status}`);
  return new Uint8Array(await answer.arrayBuffer());
}

async function show() {
  const { hash } = location;
  let found = null;
  let why = "old";
  if (canUnpack()) {
    try {
      found = await unpack(hash, wordsOf);
      why = "nothing";
    } catch {
      why = "unloaded";
    }
  }
  if (hash !== location.hash) return; // Another link came meanwhile.
  report = found;
  if (report) showReport();
  else title.textContent = "No report here"; // The page has the words for each reason.
  page.dataset.shows = report ? "report" : why;
  document.title = `${title.textContent} - Lanternfish Icon Pack`;
}

addEventListener("hashchange", show);
show();
