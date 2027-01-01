"use strict";
const components = window.galleryComponents;
const byId = id => document.getElementById(id);
const frame = byId("playground");
const dialog = byId("component-dialog");
const prefersReduced = window.matchMedia("(prefers-reduced-motion: reduce)");
const prefersDark = window.matchMedia("(prefers-color-scheme: dark)");
let selected = components[0];
let browsing = components;
const savedSteps = new Map();
const actionLabel = (item, step = savedSteps.get(item.id) ?? 0) =>
  item.steps ? item.steps[step % item.steps.length] : item.action;
function updateDemoActions(item, step = savedSteps.get(item.id) ?? 0) {
  byId("advance").textContent = actionLabel(item, step);
  const pending = item.id === "StatusCheck" && step % item.steps.length === 0;
  byId("replay").hidden = !item.replay || pending;
}
const stepCallbacks = {
  restore: id => savedSteps.get(id),
  changed(id, step) {
    const item = components.find(c => c.id === id);
    if (!item.steps) return;
    savedSteps.set(id, step);
    if (dialog.open && selected.id === id) updateDemoActions(item, step);
    if (inlineCard?.dataset.component === id) {
      updateCardLabel(item);
      positionInline();
    }
  }
};
let filter = "All";
let copyTimeout;
let userReduceMotion = false;
let dark = prefersDark.matches;
let explicitTheme = false;
let opener;
let inlineCard;
let positionFrame;
let revealFrame;
let preparingTimeout;
let lastInlineSize = "";
let stageMinHeight = 0;
const inlineHost = byId("inline-preview");
const inlineFrame = byId("inline-renderer");
const cardContext = item => ({component:item.id, dark, card:true,
  initialStep:0,
  spinnerWavy:false, spinnerDeterminate:true, customSuccessIcon:false,
  motion:!byId("motion").checked});
const supportsSuccessIcon = id => ["SuccessCheck", "CompletionSpinner"].includes(id);
const hasCount = id => ["AnimatedPageIndicator", "AnimatedStepIndicator"].includes(id);
const modalContext = () => ({component:selected.id, dark, card:false, initialStep:0,
  trendMotion:selected.id === "AnimatedSparkline" ? byId("trend-motion").value : "spring",
  numberAnchor:selected.id === "NumberPopIn" ? byId("number-anchor").value : "Center",
  decimalComma:selected.id === "NumberPopIn" && byId("number-format").value === "comma",
  rtl:byId("rtl").checked, largeText:byId("largeText").checked,
  count:hasCount(selected.id) ? Number(byId("position-count").value) : 5,
  spinnerWavy:selected.id === "CompletionSpinner" && byId("spinner-style").value === "wavy",
  spinnerDeterminate:selected.id !== "CompletionSpinner" || byId("spinner-mode").value === "determinate",
  customSuccessIcon:supportsSuccessIcon(selected.id) && byId("custom-success-icon").checked,
  motion:dialog.open && !byId("motion").checked});
