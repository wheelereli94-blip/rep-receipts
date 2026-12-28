// RepReceipts web app. Everything runs in this browser: no accounts, no analytics,
// no cookies, no network calls except loading this site's own files.
import {
  MIN_VOTES_FOR_REVEAL, RECOMMENDED_VOTES_FOR_ACCURACY, resolveZip, findState, delegationFor, houseMemberFor,
  calculateAll, overallMatchPercent, biggestOverallMismatch, substantiveVoteCount, districtTag, memberBadge,
  shortTitleName, extractInitials, decodeBillIds, encodeCode, buildWebLink, buildChallengeShareText,
  buildTextSummary, chamberLabel,
} from "./lib/core.js";
import { drawScorecard, CARD_SIZE } from "./lib/card.js";
import { isNativeApp, nativeShareImage, nativeShareText, tapFeedback } from "./lib/native.js";

const STORE_KEY = "repreceipts.web.v1";
const $ = (id) => document.getElementById(id);
const STEPS = ["zip", "district", "delegation", "vote", "receipts"];

let data = null;
let state = loadState();
let pendingZip = null; // { zip, match } while the user picks a district
let cardBlob = null;

function emptyState() {
  return { zip: null, stateCode: null, district: null, votes: {}, index: 0, revealed: false, challenge: [] };
}

function loadState() {
  try {
    const raw = localStorage.getItem(STORE_KEY);
    return raw ? { ...emptyState(), ...JSON.parse(raw) } : emptyState();
  } catch {
    return emptyState();
  }
}

function saveState() {
  try {
    localStorage.setItem(STORE_KEY, JSON.stringify(state));
  } catch {
    /* storage full or blocked: the app still works for this visit */
  }
}

function announce(msg) {
  const el = $("status");
  el.textContent = "";
  setTimeout(() => (el.textContent = msg), 30);
}

function el(tag, attrs = {}, ...children) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (v === null || v === undefined || v === false) continue;
    if (k === "class") node.className = v;
    else if (k === "text") node.textContent = v;
    else node.setAttribute(k, v === true ? "" : v);
  }
  for (const c of children.flat()) if (c !== null && c !== undefined) node.append(c);
  return node;
}

function extLink(href, text) {
  return el("a", { href, target: "_blank", rel: "noopener noreferrer" }, text);
}

function show(step, { focus = true } = {}) {
  for (const s of STEPS) $(`step-${s}`).hidden = s !== step;
  if (focus) {
    const heading = $(`step-${step}`).querySelector("h1, h2");
    heading?.focus({ preventScroll: true });
    window.scrollTo({ top: 0, behavior: "auto" });
  }
}

// ------------------------------------------------------------ bills in play

function activeBills() {
  if (state.challenge.length) {
    const byId = new Map(data.bills.map((b) => [b.id, b]));
    return state.challenge.map((id) => byId.get(id)).filter(Boolean);
  }
  return data.bills;
}

function activeIds() {
  return activeBills().map((b) => b.id);
}

function renderChallengeBanner() {
  const on = state.challenge.length > 0;
  $("challenge-banner").hidden = !on;
  if (on) $("challenge-banner-text").textContent = `${encodeCode(state.challenge, data.bills.map((b) => b.id))} · ${state.challenge.length} bills`;
}

function applyChallenge(raw) {
  const ids = decodeBillIds(raw);
  if (!ids.length) return false;
  state.challenge = ids;
  state.index = 0;
  state.revealed = false;
  saveState();
  renderChallengeBanner();
  announce(`Friend challenge loaded with ${ids.length} bills.`);
  return true;
}

// ------------------------------------------------------------ ZIP + district

function onZipSubmit(e) {
  e.preventDefault();
  const input = $("zip-input");
  const err = $("zip-error");
  const result = resolveZip(data, input.value);
  input.setAttribute("aria-invalid", result.ok ? "false" : "true");
  if (!result.ok) {
    err.textContent = result.reason === "invalid"
      ? "Enter a 5-digit ZIP code, like 04073."
      : "That ZIP isn't in one of the 50 states. Washington, D.C. and U.S. territories elect non-voting delegates, so they aren't covered yet.";
    input.focus();
    return;
  }
  err.textContent = "";
  const zip = input.value.trim().slice(0, 5);
  if (result.needsConfirmation) {
    pendingZip = { zip, match: result };
    renderDistrictPicker();
    show("district");
  } else {
    setLocation(zip, result.state.code, result.primaryDistrict);
  }
}

