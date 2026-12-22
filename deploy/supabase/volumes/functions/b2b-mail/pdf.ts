// deno-lint-ignore-file
import { PDFDocument, StandardFonts, rgb } from "npm:pdf-lib@1.17.1";

const HUB = "saharahomestay.dhr@gmail.com";
const MON = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
const asc = (s: unknown) => String(s == null ? "" : s).replace(/[–—]/g, "-").replace(/[·•]/g, "|").replace(/[^\x20-\x7E]/g, "");
const R = (n: unknown) => "Rs. " + Math.round(Number(n || 0)).toLocaleString("en-IN");
const dt = (s: unknown) => {
  if (!s) return "-";
  const m = String(s).match(/^(\d{4})-(\d{2})-(\d{2})/);
  return m ? `${m[3]} ${MON[Number(m[2]) - 1]} ${m[1]}` : asc(s);
};

const GREEN = rgb(14 / 255, 98 / 255, 94 / 255), GREY = rgb(0.43, 0.46, 0.47), INK = rgb(0.12, 0.12, 0.12), LINE = rgb(0.82, 0.84, 0.84), WHITE = rgb(1, 1, 1), SOFT = rgb(0.965, 0.972, 0.968);

export async function buildPdf(l: any, items: any[], kind: "quote" | "invoice" | "receipt"): Promise<Uint8Array> {
  const doc = await PDFDocument.create();
  const F = await doc.embedFont(StandardFonts.Helvetica), B = await doc.embedFont(StandardFonts.HelveticaBold);
  const W = 595.28, H = 841.89, M = 40;
  let page = doc.addPage([W, H]);
  const title = { quote: "QUOTATION", invoice: "INVOICE", receipt: "PAYMENT RECEIPT" }[kind];

  const text = (t: string, x: number, y: number, o: any = {}) => {
    const font = o.bold ? B : F, size = o.size || 10, s = asc(t);
    const w = font.widthOfTextAtSize(s, size);
    page.drawText(s, { x: o.right ? x - w : x, y: H - y, size, font, color: o.color || INK });
  };
  const wrap = (t: string, font: any, size: number, maxW: number) => {
    const out: string[] = []; let cur = "";
    for (const w of asc(t).split(/\s+/).filter(Boolean)) {
      const tryS = cur ? cur + " " + w : w;
      if (font.widthOfTextAtSize(tryS, size) <= maxW) cur = tryS; else { if (cur) out.push(cur); cur = w; }
    }
    if (cur) out.push(cur);
    return out.length ? out : [""];
  };
  const rect = (x: number, y: number, w: number, h: number, color: any) => page.drawRectangle({ x, y: H - y - h, width: w, height: h, color });
  const hline = (y: number, x1 = M, x2 = W - M) => page.drawLine({ start: { x: x1, y: H - y }, end: { x: x2, y: H - y }, thickness: 0.6, color: LINE });

  const header = () => {
    rect(0, 0, W, 78, GREEN);
    text("Sahara Homestay PG", M, 40, { size: 20, bold: true, color: WHITE });
    text("Dharuhera, Haryana  |  " + HUB, M, 58, { size: 10, color: WHITE });
    text(title, W - M, 40, { size: 15, bold: true, color: WHITE, right: true });
  };
  const footer = (p: any) => {
    const keep = page; page = p;
    hline(H - 50); text("Sahara Homestay PG, Dharuhera  |  " + HUB, M, H - 36, { size: 8.5, color: GREY });
    text("This is a computer generated document.", W - M, H - 36, { size: 8.5, color: GREY, right: true });
    page = keep;
  };
  header();

  const no = kind === "quote" ? (l.quote_no || "Q-" + l.lead_no) : kind === "invoice" ? l.bill_no : (l.bill_no ? "RCT-" + l.bill_no : "RCT-" + l.lead_no);
  const date = kind === "quote" ? (l.quote_date || new Date().toISOString().slice(0, 10)) : kind === "invoice" ? l.bill_date : l.paid_date;
  text("Billed to", M, 108, { bold: true });
  const who = [l.company, l.contact_name, l.phone, l.email].filter(Boolean);
  who.forEach((t, i) => text(t, M, 124 + i * 14, { bold: i === 0 }));
  const meta: string[][] = [["No.", asc(no)], ["Date", dt(date)], ["Ref", asc(l.lead_no)]];
  if (kind !== "receipt" && l.stay_months) meta.push(["Stay", l.stay_months + " month(s)"]);
  meta.forEach((m, i) => { text(m[0], W - M - 150, 108 + i * 14, { color: GREY }); text(m[1], W - M, 108 + i * 14, { right: true }); });
  let y = 124 + Math.max(who.length, meta.length) * 14 + 16;

  const cols = (xs: number[], ws: number[], vals: string[], aligns: string[], yy: number, o: any = {}) => vals.forEach((v, i) => text(v, aligns[i] === "r" ? xs[i] + ws[i] - 7 : xs[i] + 7, yy, { ...o, right: aligns[i] === "r" }));

  if (kind === "receipt") {
    const rows = [["Amount received", R(l.paid_amount)], ["Received on", dt(l.paid_date)], ["Payment mode", asc(l.pay_mode || "-")], ["Reference", asc(l.pay_ref || "-")], ["Against bill", asc(l.bill_no || "-")], ["Bill amount", l.bill_amount != null ? R(l.bill_amount) : "-"]];
    rect(M, y, W - 2 * M, 24, GREEN); text("Details", M + 8, y + 16, { bold: true, color: WHITE }); y += 24;
    for (const r of rows) { hline(y + 24); text(r[0], M + 8, y + 16, { bold: true }); text(r[1], M + 158, y + 16); y += 24; }
    hline(y - 24 * rows.length); y += 30;
    text("Received with thanks: " + R(l.paid_amount), M, y, { size: 12, bold: true, color: GREEN });
  } else {
    const xs = [M, M + 26, M + 201, M + 241, M + 331, M + 411], ws = [26, 175, 40, 90, 80, 104], al = ["l", "l", "r", "l", "r", "r"];
    const tHead = () => { rect(M, y, W - 2 * M, 24, GREEN); cols(xs, ws, ["#", "Room type", "Qty", "Unit", "Rate", "Amount"], al, y + 16, { bold: true, color: WHITE }); y += 24; };
    tHead();
    const need = items.filter((i) => i.needed);
    let n = 0;
    for (const it of need) {
      n++;
      const rl = wrap(it.facility, F, 10, ws[1] - 14), ul = wrap(it.unit || "", F, 10, ws[3] - 14);
      const inc = (it.includes || []).length ? wrap("Includes: " + it.includes.join(", "), F, 8.5, W - 2 * M - 31) : [];
      const h1 = Math.max(rl.length, ul.length) * 13 + 14, h2 = inc.length ? inc.length * 11 + 10 : 0;
      if (y + h1 + h2 > H - 80) { footer(page); page = doc.addPage([W, H]); header(); y = 100; tHead(); }
      cols(xs, ws, [String(n), "", Number(it.qty || 0).toLocaleString("en-IN"), "", R(it.rate), R(it.amount)], al, y + 17);
      rl.forEach((s, k) => text(s, xs[1] + 7, y + 17 + k * 13)); ul.forEach((s, k) => text(s, xs[3] + 7, y + 17 + k * 13));
      y += h1; hline(y);
      if (h2) { rect(M, y, W - 2 * M, h2, SOFT); inc.forEach((s, k) => text(s, M + 24, y + 14 + k * 11, { size: 8.5, color: GREY })); y += h2; hline(y); }
    }
    y += 16;
    const sub = need.reduce((a, i) => a + Number(i.amount || 0), 0);
    const tot: [string, string, boolean?][] = [["Sub-total", R(sub)]];
    if (Number(l.quote_discount) > 0) tot.push(["Discount", "- " + R(l.quote_discount)]);
    tot.push(["Quoted total", R(l.quote_total), kind === "quote"]);
    if (kind === "invoice") {
      if (l.neg_amount != null && Number(l.neg_amount) !== Number(l.quote_total)) tot.push(["Agreed (negotiated) amount", R(l.neg_amount)]);
      tot.push(["Invoice amount", R(l.bill_amount), true]);
      if (Number(l.advance) > 0) tot.push(["Advance received at booking", R(l.advance)]);
    }
    if (y + tot.length * 22 > H - 80) { footer(page); page = doc.addPage([W, H]); header(); y = 100; }
    for (const [a, b, hi] of tot) { text(a, W - M - 270, y + 4, { bold: true, size: hi ? 12 : 10.5, color: hi ? GREEN : INK }); text(b, W - M, y + 4, { right: true, bold: !!hi, size: hi ? 12 : 10.5, color: hi ? GREEN : INK }); y += 22; }
    if (kind === "quote" && l.check_in) text("Proposed check-in: " + dt(l.check_in), M, y + 10, { size: 9.5, color: GREY });
  }
  doc.getPages().forEach((p) => footer(p));
  return await doc.save();
}
