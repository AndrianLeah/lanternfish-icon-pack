import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import { whole } from "../report/message.js";
import { unpack } from "../report/unpack.js";

// The page's own script on a page that only keeps what it is told, in a browser that lets it copy or doesn't.
const file = (path) => readFileSync(new URL(path, import.meta.url));
const EXAMPLES = JSON.parse(file("./reports.json"));
const WORDS = file("../report/words/words-1.txt");
const REFUSED = "This browser doesn’t let the page copy. The report is selected: copy it by hand.";
const CRASH = EXAMPLES.find((example) => example.report.includes("") && example.report.length > 8);
const OTHER = EXAMPLES.find((example) => example !== CRASH && example.report.includes(""));
const DOING = "I had chosen three apps and pressed Request.";

const hashOf = (example) => example.link.slice(example.link.indexOf("#"));
const sent = async (example, written) => whole(await unpack(hashOf(example), async () => new Uint8Array(WORDS)), written);
const settled = () => new Promise((then) => { setTimeout(then, 20); });

function createElement() {
  const names = new Set();
  const listeners = {};
  return {
    textContent: "", value: "", href: "", hidden: false, dataset: {},
    classList: {
      add: (name) => names.add(name),
      remove: (name) => names.delete(name),
      contains: (name) => names.has(name),
      toggle: (name, is) => (is ? names.add(name) : names.delete(name)),
    },
    append(...texts) { this.textContent += texts.join(""); },
    remove() { if (document.selected === this) document.selected = null; },
    replaceChildren() {},
    setAttribute() {},
    focus() { document.activeElement = this; },
    select() { this.focus(); document.selected = this; },
    addEventListener(type, listener) { listeners[type] = listener; },
    /** What a visitor does to it: whether the page then keeps the browser from its own way. */
    async does(type) {
      let prevented = false;
      await listeners[type]({ preventDefault: () => { prevented = true; } });
      return prevented;
    },
  };
}

const browser = { copies: true, copied: null };
const elements = new Map();
const find = (selector) => elements.get(selector) ?? elements.set(selector, createElement()).get(selector);
const fromWindow = {};

find('link[data-words="1"]').href = "words-1.txt";
find("#issue").href = "https://github.com/AndrianLeah/lanternfish-icon-pack/issues/new";
find("#by-hand").hidden = true;

const globals = {
  document: {
    querySelector: find, getElementById: () => null, addEventListener() {}, createElement, activeElement: null, selected: null,
    title: "", documentElement: { dataset: {} }, body: createElement(),
    execCommand: () => browser.copies,
  },
  navigator: {
    clipboard: { async writeText(text) { if (!browser.copies) throw new Error("NotAllowedError"); browser.copied = text; } },
  },
  location: { hash: hashOf(CRASH), assign() {} },
  addEventListener: (type, listener) => { fromWindow[type] = listener; },
  fetch: async () => new Response(WORDS),
};
for (const [name, value] of Object.entries(globals)) Object.defineProperty(globalThis, name, { value, configurable: true, writable: true });

await import("../report/report.js");
await settled();

const written = find("#written");
const copy = find("#copy");
const issue = find("#issue");
const byHand = find("#by-hand");
const status = find('[role="status"]');
/** What is chosen on the page, to be copied by hand. */
const chosen = () => document.selected?.value;

/** The page as the link of `example` opens it, with `text` written and in a browser that `copies`. */
async function opened({ example = CRASH, text = "", copies = false } = {}) {
  Object.assign(browser, { copies, copied: null });
  document.selected = null;
  written.value = text;
  location.hash = hashOf(example);
  await fromWindow.hashchange();
}

test("the page has the field to copy from by hand, out of sight", () => {
  assert.match(file("../report/index.html").toString(), /<textarea id="by-hand"[^>]* readonly hidden><\/textarea>/);
});

test("where the browser lets it, what is sent is copied and nothing else shows", async () => {
  await opened({ text: DOING, copies: true });
  await copy.does("click");
  assert.equal(browser.copied, await sent(CRASH, DOING));
  assert.equal(status.textContent, "Copied");
  assert.equal(byHand.hidden, true);
});

test("where it doesn't, all that is sent is there and chosen, with what was written", async () => {
  await opened({ text: DOING });
  await copy.does("click");
  assert.equal(chosen(), await sent(CRASH, DOING));
  assert.equal(document.activeElement, byHand);
  assert.equal(byHand.hidden, false);
  assert.equal(status.textContent, REFUSED);
});

test("that goes once it is no longer what is sent, or could be copied after all", async () => {
  const away = () => {
    assert.equal(byHand.hidden, true);
    assert.notEqual(status.textContent, REFUSED);
  };
  await opened();
  await copy.does("click");
  written.value = DOING;
  await written.does("input");
  away();

  await copy.does("click");
  assert.equal(chosen(), await sent(CRASH, DOING));
  browser.copies = true;
  await copy.does("click");
  away();

  await opened();
  await copy.does("click");
  await opened({ example: OTHER });
  away();
});

test("a report too long for GitHub's form is copied by hand first, and then the form opens", async () => {
  await opened({ text: DOING.repeat(300) });
  assert.equal(await issue.does("click"), true);
  assert.equal(chosen(), await sent(CRASH, DOING.repeat(300)));
  assert.equal(await issue.does("click"), false);

  written.value = DOING.repeat(301);
  await written.does("input");
  assert.equal(await issue.does("click"), true, "what is written since then has not been copied");
  assert.equal(chosen(), await sent(CRASH, DOING.repeat(301)));
});

test("a report without a crash asks what is wrong, and isn't sent before something is written", async () => {
  await opened({ example: EXAMPLES.find((example) => !example.report.includes("")), copies: true });
  assert.equal(document.title, "Report a problem - Lanternfish Icon Pack");
  assert.equal(find(".card hr").hidden && find("#lines").hidden, true);
  assert.equal(await issue.does("click"), true);
  await copy.does("click");
  assert.equal(document.activeElement, written);
  assert.equal(browser.copied, null);
});

test("a link without its report says so, and offers nothing to send", async () => {
  location.hash = "#12345";
  await fromWindow.hashchange();
  assert.equal(document.documentElement.dataset.shows, "nothing");
  assert.equal(document.title, "No report here - Lanternfish Icon Pack");
});

test("words that don't come, and a browser too old for them, each have a reason of their own", async () => {
  const { fetch, DecompressionStream } = globalThis;
  location.hash = hashOf(CRASH);
  globalThis.fetch = async () => { throw new TypeError("offline"); };
  await fromWindow.hashchange();
  assert.equal(document.documentElement.dataset.shows, "unloaded");
  globalThis.fetch = fetch;
  delete globalThis.DecompressionStream;
  await fromWindow.hashchange();
  assert.equal(document.documentElement.dataset.shows, "old");
  globalThis.DecompressionStream = DecompressionStream;
  await fromWindow.hashchange();
  assert.equal(document.documentElement.dataset.shows, "report");
});