function renderDistrictPicker() {
  const { zip, match } = pendingZip;
  const { state: st, candidates, city } = match;
  $("district-intro").textContent = candidates.length < st.districts
    ? `ZIP ${zip}${city ? ` (${city})` : ""} is split between ${candidates.length} House districts in ${st.name}. Pick the one you live in.`
    : `We can't confirm the House district for ZIP ${zip} offline. ${st.name} has ${st.districts} districts. Pick yours, or look it up on house.gov first.`;
  $("district-legend").textContent = `Choose your ${st.name} House district`;
  const box = $("district-options");
  box.replaceChildren();
  const label = (d) => {
    const rep = houseMemberFor(data, st.code, d);
    return `${districtTag(st.code, d)}${rep ? ` · ${rep.name}` : ""}`;
  };
  if (candidates.length > 6) {
    // Long lists read better as a dropdown, especially on phones.
    const select = el("select", { id: "district-select", name: "district", "aria-labelledby": "district-legend" },
      el("option", { value: "", text: "Select a district" }),
      candidates.map((d) => el("option", { value: String(d), text: label(d) })));
    box.append(select);
  } else {
    candidates.forEach((d, i) => {
      const id = `district-${d}`;
      box.append(
        el("div", { class: "option" },
          el("input", { type: "radio", name: "district", id, value: String(d), checked: i === 0 && candidates.length <= 3 }),
          el("label", { for: id, text: label(d) }))
      );
    });
  }
  $("district-error").textContent = "";
}

function onDistrictSubmit(e) {
  e.preventDefault();
  const select = $("district-select");
  const value = select ? select.value : document.querySelector('input[name="district"]:checked')?.value;
  if (!value) {
    $("district-error").textContent = "Choose a district to continue.";
    (select ?? document.querySelector('input[name="district"]'))?.focus();
    return;
  }
  setLocation(pendingZip.zip, pendingZip.match.state.code, Number(value));
}

function setLocation(zip, stateCode, district) {
  state.zip = zip;
  state.stateCode = stateCode;
  state.district = district;
  saveState();
  pendingZip = null;
  renderDelegation();
  show("delegation");
}

function memberItem(m) {
  return el("li", { class: "member" },
    el("span", { class: "avatar", "aria-hidden": "true", text: extractInitials(m.name, m.lastName) }),
    el("span", { class: "member-text" },
      el("strong", { text: m.name }),
      el("span", { class: "muted", text: memberBadge(m) }),
      m.url ? extLink(m.url, `Official site for ${shortTitleName(m)}`) : null));
}

function renderDelegation() {
  const st = findState(data, state.stateCode);
  const deleg = delegationFor(data, state.stateCode, state.district);
  $("delegation-place").textContent = `ZIP ${state.zip} · ${st.name} · ${districtTag(st.code, state.district)}`;
  $("delegation-list").replaceChildren(...deleg.members.map(memberItem));
  const note = $("delegation-note");
  note.hidden = !!deleg.house;
  if (!deleg.house) {
    note.replaceChildren(
      `Your House member for ${districtTag(st.code, state.district)} isn't in our list, which was last updated ${formatDate(data.rosterAsOf)}. The seat may be vacant. Only your senators will be scored. `,
      extLink("https://www.house.gov/representatives/find-your-representative", "Look up your representative on house.gov"),
      "."
    );
  }
  $("start-voting").textContent = substantiveVoteCount(state.votes, activeIds()) > 0 ? "Keep voting" : "Start voting";
}

// ------------------------------------------------------------ blind voting

function renderVote() {
  const bills = activeBills();
  state.index = Math.min(Math.max(0, state.index), bills.length - 1);
  const bill = bills[state.index];
  const v = state.votes[bill.id];
  $("vote-progress").textContent = `Bill ${state.index + 1} of ${bills.length}`;
  $("vote-progress-bar").style.width = `${((state.index + 1) / bills.length) * 100}%`;
  $("bill-number").textContent = bill.billNumber;
  $("bill-category").textContent = bill.category;
  $("bill-date").textContent = formatDate(bill.voteDate);
  $("bill-title").textContent = bill.title;
  $("bill-summary").textContent = bill.summary;
  $("bill-for").textContent = bill.supporters;
  $("bill-against").textContent = bill.critics;
  for (const btn of document.querySelectorAll("[data-choice]")) {
    btn.setAttribute("aria-pressed", String(v?.choice === btn.dataset.choice));
  }
  $("priority-input").checked = !!v?.priority;
  $("prev-bill").disabled = state.index === 0;
  $("next-bill").disabled = state.index === bills.length - 1;

  const count = substantiveVoteCount(state.votes, activeIds());
  const ready = count >= MIN_VOTES_FOR_REVEAL;
  $("reveal-btn").hidden = !ready;
  $("reveal-hint").textContent = ready
    ? `You've voted on ${count} bill${count === 1 ? "" : "s"}. Reveal now, or keep going for a more accurate score.`
    : `Vote Yea or Nay on ${MIN_VOTES_FOR_REVEAL - count} more bill${MIN_VOTES_FOR_REVEAL - count === 1 ? "" : "s"} to reveal your receipts.`;
}

