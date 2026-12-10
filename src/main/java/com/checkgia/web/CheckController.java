package com.checkgia.web;

import com.checkgia.model.Check;
import com.checkgia.service.CheckService;
import com.checkgia.service.ExchangeRateService;
import com.checkgia.service.OcrService;
import com.checkgia.service.PriceCalculator;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

/**
 * Trang chinh + API.
 * Endpoint:
 *  GET  /            trang check gia
 *  GET  /lich-su     lich su (toi da 30 mon)
 *  POST /luu         luu 1 lan check (form)
 *  POST /xoa?id=     xoa 1 mon
 *  GET  /xuat-csv    xuat CSV mo duoc bang Excel
 *  GET  /api/ty-gia  ty gia hien tai
 *  POST /api/ty-gia/cap-nhat  cap nhat ty gia moi nhat (fallback ty gia da luu)
 *  POST /api/tinh    tinh toan (tra JSON: tong, gia von/may, nhan dinh, gia goi y)
 *  POST /api/ocr     upload anh -> doc gia nhap / phi buu chinh
 */
@Controller
public class CheckController {

    private final CheckService checkService;
    private final ExchangeRateService rates;
    private final OcrService ocr;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${app.upload-dir:./data/photos}")
    private String uploadDir;

    public CheckController(CheckService checkService, ExchangeRateService rates, OcrService ocr) {
        this.checkService = checkService;
        this.rates = rates;
        this.ocr = ocr;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    public String index(Model model) {
        Map<String, BigDecimal> r = rates.currentRates();
        model.addAttribute("rates", r);
        model.addAttribute("ratesDate", rates.lastRatesDate());
        model.addAttribute("history", checkService.listAll());
        return "index";
    }

    @GetMapping("/lich-su")
    public String history(Model model) {
        model.addAttribute("history", checkService.listAll());
        return "history";
    }

    /** Luu 1 lan check tu form trang chinh (gia tri da parse o client, server tinh lai). */
    @PostMapping("/luu")
    public String save(@RequestParam Map<String, String> p,
                       @RequestParam(value = "photo", required = false) MultipartFile photo) throws IOException {
        Check c = new Check();
        c.setProductName(p.getOrDefault("productName", "").trim());
        c.setKeywords(PriceCalculator.shortKeywords(c.getProductName()));
        c.setCurrency(p.getOrDefault("currency", "JPY"));
        c.setImportPrice(PriceCalculator.parseMoney(p.getOrDefault("importPrice", "0"), c.getCurrency()));
        c.setExchangeRate(PriceCalculator.parseRate(p.getOrDefault("rate", "0")));
        c.setShipPerKgVnd(PriceCalculator.parseMoney(p.getOrDefault("shipPerKg", "0"), "VND"));
        c.setWeightKg(PriceCalculator.parseWeight(p.getOrDefault("weightKg", "0")));
        int qty = 1;
        try {
            qty = Math.max(1, Integer.parseInt(p.getOrDefault("quantity", "1")));
        } catch (NumberFormatException ignored) {
        }
        c.setQuantity(qty);
        c.setPostalAmount(PriceCalculator.parseMoney(p.getOrDefault("postalAmount", "0"),
                p.getOrDefault("postalCurrency", "VND")));
        c.setPostalCurrency(p.getOrDefault("postalCurrency", "VND"));
        c.setPostalMode("PER_UNIT".equals(p.get("postalMode")) ? "PER_UNIT" : "PER_LOT");
        c.setServiceTaxPct(PriceCalculator.parseWeight(p.getOrDefault("serviceTaxPct", "0")));
        c.setOtherFeeVnd(PriceCalculator.parseMoney(p.getOrDefault("otherFee", "0"), "VND"));
        c.setMarketPricesCsv(p.getOrDefault("marketPrices", ""));

        BigDecimal postalRate = "VND".equals(c.getPostalCurrency())
                ? BigDecimal.ONE : c.getExchangeRate();
        PriceCalculator.CostResult r = PriceCalculator.calc(new PriceCalculator.CostInput(
                c.getImportPrice(), c.getCurrency(), c.getExchangeRate(),
                c.getShipPerKgVnd(), c.getWeightKg(), qty,
                c.getPostalAmount(), c.getPostalCurrency(), postalRate,
                "PER_UNIT".equals(c.getPostalMode())
                        ? PriceCalculator.PostalMode.PER_UNIT : PriceCalculator.PostalMode.PER_LOT,
                c.getServiceTaxPct(), c.getOtherFeeVnd()));
        c.setTotalCostVnd(r.totalCostVnd());
        c.setCostPerUnitVnd(r.costPerUnitVnd());

        List<BigDecimal> markets = parseMarketPrices(c.getMarketPricesCsv());
        BigDecimal median = PriceCalculator.median(markets);
        c.setMarketMedianVnd(median);
        c.setVerdict(PriceCalculator.verdict(r.costPerUnitVnd(), median));
        c.setSuggestedPriceVnd(PriceCalculator.suggestedPrice(r.costPerUnitVnd(), median));

        if (photo != null && !photo.isEmpty()) {
            c.setPhotoPath(storePhoto(photo));
        }
        c.setCreatedAt(LocalDateTime.now());
        checkService.save(c);
        return "redirect:/lich-su";
    }

    @PostMapping("/xoa")
    public String delete(@RequestParam Long id) {
        checkService.delete(id);
        return "redirect:/lich-su";
    }

    @GetMapping("/xuat-csv")
    @ResponseBody
    public ResponseEntity<String> exportCsv() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=lich-su-check-gia.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(checkService.exportCsv());
    }

