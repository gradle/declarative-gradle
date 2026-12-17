// "Data in build files. Logic in plugins." on the home page: when the row scrolls into view, the code of
// its boxes is written in order, from the schema to the output of the run. The project file and the
// command are typed character by character, with a caret; the other lines appear one by one.
// In the effective definition, each value hovers over from where it comes from: "world" from the
// project file, "Hello" from the default in the schema.
// Each line gets its start time as --delay, and a typed line its length as --chars. The CSS in xdl.css
// hides the lines only once this script has run.
const TYPE = 0.07;  // seconds per typed character
const LINE = 0.3;   // seconds between lines that appear whole
const BOX = 0.4;    // pause between boxes
const FLY = 1.3;    // seconds a value takes to hover over into the effective definition

// The token of the value in its source box, found by its text.
function sourceToken(trio, text) {
  for (const code of trio.querySelectorAll("pre > code")) {
    if (code.closest(".xdl-effective")) continue;
    for (const span of code.querySelectorAll("span")) {
      if (span.children.length === 0 && span.textContent === text) return span;
    }
  }
  return null;
}

// Wraps the quoted value of an effective line in a span, where a flight lands.
function targetToken(line) {
  const node = line.lastChild;
  const match = node && node.nodeType === Node.TEXT_NODE && node.data.match(/^(.*?)("[^"]*")(.*)$/s);
  if (!match) return null;
  const target = document.createElement("span");
  target.className = "xdl-landing";
  target.textContent = match[2];
  node.replaceWith(match[1], target, match[3]);
  return target;
}

function fly(trio, source, target) {
  const box = trio.getBoundingClientRect();
  const from = source.getBoundingClientRect();
  const to = target.getBoundingClientRect();
  const ghost = document.createElement("span");
  ghost.className = "xdl-ghost";
  ghost.textContent = target.textContent;
  ghost.style.left = `${from.left - box.left}px`;
  ghost.style.top = `${from.top - box.top}px`;
  ghost.style.font = getComputedStyle(source).font;
  trio.append(ghost);
  source.classList.add("xdl-source-pulse");
  const dx = to.left - from.left;
  const dy = to.top - from.top;
  // The value lifts, hovers across to its line, and settles.
  ghost.animate([
    { transform: "translate(0, 0)" },
    { transform: "translate(0, -18px)", offset: 0.2 },
    { transform: `translate(${dx}px, ${dy - 18}px)`, offset: 0.8 },
    { transform: `translate(${dx}px, ${dy}px)` },
  ], { duration: FLY * 1000, easing: "ease-in-out" }).finished.then(() => {
    ghost.remove();
    target.classList.add("xdl-landed");
    source.classList.remove("xdl-source-pulse");
  });
}

document$.subscribe(() => {
  const trio = document.querySelector(".xdl-trio");
  if (!trio || !("IntersectionObserver" in window)) return;
  const motion = !matchMedia("(prefers-reduced-motion: reduce)").matches;
  const flights = [];
  let time = 0;
  for (const code of trio.querySelectorAll("pre > code")) {
    const typed = code.closest(".language-xdl, .xdl-step--run") !== null;
    const effective = code.closest(".xdl-effective") !== null;
    for (const span of code.children) {
      if (span.tagName !== "SPAN") continue;
      const text = span.textContent.replace(/\n$/, "");
      span.classList.add("xdl-line");
      span.style.setProperty("--delay", `${time.toFixed(2)}s`);
      // Type the project file, and the command of the run, not what the command prints.
      if (typed && text.trim() && !(code.closest(".xdl-step--run") && !text.startsWith("$ "))) {
        const from = text.startsWith("$ ") ? 2 : text.length - text.trimStart().length;
        span.classList.add("xdl-type");
        span.style.setProperty("--from", from);
        span.style.setProperty("--chars", text.length);
        span.style.setProperty("--duration", `${((text.length - from) * TYPE).toFixed(2)}s`);
        time += (text.length - from) * TYPE + 0.15;
        continue;
      }
      time += LINE;
      const target = effective && motion ? targetToken(span) : null;
      const source = target && sourceToken(trio, target.textContent);
      if (source) {
        flights.push({ source, target, at: time });
        time += FLY + 0.2;
      } else if (target) {
        target.classList.add("xdl-landed");
      }
    }
    time += BOX;
  }
  trio.classList.add("xdl-story-ready");
  const observer = new IntersectionObserver((entries) => {
    if (!entries.some((entry) => entry.isIntersecting)) return;
    trio.classList.add("xdl-story-in");
    for (const { source, target, at } of flights) setTimeout(() => fly(trio, source, target), at * 1000);
    observer.disconnect();
  }, { threshold: 0.8 });
  // Start when the first box, the schema, is in view, so that its lines are seen appearing.
  observer.observe(trio.querySelector(".xdl-step") || trio);
});