function formatDate(iso) {
  const [y, m, d] = iso.split("-").map(Number);
  return new Date(Date.UTC(y, m - 1, d)).toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric", timeZone: "UTC" });
}

function castVote(choice) {
  tapFeedback();
  const bill = activeBills()[state.index];
  state.votes[bill.id] = { choice, priority: choice === "SKIP" ? false : $("priority-input").checked };
  saveState();
  const bills = activeBills();
  const label = choice === "SKIP" ? "Skipped" : `Voted ${choice === "YEA" ? "Yea" : "Nay"}`;
  if (state.index < bills.length - 1) {
    state.index++;
    renderVote();
    announce(`${label}. Now showing bill ${state.index + 1} of ${bills.length}.`);
    $("bill-title").setAttribute("tabindex", "-1");
    $("bill-title").focus({ preventScroll: false });
  } else {
    renderVote();
    const ready = substantiveVoteCount(state.votes, activeIds()) >= MIN_VOTES_FOR_REVEAL;
    announce(`${label}. That was the last bill.${ready ? " You can reveal your receipts." : ""}`);
    (ready ? $("reveal-btn") : $("prev-bill")).focus();
  }
}

function onPriorityChange() {
  const bill = activeBills()[state.index];
  const v = state.votes[bill.id];
  if (v && v.choice !== "SKIP") {
    v.priority = $("priority-input").checked;
    saveState();
  }
}

// ------------------------------------------------------------ receipts

function currentResults() {
  const deleg = delegationFor(data, state.stateCode, state.district);
  const bills = activeBills();
  const results = calculateAll(data, deleg.members, bills, state.votes);
  return { deleg, bills, results, spotlight: biggestOverallMismatch(results), votedCount: substantiveVoteCount(state.votes, bills.map((b) => b.id)) };
}

function positionText(p) {
  return p === "YEA" ? "Yea" : p === "NAY" ? "Nay" : "No recorded vote";
}

function renderReceipts() {
  const { bills, results, spotlight, votedCount } = currentResults();
  const overall = overallMatchPercent(results);
  $("overall-pct").textContent = overall !== null ? `${overall}%` : "No score yet";
  $("overall-text").textContent = overall !== null
    ? `Across ${votedCount} bills you voted on, your members voted the same way as you ${overall}% of the time on average.`
    : "None of your members has a recorded vote on the bills you voted on yet. Try voting on more bills.";
  const nudge = $("accuracy-nudge");
  nudge.hidden = !(votedCount < RECOMMENDED_VOTES_FOR_ACCURACY && votedCount < bills.length);
  nudge.textContent = `Scores get more reliable with more votes. Try at least ${RECOMMENDED_VOTES_FOR_ACCURACY}.`;

  const spot = $("spotlight");
  spot.hidden = !spotlight;
  if (spotlight) {
    const c = spotlight.comparison;
    spot.replaceChildren(
      el("p", { class: "kicker", text: c.isHighPriority ? "Biggest split · counts double" : "Biggest split" }),
      el("p", {}, el("strong", { text: `${c.bill.billNumber}: ${c.bill.title}` })),
      el("p", { text: `You voted ${positionText(c.userChoice)}. ${shortTitleName(spotlight.member)} voted ${positionText(c.repPosition)}.` })
    );
  }

  const list = $("receipts-list");
  list.replaceChildren();
  for (const r of results) {
    const m = r.member;
    const headingId = `rcpt-${m.id}`;
    const rows = bills.filter((b) => state.votes[b.id] && state.votes[b.id].choice !== "SKIP").map((b) => {
      const comp = r.comparisons.find((c) => c.bill.id === b.id);
      const yours = state.votes[b.id];
      const rollUrl = m.chamber === "senate" ? b.senateRollCallUrl : b.houseRollCallUrl;
      const verdict = comp ? (comp.isMatch ? ["match", "✓ Match"] : ["split", "✕ Split"]) : ["none", "No recorded vote"];
      return el("li", { class: `receipt ${verdict[0]}` },
        el("p", { class: "receipt-bill" }, el("strong", { text: b.billNumber }), ` ${b.title}`),
        el("p", { class: "receipt-votes" },
          el("span", { text: `You: ${positionText(yours.choice)}${yours.priority ? " (counts double)" : ""}` }),
          el("span", { text: `${shortTitleName(m)}: ${positionText(comp ? comp.repPosition : "NO_RECORDED_VOTE")}` }),
          el("span", { class: "verdict", text: verdict[1] })),
        el("p", { class: "receipt-links muted" },
          `${b.officialTally}. `,
          rollUrl ? extLink(rollUrl, `Official roll call for ${b.billNumber}`) : null,
          rollUrl && b.congressGovUrl ? " · " : null,
          b.congressGovUrl ? extLink(b.congressGovUrl, `${b.billNumber} on congress.gov`) : null));
    });
    list.append(
      el("section", { class: "card member-receipt", "aria-labelledby": headingId },
        el("div", { class: "member-head" },
          el("span", { class: "avatar", "aria-hidden": "true", text: extractInitials(m.name, m.lastName) }),
          el("div", {},
            el("h3", { id: headingId, text: m.name }),
            el("p", { class: "muted", text: memberBadge(m) })),
          el("p", { class: "member-pct", text: r.percent !== null ? `${r.percent}%` : "—" })),
        el("p", { class: "muted", text: r.percent !== null ? `${r.matched} match · ${r.mismatched} split${r.noRecord ? ` · ${r.noRecord} with no recorded vote` : ""}` : "No recorded vote on the bills you voted on. They may not have been in office or in that chamber for these votes." }),
        el("ul", { class: "receipts" }, rows))
    );
  }

  $("challenge-code").textContent = encodeCode(challengeIds(), data.bills.map((b) => b.id));
  renderCard();
}