    @GetMapping("/api/ty-gia")
    @ResponseBody
    public Map<String, Object> getRates() {
        Map<String, Object> out = new HashMap<>();
        out.put("rates", rates.currentRates());
        out.put("date", rates.lastRatesDate());
        return out;
    }

    @PostMapping("/api/ty-gia/cap-nhat")
    @ResponseBody
    public Map<String, Object> refreshRates() {
        boolean ok = rates.refreshRates();
        Map<String, Object> out = new HashMap<>();
        out.put("ok", ok);
        out.put("rates", rates.currentRates());
        out.put("date", rates.lastRatesDate());
        out.put("message", ok ? "Da cap nhat ty gia moi nhat."
                : "Khong co mang / API loi — dang dung ty gia da luu gan nhat.");
        return out;
    }

    /** Tinh toan phia server (client gui so da nhap, server tra ket qua chuan). */
    @PostMapping("/api/tinh")
    @ResponseBody
    public Map<String, Object> calculate(@RequestBody Map<String, Object> body) {
        String currency = str(body, "currency", "JPY");
        BigDecimal importPrice = PriceCalculator.parseMoney(str(body, "importPrice", "0"), currency);
        BigDecimal rate = PriceCalculator.parseRate(str(body, "rate", "0"));
        BigDecimal ship = PriceCalculator.parseMoney(str(body, "shipPerKg", "0"), "VND");
        BigDecimal weight = PriceCalculator.parseWeight(str(body, "weightKg", "0"));
        int qty = Math.max(1, intVal(body, "quantity", 1));
        String postalCurrency = str(body, "postalCurrency", "VND");
        BigDecimal postalAmount = PriceCalculator.parseMoney(str(body, "postalAmount", "0"), postalCurrency);
        BigDecimal postalRate = "VND".equals(postalCurrency) ? BigDecimal.ONE : rate;
        PriceCalculator.PostalMode mode = "PER_UNIT".equals(str(body, "postalMode", "PER_LOT"))
                ? PriceCalculator.PostalMode.PER_UNIT : PriceCalculator.PostalMode.PER_LOT;
        BigDecimal tax = PriceCalculator.parseWeight(str(body, "serviceTaxPct", "0"));
        BigDecimal other = PriceCalculator.parseMoney(str(body, "otherFee", "0"), "VND");

        PriceCalculator.CostResult r = PriceCalculator.calc(new PriceCalculator.CostInput(
                importPrice, currency, rate, ship, weight, qty,
                postalAmount, postalCurrency, postalRate, mode, tax, other));
        List<BigDecimal> markets = parseMarketPrices(str(body, "marketPrices", ""));
        BigDecimal median = PriceCalculator.median(markets);

        Map<String, Object> out = new HashMap<>();
        out.put("importVndPerUnit", r.importVndPerUnit());
        out.put("shipVndPerUnit", r.shipVndPerUnit());
        out.put("postalVndTotal", r.postalVndTotal());
        out.put("totalCostVnd", r.totalCostVnd());
        out.put("costPerUnitVnd", r.costPerUnitVnd());
        out.put("marketMedianVnd", median);
        out.put("verdict", PriceCalculator.verdict(r.costPerUnitVnd(), median));
        out.put("suggestedPriceVnd", PriceCalculator.suggestedPrice(r.costPerUnitVnd(), median));
        out.put("warnShip", PriceCalculator.looksLikeMissingZeros(ship));
        out.put("warnPostal", PriceCalculator.looksLikeMissingZeros(
                "VND".equals(postalCurrency) ? postalAmount : BigDecimal.ZERO));
        out.put("shortKeywords", PriceCalculator.shortKeywords(str(body, "productName", "")));
        return out;
    }

    /** Upload anh -> OCR doc gia nhap / phi buu chinh (chi dien khi anh ghi ro gia). */
    @PostMapping("/api/ocr")
    @ResponseBody
    public Map<String, Object> ocr(@RequestParam(value = "photo", required = false) MultipartFile photo) throws IOException {
        Map<String, Object> out = new HashMap<>();
        if (photo == null || photo.isEmpty()) {
            out.put("ok", false);
            out.put("message", "Chua chon anh.");
            return out;
        }
        File tmp = File.createTempFile("upload-", "-" + photo.getOriginalFilename());
        photo.transferTo(tmp);
        try {
            OcrService.OcrResult r = ocr.readPrices(tmp);
            out.put("ok", r.status() == OcrService.Status.OK);
            out.put("status", r.status().name());
            out.put("message", r.message());
            out.put("rawText", r.rawText());
            out.put("importPrice", r.importPrice());
            out.put("shippingAmount", r.shippingAmount());
            out.put("currency", r.currency());
            return out;
        } finally {
            tmp.delete();
        }
    }

    private String storePhoto(MultipartFile photo) throws IOException {
        Path dir = Paths.get(uploadDir);
        Files.createDirectories(dir);
        String name = UUID.randomUUID() + "-" + photo.getOriginalFilename().replaceAll("[^A-Za-z0-9._-]", "_");
        Files.copy(photo.getInputStream(), dir.resolve(name));
        return "/photos/" + name;
    }

    static List<BigDecimal> parseMarketPrices(String csv) {
        List<BigDecimal> out = new ArrayList<>();
        if (csv == null || csv.isBlank()) {
            return out;
        }
        for (String part : csv.split("[,;\\s]+")) {
            try {
                BigDecimal v = new BigDecimal(part.replaceAll("[^0-9.]", ""));
                if (v.compareTo(BigDecimal.ZERO) > 0) {
                    out.add(v);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    private static String str(Map<String, Object> body, String key, String def) {
        Object v = body.get(key);
        return v == null ? def : String.valueOf(v);
    }

    private static int intVal(Map<String, Object> body, String key, int def) {
        try {
            return Integer.parseInt(str(body, key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
