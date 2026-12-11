/*! RepReceipts embed v1 · BY5 · https://by5.app
 * Usage: <div data-repreceipts-member="K000377"></div>
 *        <script src="https://YOUR-API-HOST/embed.js" async></script>
 * Optional attributes on the div: data-repreceipts-limit="5" (1-12), data-repreceipts-api="https://YOUR-API-HOST".
 * No cookies and no local storage. Data comes only from the RepReceipts API; the member photo
 * loads from the public congress image archive with no referrer. Add data-repreceipts-photo="off" to skip it. */
(function () {
  "use strict";
  var script = document.currentScript;
  var defaultApi = "";
  try { if (script && script.src) defaultApi = new URL(script.src, location.href).origin; } catch (e) {}
  var BY5 = "https://by5.app/?utm_source=repreceipts&utm_medium=embed&utm_campaign=widget";
  var LABEL = { YEA: "Yea", NAY: "Nay", NO_RECORDED_VOTE: "No recorded vote" };
  var MARK = { YEA: "✓", NAY: "✕", NO_RECORDED_VOTE: "–" };
  var CSS =
    ":host{all:initial;display:block}" +
    ".c{font:14px/1.4 system-ui,-apple-system,'Segoe UI',Roboto,sans-serif;color:#1f2328;background:#fff;border:1px solid #d0d7de;border-radius:12px;padding:14px 16px;max-width:420px;box-sizing:border-box}" +
    ".h{display:flex;gap:10px;align-items:center;margin:0 0 10px}" +
    ".h img{width:40px;height:48px;object-fit:cover;border-radius:6px;background:#eaeef2;flex:none}" +
    ".n{font-size:16px;font-weight:600;margin:0}.s{color:#57606a;font-size:12px;margin:0}" +
    "ul{list-style:none;margin:0;padding:0}li{display:flex;gap:10px;align-items:flex-start;padding:8px 0;border-top:1px solid #eaeef2}" +
    ".p{flex:none;min-width:58px;text-align:center;font-size:12px;font-weight:600;border:1px solid #8c959f;border-radius:999px;padding:2px 8px;color:#1f2328;background:#f6f8fa}" +
    ".p.NO_RECORDED_VOTE{border-style:dashed;color:#57606a;background:transparent}" +
    ".t{margin:0;font-weight:500}.t a{color:inherit}.d{color:#57606a;font-size:12px;margin:2px 0 0}" +
    ".f{margin:10px 0 0;font-size:11px;color:#57606a;display:flex;justify-content:space-between;gap:8px;flex-wrap:wrap}.f a{color:#57606a}" +
    ".m{color:#57606a;margin:0}" +
    "a:focus-visible{outline:2px solid #0969da;outline-offset:2px;border-radius:2px}" +
    "@media (prefers-color-scheme:dark){.c{color:#e6edf3;background:#0d1117;border-color:#30363d}.s,.d,.f,.f a,.m{color:#8d96a0}li{border-color:#21262d}.p{color:#e6edf3;background:#161b22;border-color:#6e7681}.p.NO_RECORDED_VOTE{color:#8d96a0;background:transparent}.h img{background:#21262d}}";

  function el(tag, attrs, kids) {
    var n = document.createElement(tag);
    for (var k in attrs || {}) {
      if (k === "text") n.textContent = attrs[k];
      else n.setAttribute(k, attrs[k]);
    }
    (kids || []).forEach(function (c) { if (c) n.appendChild(c); });
    return n;
  }

  function safeUrl(u) {
    try { var x = new URL(u); return x.protocol === "https:" ? x.href : null; } catch (e) { return null; }
  }

  function fmtDate(iso) {
    var d = new Date(iso + "T12:00:00Z");
    return isNaN(d) ? iso : d.toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric", timeZone: "UTC" });
  }

  function footer() {
    return el("p", { class: "f" }, [
      el("span", { text: "Source: clerk.house.gov · senate.gov" }),
      el("a", { href: BY5, target: "_blank", rel: "noopener", text: "Powered by RepReceipts · BY5" })
    ]);
  }

  function render(host) {
    if (host.__rr) return;
    host.__rr = 1;
    var id = (host.getAttribute("data-repreceipts-member") || "").trim().toUpperCase();
    var api = (host.getAttribute("data-repreceipts-api") || defaultApi).replace(/\/+$/, "");
    var limit = Math.min(12, Math.max(1, parseInt(host.getAttribute("data-repreceipts-limit"), 10) || 5));
    var root = host.attachShadow ? host.attachShadow({ mode: "open" }) : host;
    var card = el("section", { class: "c", "aria-busy": "true", "aria-label": "Recent congressional votes" }, [el("p", { class: "m", text: "Loading votes…" })]);
    root.appendChild(el("style", { text: CSS }));
    root.appendChild(card);

    function fail(msg) {
      card.textContent = "";
      card.setAttribute("aria-busy", "false");
      card.appendChild(el("p", { class: "m", role: "status", text: msg }));
      card.appendChild(footer());
    }
    if (!/^[A-Z]\d{6}$/.test(id)) return fail("RepReceipts: add a valid bioguide ID, like K000377.");
    if (!api) return fail("RepReceipts: set data-repreceipts-api to the API address.");

    fetch(api + "/v1/members/" + id + "/votes?limit=" + limit, { credentials: "omit", headers: { Accept: "application/json" } })
      .then(function (r) { if (!r.ok) throw new Error(r.status); return r.json(); })
      .then(function (j) {
        var m = j.data.member, votes = j.data.votes;
        var name = m.name || id;
        var title = m.chamber === "senate" ? "U.S. Senator" : m.chamber === "house" ? "U.S. Representative" : "Member of Congress";
        var place = m.state ? (m.chamber === "house" && m.district !== null ? m.state + "-" + (m.district === 0 ? "AL" : ("0" + m.district).slice(-2)) : m.state) : "";
        card.textContent = "";
        card.setAttribute("aria-busy", "false");
        card.setAttribute("aria-label", "Recent votes by " + name);
        var photo = host.getAttribute("data-repreceipts-photo") === "off" ? null : safeUrl(m.photoUrl);
        card.appendChild(el("div", { class: "h" }, [
          photo ? el("img", { src: photo, alt: "", loading: "lazy", referrerpolicy: "no-referrer", width: "40", height: "48" }) : null,
          el("div", {}, [el("h3", { class: "n", text: name }), el("p", { class: "s", text: title + (place ? " · " + place : "") })])
        ]));
        var list = el("ul", { "aria-label": "Votes on tracked bills" });
        votes.forEach(function (v) {
          var link = safeUrl(v.rollCallUrl);
          var t = el("p", { class: "t" });
          if (link) t.appendChild(el("a", { href: link, target: "_blank", rel: "noopener", text: v.bill.billNumber + " — " + v.bill.title }));
          else t.textContent = v.bill.billNumber + " — " + v.bill.title;
          list.appendChild(el("li", {}, [
            el("span", { class: "p " + v.position, "aria-label": "Voted: " + LABEL[v.position], text: MARK[v.position] + " " + LABEL[v.position] }),
            el("div", {}, [t, el("p", { class: "d", text: fmtDate(v.bill.voteDate) + " · " + v.bill.officialTally })])
          ]));
        });
        card.appendChild(list);
        card.appendChild(footer());
      })
      .catch(function () { fail("RepReceipts: votes could not be loaded right now."); });
  }

  function scan() {
    var nodes = document.querySelectorAll("[data-repreceipts-member]");
    for (var i = 0; i < nodes.length; i++) render(nodes[i]);
  }
  window.RepReceipts = { render: render, scan: scan };
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", scan);
  else scan();
})();