function challengeIds() {
  const bills = activeBills();
  const voted = bills.filter((b) => ["YEA", "NAY"].includes(state.votes[b.id]?.choice)).map((b) => b.id);
  return voted.length >= MIN_VOTES_FOR_REVEAL ? voted : data.bills.slice(0, 5).map((b) => b.id);
}

function appUrl() {
  return location.protocol.startsWith("http") ? `${location.origin}${location.pathname}` : null;
}

function renderCard() {
  const { results, spotlight, votedCount } = currentResults();
  const st = findState(data, state.stateCode);
  const canvas = document.createElement("canvas");
  canvas.width = CARD_SIZE;
  canvas.height = CARD_SIZE;
  drawScorecard(canvas.getContext("2d"), { tag: districtTag(st.code, state.district), stateName: st.name, votedCount, results, spotlight });
  const overall = overallMatchPercent(results);
  $("card-preview").alt = `Scorecard image: ${overall !== null ? `${overall}% blind ballot match` : "no score yet"}. ${results.map((r) => `${r.member.name}, ${chamberLabel(r.member)}, ${r.percent !== null ? `${r.percent}%` : "no recorded vote"}`).join("; ")}.`;
  canvas.toBlob((blob) => {
    cardBlob = blob;
    const old = $("card-preview").src;
    $("card-preview").src = URL.createObjectURL(blob);
    if (old.startsWith("blob:")) URL.revokeObjectURL(old);
  }, "image/png");
}

function cardFileName() {
  return `RepReceipts_${districtTag(state.stateCode, state.district).replace("-", "_")}.png`;
}

function downloadCard() {
  if (!cardBlob) return;
  const a = el("a", { href: URL.createObjectURL(cardBlob), download: cardFileName() });
  document.body.append(a);
  a.click();
  setTimeout(() => {
    URL.revokeObjectURL(a.href);
    a.remove();
  }, 1000);
  announce("Scorecard image downloaded.");
}

function summaryText() {
  const { results, spotlight, votedCount } = currentResults();
  return buildTextSummary({ tag: districtTag(state.stateCode, state.district), votedCount, results, spotlight, appUrl: appUrl() });
}

async function copyText(text, okMsg) {
  try {
    await navigator.clipboard.writeText(text);
    announce(okMsg);
  } catch {
    window.prompt("Copy this text:", text);
  }
}

async function shareCard() {
  if (!cardBlob) return;
  const file = new File([cardBlob], cardFileName(), { type: "image/png" });
  const text = summaryText();
  try {
    if (await nativeShareImage(cardBlob, cardFileName(), "My RepReceipts scorecard", text)) return;
  } catch {
    // fall through to the web share below
  }
  if (navigator.canShare?.({ files: [file] })) {
    try {
      await navigator.share({ files: [file], title: "My RepReceipts scorecard", text });
      return;
    } catch (err) {
      if (err?.name === "AbortError") return;
    }
  }
  downloadCard();
}

function challengeText() {
  return buildChallengeShareText(challengeIds(), data.bills, appUrl());
}

