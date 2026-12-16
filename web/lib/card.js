// Draws the 1080x1080 share card onto a 2D canvas context. No party labels or party colors.
import { wrapText, overallMatchPercent, chamberLabel, shortTitleName } from "./core.js";

export const CARD_SIZE = 1080;

const C = {
  bg: "#111214",
  panel: "#191B1F",
  rule: "#383C44",
  ink: "#F3EFE6",
  muted: "#B5B0A6",
  accent: "#F07B52",
  match: "#5BB2C6",
  split: "#DDAE44",
};
const SANS = 'system-ui, -apple-system, "Segoe UI", Roboto, Helvetica, Arial, sans-serif';
const SERIF = 'Georgia, "Times New Roman", serif';

function font(ctx, weight, size, family = SANS) {
  ctx.font = `${weight} ${size}px ${family}`;
}

function roundRect(ctx, x, y, w, h, r) {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.arcTo(x + w, y, x + w, y + h, r);
  ctx.arcTo(x + w, y + h, x, y + h, r);
  ctx.arcTo(x, y + h, x, y, r);
  ctx.arcTo(x, y, x + w, y, r);
  ctx.closePath();
}

/**
 * @param ctx CanvasRenderingContext2D sized CARD_SIZE x CARD_SIZE
 * @param model { tag, stateName, votedCount, results, spotlight }
 */
export function drawScorecard(ctx, { tag, stateName, votedCount, results, spotlight }) {
  const S = CARD_SIZE;
  const measure = (t) => ctx.measureText(t).width;
  ctx.textBaseline = "alphabetic";
  ctx.fillStyle = C.bg;
  ctx.fillRect(0, 0, S, S);

  // Masthead
  ctx.textAlign = "left";
  ctx.fillStyle = C.ink;
  font(ctx, 700, 64, SERIF);
  ctx.fillText("RepReceipts", 76, 128);
  ctx.fillStyle = C.muted;
  font(ctx, 500, 30);
  ctx.fillText("Vote blind. Check the receipts.", 76, 172);

  ctx.textAlign = "right";
  ctx.fillStyle = C.accent;
  font(ctx, 700, 30);
  ctx.fillText(tag, S - 76, 124);
  ctx.fillStyle = C.muted;
  font(ctx, 500, 24);
  ctx.fillText(`${String(stateName).toUpperCase()} · ${votedCount} BILLS`, S - 76, 166);

  // Hero
  const overall = overallMatchPercent(results);
  roundRect(ctx, 60, 214, S - 120, 200, 28);
  ctx.fillStyle = C.panel;
  ctx.fill();
  ctx.textAlign = "left";
  ctx.fillStyle = C.accent;
  font(ctx, 700, 24);
  ctx.fillText("BLIND BALLOT MATCH", 104, 270);
  ctx.fillStyle = C.ink;
  font(ctx, 600, 38);
  ctx.fillText("How often my members", 104, 322);
  ctx.fillText("voted with me", 104, 368);
  ctx.textAlign = "right";
  font(ctx, 800, 132);
  ctx.fillText(overall !== null ? `${overall}%` : "—", S - 104, 372);

  // Member rows
  let y = 452;
  const shown = results.slice(0, 3);
  for (const r of shown) {
    roundRect(ctx, 60, y, S - 120, 104, 22);
    ctx.fillStyle = C.panel;
    ctx.fill();
    ctx.textAlign = "left";
    ctx.fillStyle = C.ink;
    font(ctx, 700, 32);
    ctx.fillText(wrapText(r.member.name, 640, measure, 1)[0], 96, y + 46);
    ctx.fillStyle = C.muted;
    font(ctx, 500, 24);
    const sub = r.percent !== null ? `${chamberLabel(r.member)} · ${r.matched} match / ${r.mismatched} split` : `${chamberLabel(r.member)} · No recorded vote on these bills`;
    ctx.fillText(wrapText(sub, 680, measure, 1)[0], 96, y + 80);
    ctx.textAlign = "right";
    ctx.fillStyle = r.percent === null ? C.muted : C.ink;
    font(ctx, 800, 52);
    ctx.fillText(r.percent !== null ? `${r.percent}%` : "—", S - 96, y + 70);
    y += 120;
  }

  // Spotlight
  const top = Math.max(y + 8, 812);
  ctx.strokeStyle = C.rule;
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(76, top);
  ctx.lineTo(S - 76, top);
  ctx.stroke();
  ctx.textAlign = "left";
  font(ctx, 700, 24);
  if (spotlight) {
    const c = spotlight.comparison;
    ctx.fillStyle = C.split;
    ctx.fillText(c.isHighPriority ? "BIGGEST SPLIT · 2X PRIORITY" : "BIGGEST SPLIT", 76, top + 44);
    ctx.fillStyle = C.ink;
    font(ctx, 500, 28);
    const line = `${c.bill.billNumber}: I voted ${c.userChoice}, ${shortTitleName(spotlight.member)} voted ${c.repPosition}`;
    wrapText(line, S - 152, measure, 2).forEach((l, i) => ctx.fillText(l, 76, top + 86 + i * 36));
  } else {
    ctx.fillStyle = C.match;
    ctx.fillText("FULL MATCH ON SCORED BILLS", 76, top + 44);
    ctx.fillStyle = C.ink;
    font(ctx, 500, 28);
    ctx.fillText("Keep voting on more bills to deepen your receipt.", 76, top + 86);
  }

  // Footer
  ctx.fillStyle = C.muted;
  font(ctx, 500, 22);
  ctx.textAlign = "left";
  ctx.fillText("Free · No login · Votes stay on device", 76, 1028);
  ctx.textAlign = "right";
  ctx.fillText("Made by BY5 · by5.app", S - 76, 1028);
}
