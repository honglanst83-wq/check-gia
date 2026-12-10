// app.js — logic phia client, giong het logic server (PriceCalculator.java).
// Luu nhap + ty gia chinh tay vao localStorage de chuyen app/camera roi quay
// lai khong mat du lieu; nut "Lam mon moi" KHONG xoa ty gia da nho.
(function () {
  "use strict";
  const $ = (id) => document.getElementById(id);
  const DRAFT_KEY = "checkgia.draft.v1";
  const RATE_KEY = "checkgia.manualRates.v1";
  const FIELDS = ["productName", "currency", "importPrice", "rate", "serviceTaxPct",
    "shipPerKg", "weightKg", "quantity", "postalAmount", "postalCurrency", "postalMode",
    "otherFee", "marketPrices"];

  function hasDecimals(cur) { return cur === "USD" || cur === "CNY"; }

  // Doc so tien: USD/CNY giu 2 so le sau dau cham/phay cuoi cung.
  function parseMoney(raw, currency) {
    if (raw == null) return 0;
    let s = String(raw).trim().replace(/[\s ₫¥$€£]/g, "").replace(/VND|JPY/gi, "");
    if (!s) return 0;
    if (hasDecimals(currency)) {
      const lastSep = Math.max(s.lastIndexOf("."), s.lastIndexOf(","));
      if (lastSep >= 0) {
        const after = s.slice(lastSep + 1);
        const before = s.slice(0, lastSep);
        if (/^\d{1,2}$/.test(after) && /^[0-9.,]+$/.test(before)) {
          return parseFloat(before.replace(/[.,]/g, "") + "." + after) || 0;
        }
      }
    }
    const digits = s.replace(/[.,]/g, "");
    return /^\d+$/.test(digits) ? parseFloat(digits) : 0;
  }

  // Doc ty gia: quy tac dau phan cach CUOI CUNG (giong server).
  // Phan sau dau phan cach co dung 3 chu so -> hang nghin ("1.000" -> 1000);
  // 1-2 chu so -> thap phan ("161,5" -> 161.5, "25935.8" -> 25935.8).
  function parseRate(raw) {
    if (raw == null) return 0;
    const s = String(raw).trim().replace(/\s/g, "");
    if (!s) return 0;
    const lastDot = s.lastIndexOf(".");
    const lastComma = s.lastIndexOf(",");
    const lastSep = Math.max(lastDot, lastComma);
    let digits;
    if (lastSep >= 0 && s.length - lastSep - 1 === 3 && /^\d{3}$/.test(s.slice(lastSep + 1))) {
      digits = s.replace(/[.,]/g, "");
    } else if (lastSep >= 0) {
      digits = s.slice(0, lastSep).replace(/[.,]/g, "") + "." + s.slice(lastSep + 1);
    } else {
      digits = s;
    }
    const n = parseFloat(digits);
    return isNaN(n) ? 0 : n;
  }

  // Doc so kg: chap nhan ca dau phay va dau cham lam thap phan.
  function parseWeight(raw) {
    if (raw == null) return 0;
    const n = parseFloat(String(raw).trim().replace(/\s/g, "").replace(",", "."));
    return isNaN(n) ? 0 : n;
  }

  function fmtVnd(n) {
    return Math.round(n).toString().replace(/\B(?=(\d{3})+(?!\d))/g, ".");
  }

  function median(arr) {
    const a = arr.filter((v) => v > 0).sort((x, y) => x - y);
    if (!a.length) return 0;
    const m = Math.floor(a.length / 2);
    return a.length % 2 ? a[m] : Math.round((a[m - 1] + a[m]) / 2);
  }

  function shortKeywords(name) {
    if (!name) return "";
    const w = name.trim().split(/\s+/);
    let take = Math.min(w.length, 3);
    if (take === 3 && /^(i[3579]|ryzen|core|\d+GB|\d+TB|\d+inch|\d+\.\d+)/i.test(w[2])) take = 2;
    return w.slice(0, take).join(" ");
  }

  function collect() {
    return {
      productName: $("productName").value.trim(),
      currency: $("currency").value,
      importPrice: $("importPrice").value,
      rate: $("rate").value,
      serviceTaxPct: $("serviceTaxPct").value,
      shipPerKg: $("shipPerKg").value,
      weightKg: $("weightKg").value,
      quantity: $("quantity").value,
      postalAmount: $("postalAmount").value,
      postalCurrency: $("postalCurrency").value,
      postalMode: $("postalMode").value,
      otherFee: $("otherFee").value,
      marketPrices: $("marketPrices").value,
    };
  }

  function calcLocal(d) {
    const rate = parseRate(d.rate);
    const importVnd = parseMoney(d.importPrice, d.currency) * rate * (1 + parseWeight(d.serviceTaxPct) / 100);
    const ship = parseMoney(d.shipPerKg, "VND") * parseWeight(d.weightKg);
    const qty = Math.max(1, parseInt(d.quantity, 10) || 1);
    const postalRate = d.postalCurrency === "VND" ? 1 : rate;
    const postalOne = parseMoney(d.postalAmount, d.postalCurrency) * postalRate;
    const postalTotal = d.postalMode === "PER_LOT" ? postalOne : postalOne * qty;
    const other = parseMoney(d.otherFee, "VND");
    const total = (importVnd + ship) * qty + postalTotal + other;
    const perUnit = total / qty;
    const markets = (d.marketPrices || "").split(/[,;\s]+/).map((s) => parseMoney(s, "VND")).filter((v) => v > 0);
    const med = median(markets);
    let verdict = "Chưa đủ giá thị trường để nhận định";
    if (med > 0 && perUnit > 0) {
      verdict = med / perUnit >= 1.15 ? "✅ Giá nhập tốt" : med > perUnit ? "⚠️ Lãi mỏng" : "⛔ Rủi ro / có thể lỗ";
    }
    const suggested = med > 0 ? med : perUnit * 1.2;
    return { importVnd, ship, postalTotal, total, perUnit, med, verdict, suggested: Math.round(suggested / 50000) * 50000 };
  }

  function render() {
    const d = collect();
    const r = calcLocal(d);
    const el = $("result");
    el.style.display = "block";
    el.innerHTML =
      "Giá nhập quy đổi: <b>" + fmtVnd(r.importVnd) + "đ/máy</b><br>" +
      "Phí ship: <b>" + fmtVnd(r.ship) + "đ/máy</b> · Phí bưu chính: <b>" + fmtVnd(r.postalTotal) + "đ</b><br>" +
      "Tổng chi phí: <b>" + fmtVnd(r.total) + "đ</b> · Giá vốn/máy: <b>" + fmtVnd(r.perUnit) + "đ</b>";
    $("warnShip").style.display = (parseMoney(d.shipPerKg, "VND") >= 1 && parseMoney(d.shipPerKg, "VND") <= 999) ? "block" : "none";
    const postalVnd = d.postalCurrency === "VND" ? parseMoney(d.postalAmount, "VND") : 0;
    $("warnPostal").style.display = (postalVnd >= 1 && postalVnd <= 999) ? "block" : "none";
    const v = $("verdict");
    v.textContent = r.verdict + (r.med > 0 ? " · Trung vị thị trường: " + fmtVnd(r.med) + "đ · Giá bán gợi ý: " + fmtVnd(r.suggested) + "đ" : "");
    updateLinks(d);
    saveDraft();
  }

  function updateLinks(d) {
    const name = d.productName;
    const box = $("searchLinks");
    const shortBox = $("shortLinks");
    if (!name) { box.innerHTML = ""; shortBox.innerHTML = ""; return; }
    const q = encodeURIComponent(name);
    box.innerHTML =
      '<a target="_blank" href="https://chotot.com/mua-ban?q=' + q + '">Chợ Tốt</a>' +
      '<a target="_blank" href="https://www.facebook.com/marketplace/search/?query=' + q + '">Facebook Marketplace</a>' +
      '<a target="_blank" href="https://shopee.vn/search?keyword=' + q + '">Shopee</a>' +
      '<a target="_blank" href="https://www.google.com/search?q=' + q + '">Google</a>';
    const short = shortKeywords(name);
    shortBox.innerHTML = short && short !== name
      ? '<span class="muted">Tìm từ khóa rút gọn:</span> ' +
        '<a target="_blank" href="https://chotot.com/mua-ban?q=' + encodeURIComponent(short) + '">Chợ Tốt: ' + short + '</a>' +
        '<a target="_blank" href="https://www.facebook.com/marketplace/search/?query=' + encodeURIComponent(short) + '">Facebook: ' + short + '</a>'
      : "";
  }

  // --- Luu nhap vao localStorage ---
  function saveDraft() {
    try { localStorage.setItem(DRAFT_KEY, JSON.stringify(collect())); } catch (e) { /* bo qua */ }
  }
  function loadDraft() {
    try {
      const raw = localStorage.getItem(DRAFT_KEY);
      if (!raw) return;
      const d = JSON.parse(raw);
      FIELDS.forEach((f) => { if (d[f] != null && $(f)) $(f).value = d[f]; });
    } catch (e) { /* bo qua */ }
  }
  function loadManualRates() {
    try {
      const raw = localStorage.getItem(RATE_KEY);
      if (!raw) return;
      const m = JSON.parse(raw);
      const cur = $("currency").value;
      if (m[cur]) $("rate").value = m[cur];
    } catch (e) { /* bo qua */ }
  }
  function saveManualRate() {
    try {
      const m = JSON.parse(localStorage.getItem(RATE_KEY) || "{}");
      m[$("currency").value] = $("rate").value;
      localStorage.setItem(RATE_KEY, JSON.stringify(m));
    } catch (e) { /* bo qua */ }
  }

  // --- Su kien ---
  FIELDS.forEach((f) => {
    const el = $(f);
    if (el) el.addEventListener("input", () => { render(); });
  });
  $("currency").addEventListener("change", () => {
    // Doi tien te: nap ty gia mac dinh cua tien te do (uu tien ty gia chinh tay da nho).
    const rates = window.INIT_RATES || {};
    const cur = $("currency").value;
    let saved = null;
    try { saved = (JSON.parse(localStorage.getItem(RATE_KEY) || "{}"))[cur]; } catch (e) {}
    $("rate").value = saved || rates[cur] || rates["JPY"] || "";
    render();
  });
  $("rate").addEventListener("change", saveManualRate);

  $("btnCalc").addEventListener("click", async () => {
    render();
    try {
      const res = await fetch("/api/tinh", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify(collect()),
      });
      const j = await res.json();
      const el = $("result");
      el.innerHTML += "<br><small class=\"muted\">Server xác nhận: tổng " + fmtVnd(j.totalCostVnd) +
        "đ · vốn/máy " + fmtVnd(j.costPerUnitVnd) + "đ · " + j.verdict + "</small>";
    } catch (e) { /* tinh local da du dung */ }
  });

  $("btnReset").addEventListener("click", () => {
    // Lam mon moi: xoa cac o nhap NHUNG GIU ty gia chinh tay da nho.
    const savedRates = localStorage.getItem(RATE_KEY);
    const draft = { currency: $("currency").value };
    localStorage.removeItem(DRAFT_KEY);
    document.getElementById("checkForm").reset();
    if (savedRates) localStorage.setItem(RATE_KEY, savedRates);
    $("currency").value = draft.currency;
    loadManualRates();
    $("result").style.display = "none";
    $("verdict").textContent = "";
    updateLinks(collect());
  });

  $("btnRefreshRates").addEventListener("click", async () => {
    $("rateMsg").textContent = "Đang cập nhật...";
    try {
      const res = await fetch("/api/ty-gia/cap-nhat", { method: "POST" });
      const j = await res.json();
      if (j.rates) {
        window.INIT_RATES = j.rates;
        const cur = $("currency").value;
        $("rate").value = j.rates[cur] || $("rate").value;
        $("ratesText").textContent = "JPY " + j.rates.JPY + " · USD " + j.rates.USD + " · CNY " + j.rates.CNY + " · KRW " + j.rates.KRW;
      }
      $("rateMsg").textContent = j.message || "";
      render();
    } catch (e) {
      $("rateMsg").textContent = "Không có mạng — đang dùng tỷ giá đã lưu.";
    }
  });

  $("photo").addEventListener("change", (e) => {
    const f = e.target.files[0];
    if (!f) return;
    const img = $("photoPreview");
    img.src = URL.createObjectURL(f);
    img.style.display = "block";
  });

  $("btnOcr").addEventListener("click", async () => {
    const f = $("photo").files[0];
    if (!f) { $("ocrMsg").textContent = "Hãy chụp hoặc chọn ảnh trước."; return; }
    $("ocrMsg").textContent = "Đang đọc ảnh...";
    const fd = new FormData();
    fd.append("photo", f);
    try {
      const res = await fetch("/api/ocr", { method: "POST", body: fd });
      const j = await res.json();
      $("ocrMsg").textContent = j.message || "";
      if (j.ok) {
        if (j.importPrice) { $("importPrice").value = j.importPrice; }
        if (j.currency) { $("currency").value = j.currency; $("currency").dispatchEvent(new Event("change")); }
        if (j.shippingAmount) {
          $("postalAmount").value = j.shippingAmount;
          $("postalCurrency").value = j.currency || "JPY";
        }
        render();
      }
    } catch (e) {
      $("ocrMsg").textContent = "Đọc ảnh thất bại — vui lòng nhập tay.";
    }
  });

  $("btnCopy").addEventListener("click", async () => {
    const d = collect();
    const r = calcLocal(d);
    const text = (d.productName || "Sản phẩm") + "\nGiá nhập: " + d.importPrice + " " + d.currency +
      "\nTổng chi phí: " + fmtVnd(r.total) + "đ · Vốn/máy: " + fmtVnd(r.perUnit) + "đ\n" + r.verdict +
      (r.med > 0 ? "\nTrung vị thị trường: " + fmtVnd(r.med) + "đ · Giá bán gợi ý: " + fmtVnd(r.suggested) + "đ" : "");
    try { await navigator.clipboard.writeText(text); $("btnCopy").textContent = "✅ Đã sao chép"; }
    catch (e) { alert(text); }
    setTimeout(() => { $("btnCopy").textContent = "📋 Sao chép kết quả"; }, 2000);
  });

  // Khoi dong: khoi phuc nhap + ty gia chinh tay.
  loadDraft();
  loadManualRates();
  render();
})();
