// Lanternfish Icon Pack landing: search by app or package, filter by category, keep both in the address.
(() => {
  const input = document.getElementById("q");
  const clear = document.querySelector(".clear");
  const chips = [...document.querySelectorAll(".chip")];
  const sections = [...document.querySelectorAll(".category")];
  const results = document.querySelector(".results");
  const empty = document.querySelector(".empty");
  const request = empty.querySelector(".request");
  const showAll = empty.querySelector(".show-all");
  const status = document.getElementById("status");
  const tiles = sections.flatMap((s) => [...s.querySelectorAll(".tile")]);
  const byName = (a, b) => a.querySelector(".name").textContent.localeCompare(b.querySelector(".name").textContent, "en", { sensitivity: "base" });
  const fold = (s) => s.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase().trim();
  const label = (c) => chips.find((chip) => chip.dataset.category === c).querySelector(".label").textContent;
  let category = "all";

  function update() {
    const raw = input.value.trim();
    const query = fold(raw);
    clear.hidden = !input.value;
    chips.forEach((chip) => chip.setAttribute("aria-pressed", String(chip.dataset.category === category)));
    const shown = (c) => category === "all" || c === category;

    if (!query) {
      sections.forEach((s) => { s.hidden = !shown(s.dataset.category); });
      results.hidden = empty.hidden = true;
      status.textContent = "";
    } else {
      sections.forEach((s) => { s.hidden = true; });
      const matches = tiles.filter((t) => t.dataset.search.includes(query));
      const hits = matches.filter((t) => shown(t.dataset.category)).sort(byName);
      results.querySelector(".grid").replaceChildren(...hits.map((t) => t.cloneNode(true)));
      results.querySelector(".count").textContent = hits.length;
      results.hidden = hits.length === 0;
      empty.hidden = hits.length > 0;
      if (!hits.length) {
        const elsewhere = matches.length > 0;
        empty.querySelector(".empty-title").textContent = elsewhere ? `“${raw}” isn’t in ${label(category)}` : `No icon for “${raw}” yet`;
        empty.querySelector(".empty-hint").textContent = elsewhere
          ? "The pack has it in another category."
          : "Ask for it: the request opens on GitHub with the app’s name already filled in.";
        request.hidden = elsewhere;
        showAll.hidden = !elsewhere;
        request.textContent = `Request “${raw}”`;
        request.href = `${request.dataset.base}&title=${encodeURIComponent(`Icon: ${raw}`)}&apps=${encodeURIComponent(raw)}`;
      }
      status.textContent = hits.length === 1 ? "1 icon" : hits.length ? `${hits.length} icons` : "No icons";
    }

    const url = new URL(location.href);
    raw ? url.searchParams.set("q", raw) : url.searchParams.delete("q");
    category !== "all" ? url.searchParams.set("category", category) : url.searchParams.delete("category");
    history.replaceState(null, "", url);
  }

  const params = new URLSearchParams(location.search);
  if (chips.some((chip) => chip.dataset.category === params.get("category"))) category = params.get("category");
  input.value = params.get("q") || "";

  input.addEventListener("input", update);
  input.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && input.value) { input.value = ""; update(); }
  });
  clear.addEventListener("click", () => { input.value = ""; update(); input.focus(); });
  chips.forEach((chip) => chip.addEventListener("click", () => { category = chip.dataset.category; update(); }));
  showAll.addEventListener("click", () => { category = "all"; update(); });
  document.addEventListener("keydown", (e) => {
    if (e.key === "/" && document.activeElement !== input && !e.ctrlKey && !e.metaKey && !e.altKey) { e.preventDefault(); input.focus(); }
  });
  update();
})();