async function shareChallenge() {
  const text = challengeText();
  try {
    if (await nativeShareText("RepReceipts challenge", text)) return;
  } catch {
    // fall through to the web share below
  }
  if (navigator.share) {
    try {
      await navigator.share({ title: "RepReceipts challenge", text });
      return;
    } catch (err) {
      if (err?.name === "AbortError") return;
    }
  }
  copyText(text, "Challenge message copied.");
}

function copyChallengeLink() {
  const url = appUrl();
  const ids = challengeIds();
  const link = url ? buildWebLink(url, ids, data.bills.map((b) => b.id)) : encodeCode(ids, data.bills.map((b) => b.id));
  copyText(link, "Challenge link copied.");
}

// ------------------------------------------------------------ data + routing

function clearData() {
  if (!window.confirm("Clear your ZIP, district and all votes from this browser?")) return;
  try {
    localStorage.removeItem(STORE_KEY);
  } catch {
    /* ignore */
  }
  state = emptyState();
  pendingZip = null;
  $("zip-input").value = "";
  renderChallengeBanner();
  show("zip");
  announce("Your data was cleared from this browser.");
}

function goVote() {
  renderVote();
  show("vote");
}

function goReceipts() {
  state.revealed = true;
  saveState();
  renderReceipts();
  show("receipts");
}

function resume() {
  if (!state.stateCode || !findState(data, state.stateCode)) return show("zip", { focus: false });
  if (state.revealed && substantiveVoteCount(state.votes, activeIds()) >= MIN_VOTES_FOR_REVEAL) {
    renderReceipts();
    return show("receipts", { focus: false });
  }
  renderDelegation();
  show("delegation", { focus: false });
}

function wire() {
  $("zip-form").addEventListener("submit", onZipSubmit);
  $("district-form").addEventListener("submit", onDistrictSubmit);
  $("challenge-form").addEventListener("submit", (e) => {
    e.preventDefault();
    const ok = applyChallenge($("challenge-input").value);
    $("challenge-error").textContent = ok ? "" : "Couldn't read that challenge code. Try a code like RR-ABCDE.";
    if (ok) {
      $("challenge-input").value = "";
      if (state.stateCode) goVote();
      else $("zip-input").focus();
    }
  });
  $("challenge-exit").addEventListener("click", () => {
    state.challenge = [];
    state.index = 0;
    saveState();
    renderChallengeBanner();
    announce("Challenge closed. Showing all bills.");
    if (!$("step-vote").hidden) renderVote();
    if (!$("step-receipts").hidden) renderReceipts();
  });
  for (const btn of document.querySelectorAll("[data-go]")) btn.addEventListener("click", () => show(btn.dataset.go));
  $("start-voting").addEventListener("click", goVote);
  for (const btn of document.querySelectorAll("[data-choice]")) btn.addEventListener("click", () => castVote(btn.dataset.choice));
  $("priority-input").addEventListener("change", onPriorityChange);
  $("prev-bill").addEventListener("click", () => { state.index--; saveState(); renderVote(); });
  $("next-bill").addEventListener("click", () => { state.index++; saveState(); renderVote(); });
  $("reveal-btn").addEventListener("click", goReceipts);
  $("more-votes").addEventListener("click", goVote);
  $("download-card").addEventListener("click", downloadCard);
  $("share-card").addEventListener("click", shareCard);
  $("copy-summary").addEventListener("click", () => copyText(summaryText(), "Text summary copied."));
  $("share-challenge").addEventListener("click", shareChallenge);
  $("copy-challenge").addEventListener("click", copyChallengeLink);
  $("clear-data").addEventListener("click", clearData);
}

async function init() {
  wire();
  try {
    const res = await fetch("data/data.json");
    if (!res.ok) throw new Error(String(res.status));
    data = await res.json();
  } catch {
    $("zip-error").textContent = "Couldn't load the bill data. Check your connection and reload the page.";
    return;
  }
  const params = new URLSearchParams(location.search);
  if (params.has("bills")) {
    applyChallenge(`bills=${params.get("bills")}`);
    history.replaceState(null, "", location.pathname);
  }
  renderChallengeBanner();
  if (state.challenge.length && state.stateCode) goVote();
  else resume();

  if (isNativeApp()) {
    // In the iPhone app the share sheet saves images, so the browser-only download button is hidden.
    $("download-card").hidden = true;
    $("zip-help").textContent = "Your ZIP is used only on this phone to find your district. It is never sent anywhere.";
  }
  if ("serviceWorker" in navigator && location.protocol.startsWith("http")) {
    navigator.serviceWorker.register("sw.js").catch(() => {});
  }
}

init();