const inlinePreview = new window.GalleryPreview(inlineFrame, {
  ...stepCallbacks,
  active: () => !!inlineCard && !dialog.open,
  preparing() {
    clearTimeout(preparingTimeout);
    cancelAnimationFrame(revealFrame);
    inlineHost.classList.remove("live");
    inlineHost.setAttribute("aria-hidden", "true");
    inlineFrame.tabIndex = -1;
    if (inlineCard) {
      inlineCard.setAttribute("aria-busy", "true");
      byId("preview-status").textContent = "Preparing the live component preview.";
      preparingTimeout = setTimeout(() => {
        if (inlineCard && inlineCard.hasAttribute("aria-busy")) {
          inlineCard.querySelector(".card-play span").textContent = "Preparing…";
        }
      }, 150);
    }
  },
  prepared(_, hadInput) {
    clearTimeout(preparingTimeout);
    if (inlineCard) {
      revealInline();
      if (!hadInput) inlinePreview.setMotion(!dialog.open && !byId("motion").checked);
    }
  },
  error(message) {
    clearTimeout(preparingTimeout);
    stopInline();
    byId("preview-status").textContent = message;
  },
});
let startedAt;
const modalPreview = new window.GalleryPreview(frame, {
  ...stepCallbacks,
  active: () => dialog.open,
  height(value) {
    const next = Math.max(0, value + 2);
    if (next > stageMinHeight) {
      stageMinHeight = next;
      frame.parentElement.style.minHeight = next + "px";
    }
  },
  preparing() {
    stageMinHeight = 0;
    frame.parentElement.style.minHeight = "";
    byId("loading").hidden = false;
    byId("loading-message").textContent = "Preparing the Compose playground…";
    byId("retry").hidden = true;
    byId("runtime").textContent = "Preparing preview…";
    startedAt = performance.now();
    byId("runtime").classList.remove("ready");
    byId("advance").disabled = true;
    byId("replay").disabled = true;
  },
  prepared() {
    byId("loading").hidden = true;
    byId("runtime").textContent = "Live Compose preview";
    byId("render-time").textContent = `Preview prepared in ${Math.round(performance.now() - startedAt)} ms`;
    byId("runtime").classList.add("ready");
    byId("advance").disabled = false;
    byId("replay").disabled = false;
    modalPreview.setMotion(dialog.open && !byId("motion").checked);
  },
  error(message) {
    byId("loading").hidden = false;
    byId("loading-message").textContent = message;
    byId("runtime").textContent = "Preview unavailable";
    byId("runtime").classList.remove("ready");
    byId("retry").hidden = false;
    byId("advance").disabled = true;
    byId("replay").disabled = true;
  },
});
try {
  const saved = localStorage.getItem("animatables-theme");
  if (saved === "dark" || saved === "light") { dark = saved === "dark"; explicitTheme = true; }
} catch { /* Browser storage is optional. */ }
function syncMotionControl() {
  byId("motion").checked = prefersReduced.matches || userReduceMotion;
  byId("motion").disabled = prefersReduced.matches;
  byId("gallery-motion").checked = byId("motion").checked;
  byId("gallery-motion").disabled = prefersReduced.matches;
  byId("motion-note").textContent = prefersReduced.matches ? "Requested by your device." :
    userReduceMotion ? "Target states appear directly." : "Follows your device preference.";
}
function configure() {
  document.documentElement.classList.toggle("dark", dark);
  document.querySelectorAll(".card-visual source").forEach(source => {
    source.media = dark ? "all" : "not all";
  });
  byId("theme").setAttribute("aria-pressed", String(dark));
  byId("theme").setAttribute("aria-label", `Switch to ${dark ? "light" : "dark"} theme`);
  document.querySelector('meta[name="theme-color"]').content = getComputedStyle(document.documentElement).getPropertyValue("--bg").trim();
  if (dialog.open) modalPreview.prepare(modalContext());
  modalPreview.setMotion(dialog.open && !byId("motion").checked);
  if (inlineCard) {
    const item = components.find(c => c.id === inlineCard.dataset.component);
    inlinePreview.prepare(cardContext(item));
    inlinePreview.setMotion(!dialog.open && !byId("motion").checked);
  }
}
function updateExample() {
  const options = modalContext();
  let code = selected.code;
  if (selected.simulation) {
    if (byId("show-simulation").checked) code += "\n\n" + selected.simulation;
    if (byId("show-imports").checked) code = selected.imports + "\n\n" + code;
  }
  if (selected.id === "NumberPopIn") {
    const separator = options.decimalComma ? "," : ".";
    const anchor = options.numberAnchor;
    code = `NumberPopIn(
    value = formattedBalance,
    decimalSeparator = '${separator}',
    anchor = NumberFlowAnchor.${anchor},
    modifier = Modifier.fillMaxWidth(),
    style = MaterialTheme.typography.displaySmall,
)`;
  }
  if (selected.id === "AnimatedSparkline") {
    const spec = {spring:"SparklineDefaults.animationSpec", smooth:"tween(650)", instant:"snap()"};
    code = code.replace("SparklineDefaults.animationSpec", spec[options.trendMotion]);
  }
  if (hasCount(selected.id)) code = code.replace("count = 5", `count = ${options.count}`);
  if (selected.id === "CompletionSpinner") {
    if (!options.spinnerWavy) code = code.replace("Style.Wavy", "Style.Standard");
    if (!options.spinnerDeterminate) code = code.replace("    progress = { progress },\n", "");
  }
  if (options.customSuccessIcon) {
    code = code.slice(0, -1) + '    successIcon = { Icon(verifiedIcon, contentDescription = null) },\n)';
  }
  byId("code").textContent = code;
  byId("copy").textContent = "Copy code";
}
const settings = ["spinner-style", "spinner-mode", "custom-success-icon", "position-count",
  "trend-motion", "number-anchor", "number-format", "rtl", "largeText"];
function choose(id, navigate = true, params = new URLSearchParams()) {
  const component = components.find(item => item.id === id);
  if (!component) return;
  selected = component;
  stopInline();
  const results = components.filter(c => !document.querySelector(`[data-component="${c.id}"]`).hidden);
  browsing = results.includes(component) ? results : components;
  const index = browsing.indexOf(component);
  byId("previous").disabled = byId("next").disabled = browsing.length < 2;
  byId("recipe-options").hidden = !component.simulation;
  byId("show-imports").checked = byId("show-simulation").checked = false;
  byId("selected-name").textContent = component.title;
  byId("selected-description").textContent = component.description;
  byId("selected-group").textContent = component.group;
  byId("selected-position").textContent = `${String(index + 1).padStart(2, "0")} / ${browsing.length}`;
  updateDemoActions(component);
  byId("trend-options").hidden = id !== "AnimatedSparkline";
  byId("trend-motion").value = "spring";
  byId("number-options").hidden = id !== "NumberPopIn";
  byId("number-anchor").value = "Center";
  byId("number-format").value = "dot";
  byId("position-options").hidden = !hasCount(id);
  byId("position-count").value = "5";
  byId("spinner-style").value = "standard";
  byId("spinner-mode").value = "determinate";
  for (const key of settings) {
    const field = byId(key);
    if (field.type === "checkbox") field.checked = params.get(key) === "1";
    else if ([...field.options].some(option => option.value === params.get(key))) field.value = params.get(key);
  }
  byId("share-settings").textContent = "Copy preview link";
  updateExample();
  byId("signature").textContent = component.signature;
  const related = components.filter(item => item !== component && (
    (component.group === "Recipes" && component.code.includes(item.id + "(")) ||
    (item.group === "Recipes" && item.code.includes(component.id + "("))
  ));
  const suggestions = related.length ? related : components.filter(item =>
    item !== component && item.group === component.group).slice(0, 3);
  byId("related").replaceChildren(...suggestions.map(item => {
    const link = document.createElement("a");
    link.href = "#" + item.id;
    link.textContent = item.title;
    return link;
  }));
  document.querySelector(".generated-note").textContent =
    component.group === "Recipes" ? "Shared catalog example" : "From the Kotlin declaration and KDoc";
  byId("guidance").replaceChildren(...component.guidance.map(text => {
    const paragraph = document.createElement("p"); paragraph.textContent = text; return paragraph;
  }));
  byId("source").href = `https://github.com/flatspyder/animatables/blob/main/${component.source}`;
  byId("spinner-options").hidden = component.id !== "CompletionSpinner";
  byId("success-options").hidden = !supportsSuccessIcon(component.id);
  byId("api-details").open = false;
  byId("copy").textContent = "Copy code";
  clearTimeout(copyTimeout);
  if (!dialog.open) {
    opener = document.activeElement;
    dialog.showModal();
    byId("close-dialog").focus();
    if (navigate) history.pushState(null, "", `#${id}`);
  } else if (navigate) history.replaceState(null, "", `#${id}`);
  dialog.scrollTop = 0;
  configure();
}
function search() {
  stopInline();
  const query = byId("search").value.trim().toLowerCase();
  let count = 0;
  document.querySelectorAll("[data-component]").forEach(button => {
    const item = components.find(item => item.id === button.dataset.component);
    const show = (filter === "All" || item.group === filter) &&
      `${item.id} ${item.title} ${item.description}`.toLowerCase().includes(query);
    button.hidden = !show;
    if (show) count++;
  });
  byId("result-count").textContent = `${count} ${count === 1 ? "example" : "examples"}${filter === "All" && !query ? "" : " found"}`;
  document.querySelector(".component-grid").classList.toggle("featured", filter === "All" && !query);
  byId("empty").hidden = count > 0;
}
function positionInline(immediate = false, targetCard = inlineCard) {
  cancelAnimationFrame(positionFrame);
  const place = () => {
    if (!(targetCard instanceof Element) || targetCard.hidden) return false;
    const rect = targetCard.querySelector(".card-visual").getBoundingClientRect();
    const width = Math.round(rect.width);
    const height = Math.round(rect.height);
    const nextSize = `${width}x${height}`;
    const resized = nextSize !== lastInlineSize;
    lastInlineSize = nextSize;
    Object.assign(inlineHost.style, {left:`${Math.round(rect.left + window.scrollX)}px`, top:`${Math.round(rect.top + window.scrollY)}px`,
      width:`${width}px`, height:`${height}px`,
      backgroundColor:getComputedStyle(targetCard).backgroundColor});
    if (inlineFrame.hasAttribute("style")) inlineFrame.removeAttribute("style");
    return resized;
  };
  if (immediate === true) return place();
  positionFrame = requestAnimationFrame(place);
  return false;
}
function updateCardLabel(item) {
  const button = inlineCard.querySelector(".card-play");
  const label = actionLabel(item);
  button.querySelector("span").textContent = label;
  button.title = label;
  button.setAttribute("aria-label", `${label} for ${item.title}`);
}
function revealInline() {
  if (!inlineCard || inlinePreview.context.component !== inlineCard.dataset.component) return;
  inlineHost.classList.add("live");
  inlineHost.setAttribute("aria-hidden", "false");
  inlineFrame.tabIndex = 0;
  inlineCard.removeAttribute("aria-busy");
  const item = components.find(c => c.id === inlineCard.dataset.component);
  updateCardLabel(item);
  positionInline(true, inlineCard);
  inlineFrame.title = `Interactive ${item.title} card`;
  byId("preview-status").textContent = `${item.title} is playing on its card.`;
}
function stopInline(switching = false) {
  clearTimeout(preparingTimeout);
  cancelAnimationFrame(revealFrame);
  inlinePreview.setMotion(false);
  inlineHost.classList.remove("live");
  inlineHost.setAttribute("aria-hidden", "true");
  inlineFrame.tabIndex = -1;
  if (!switching) {
    inlineHost.removeAttribute("style");
    lastInlineSize = "";
  }
  if (inlineCard) {
    byId("preview-status").textContent = "Preview stopped.";
    inlineCard.classList.remove("playing");
    inlineCard.removeAttribute("aria-busy");
    const button = inlineCard.querySelector(".card-play");
    button.querySelector("span").textContent = "";
    button.title = "Play animation";
    const item = components.find(c => c.id === inlineCard.dataset.component);
    button.setAttribute("aria-label", `Play ${item.title} animation`);
  }
  inlineCard = null;
}
function playInline(id, activateOnly = false) {
  const item = components.find(c => c.id === id);
  const card = document.querySelector(`[data-component="${id}"]`);
  if (inlineCard !== card) stopInline(true);
  inlineCard = card;
  inlineCard.classList.add("playing");
  const resized = positionInline(true, card);
  if (activateOnly) {
    inlinePreview.prepare(cardContext(item));
    inlinePreview.setMotion(!byId("motion").checked);
  } else {
    inlinePreview.action(cardContext(item));
  }
  if (inlinePreview.prepared) {
    if (resized) {
      revealFrame = requestAnimationFrame(() => {
        if (inlineCard === card && inlinePreview.prepared) revealInline();
      });
    } else {
      revealInline();
    }
  }
}
document.querySelectorAll("[data-play]").forEach(button => button.addEventListener("click", () => playInline(button.dataset.play)));
document.querySelectorAll("[data-details]").forEach(button => button.addEventListener("click", () => choose(button.dataset.details)));
// Prepare during discovery without starting an animation or taking over an active card.
document.querySelectorAll("[data-component]").forEach(card => {
  const prepare = () => {
    if (!inlineCard && !dialog.open) {
      positionInline(true, card);
      inlinePreview.prepare(cardContext(components.find(c => c.id === card.dataset.component)));
    }
  };
  card.querySelector(".card-visual").addEventListener("click", () => playInline(card.dataset.component, true));
  card.addEventListener("pointerenter", prepare);
  card.addEventListener("focusin", prepare);
});
window.addEventListener("resize", () => positionInline());
document.fonts?.ready.then(() => positionInline());
new ResizeObserver(() => positionInline()).observe(document.querySelector(".component-grid"));
const visibility = new IntersectionObserver(entries => {
  if (entries.some(entry => entry.target === inlineCard && !entry.isIntersecting)) stopInline();
});
document.querySelectorAll("[data-component]").forEach(card => visibility.observe(card));
document.addEventListener("visibilitychange", () => { if (document.hidden) stopInline(); });
const preload = new IntersectionObserver(entries => {
  if (entries.some(entry => entry.isIntersecting)) {
    if (!inlineCard) inlinePreview.prepare(cardContext(components[0]));
    preload.disconnect();
  }
}, {rootMargin:"400px"});
preload.observe(byId("gallery"));
document.querySelectorAll("[data-filter]").forEach(button => {
  button.querySelector("span").textContent = button.dataset.filter === "All" ? components.length : components.filter(c => c.group === button.dataset.filter).length;
  button.addEventListener("click", () => {
    filter = button.dataset.filter;
    document.querySelectorAll("[data-filter]").forEach(item => item.setAttribute("aria-pressed", String(item === button)));
    search();
  });
});
byId("search").addEventListener("input", search);
byId("clear-search").addEventListener("click", () => {
  byId("search").value = "";
  document.querySelector('[data-filter="All"]').click();
  byId("search").focus();
});
document.addEventListener("keydown", event => {
  if (event.key === "/" && !dialog.open && !["INPUT", "TEXTAREA", "SELECT"].includes(document.activeElement.tagName) && !event.ctrlKey && !event.metaKey && !event.altKey) {
    event.preventDefault(); byId("search").focus();
  }
});
byId("advance").addEventListener("click", () => {
  modalPreview.action(modalContext());
});
byId("replay").addEventListener("click", () => modalPreview.action(modalContext(), "replay"));
byId("share-settings").addEventListener("click", async () => {
  const params = new URLSearchParams();
  for (const key of settings) {
    const field = byId(key);
    if (field.closest("[hidden]")) continue;
    if (field.type === "checkbox") {
      if (field.checked) params.set(key, "1");
    } else params.set(key, field.value);
  }
  const url = new URL(location.href);
  url.hash = selected.id + (params.size ? "?" + params : "");
  history.replaceState(null, "", url);
  try {
    await navigator.clipboard.writeText(url.href);
    byId("share-settings").textContent = "Link copied";
  } catch {
    byId("share-settings").textContent = "Copy from address bar";
  }
});
for (const id of settings) {
  byId(id).addEventListener("change", () => {
    byId("share-settings").textContent = "Copy preview link";
    history.replaceState(null, "", "#" + selected.id);
    updateExample();
    if (dialog.open) modalPreview.prepare(modalContext());
  });
}
byId("theme").addEventListener("click", () => {
  dark = !dark; explicitTheme = true;
  try { localStorage.setItem("animatables-theme", dark ? "dark" : "light"); } catch { /* Optional persistence. */ }
  configure();
});
prefersDark.addEventListener("change", () => { if (!explicitTheme) { dark = prefersDark.matches; configure(); } });
byId("motion").addEventListener("change", () => { userReduceMotion = byId("motion").checked; syncMotionControl(); configure(); });
byId("gallery-motion").addEventListener("change", () => { userReduceMotion = byId("gallery-motion").checked; syncMotionControl(); configure(); });
prefersReduced.addEventListener("change", () => { syncMotionControl(); configure(); });
byId("copy").addEventListener("click", async () => {
  const copied = selected.id;
  try {
    await navigator.clipboard.writeText(byId("code").textContent);
    if (selected.id !== copied) return;
    byId("copy").textContent = "Copied ✓";
    byId("copy-status").textContent = `${selected.id} example copied.`;
  } catch {
    const selection = window.getSelection(); const range = document.createRange();
    range.selectNodeContents(byId("code")); selection.removeAllRanges(); selection.addRange(range);
    byId("copy").textContent = "Code selected";
    byId("copy-status").textContent = "Copy unavailable. The code is selected for manual copying.";
  }
  clearTimeout(copyTimeout);
  copyTimeout = setTimeout(() => { byId("copy").textContent = "Copy code"; }, 2000);
});
byId("retry").addEventListener("click", () => {
  byId("loading-message").textContent = "Preparing the Compose playground…";
  byId("runtime").textContent = "Loading preview…";
  byId("retry").hidden = true;
  modalPreview.prepare(modalContext());
});
byId("close-dialog").addEventListener("click", () => dialog.close());
dialog.addEventListener("click", event => { if (event.target === dialog) {
  const bounds = dialog.getBoundingClientRect();
  if (event.clientX < bounds.left || event.clientX > bounds.right || event.clientY < bounds.top || event.clientY > bounds.bottom) dialog.close();
} });
dialog.addEventListener("close", () => {
  stageMinHeight = 0;
  frame.parentElement.style.minHeight = "";
  if (components.some(item => `#${item.id}` === location.hash.split("?")[0])) history.replaceState(null, "", "#gallery");
  configure();
  if (opener?.isConnected) opener.focus({ preventScroll: true });
});
byId("show-imports").addEventListener("change", updateExample);
byId("show-simulation").addEventListener("change", updateExample);
byId("previous").addEventListener("click", () => choose(browsing[(browsing.indexOf(selected) + browsing.length - 1) % browsing.length].id));
byId("next").addEventListener("click", () => choose(browsing[(browsing.indexOf(selected) + 1) % browsing.length].id));
function route() {
  const [id, query] = location.hash.slice(1).split("?");
  if (id === "recipes") {
    if (dialog.open) dialog.close();
    byId("search").value = "";
    document.querySelector('[data-filter="Recipes"]').click();
    byId("gallery").scrollIntoView();
  } else if (components.some(item => item.id === id)) choose(id, false, new URLSearchParams(query));
  else if (dialog.open) dialog.close();
}
window.addEventListener("hashchange", route);
syncMotionControl(); configure(); route();
