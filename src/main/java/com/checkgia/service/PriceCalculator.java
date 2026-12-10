package com.checkgia.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Logic tinh toan gia von — ke thua toan bo phan sua o ban link tinh.
 *
 * Quy tac da sua (theo danh sach loi cua Olivia):
 *  1. USD/CNY giu 2 chu so thap phan: 49.99 khong thanh 4999.
 *  2. parseRate(): dau phay la thap phan, dau cham luon la hang nghin
 *     ("1.000" -> 1000, "161,5" -> 161.5).
 *  3. parseWeight(): chi nhan so thap phan cho so kg ("1,5" hoac "1.5" -> 1.5).
 *  4. Phi buu chinh co the tinh cho ca lo (khong nhan qty) hoac tung may.
 *  5. Canh bao vang khi nhap VND 1-999 (nghi thieu 3 so 0).
 *  6. Phi dich vu / thue % nhan truc tiep tren gia nhap truoc khi cong cuoc.
 */
public final class PriceCalculator {

    private PriceCalculator() {
    }

    /** Tien te co 2 chu so thap phan (xu/le). */
    public static boolean hasDecimals(String currency) {
        return "USD".equalsIgnoreCase(currency) || "CNY".equalsIgnoreCase(currency);
    }

    /**
     * Doc so tien nguoi dung go. Voi tien te co thap phan: giu 2 chu so sau
     * dau cham/phay CUOI CUNG neu phan sau do co 1-2 chu so, phan truoc la
     * so nguyen (vd "49.99" -> 49.99, "1,299.99" -> 1299.99).
     * Voi VND/JPY/KRW: xoa sach dau cham/phay ngan cach hang nghin.
     */
    public static BigDecimal parseMoney(String raw, String currency) {
        if (raw == null) {
            return BigDecimal.ZERO;
        }
        String s = raw.trim().replaceAll("[\\s ₫¥$€£]", "").replace("VND", "").replace("JPY", "");
        if (s.isEmpty()) {
            return BigDecimal.ZERO;
        }
        if (hasDecimals(currency)) {
            int lastDot = s.lastIndexOf('.');
            int lastComma = s.lastIndexOf(',');
            int lastSep = Math.max(lastDot, lastComma);
            if (lastSep >= 0) {
                String after = s.substring(lastSep + 1);
                String before = s.substring(0, lastSep);
                if (after.length() >= 1 && after.length() <= 2 && after.matches("\\d+")
                        && before.replaceAll("[.,]", "").matches("\\d+")) {
                    String digits = before.replaceAll("[.,]", "") + "." + after;
                    try {
                        return new BigDecimal(digits);
                    } catch (NumberFormatException ignored) {
                        // roi xuong cach xu ly chung ben duoi
                    }
                }
            }
        }
        String digits = s.replaceAll("[.,]", "");
        if (!digits.matches("\\d+")) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(digits);
    }

    /**
     * Doc ty gia. Quy tac dau phan cach CUOI CUNG:
     *  - phan sau dau phan cach co dung 3 chu so -> dau phan cach hang nghin
     *    ("1.000" -> 1000, "25.935" -> 25935);
     *  - phan sau co 1-2 chu so -> thap phan
     *    ("161,5" -> 161.5, "25935.8" -> 25935.8, "25.935,8" -> 25935.8).
     * Quy tac nay sua dung loi "1.000 thanh 1" dong thoi khong pha ty gia
     * USD dang 25935.8 do server cap (neu coi cham luon la hang nghin thi
     * 25935.8 se thanh 259358 — sai).
     */
    public static BigDecimal parseRate(String raw) {
        if (raw == null) {
            return BigDecimal.ZERO;
        }
        String s = raw.trim().replaceAll("\\s", "");
        if (s.isEmpty()) {
            return BigDecimal.ZERO;
        }
        int lastDot = s.lastIndexOf('.');
        int lastComma = s.lastIndexOf(',');
        int lastSep = Math.max(lastDot, lastComma);
        String digits;
        if (lastSep >= 0 && s.length() - lastSep - 1 == 3
                && s.substring(lastSep + 1).matches("\\d{3}")) {
            // Dau phan cach hang nghin: xoa het dau cham/phay.
            digits = s.replaceAll("[.,]", "");
        } else if (lastSep >= 0) {
            // Thap phan: bo dau ngan cach hang nghin o truoc, doi dau thap phan thanh cham.
            digits = s.substring(0, lastSep).replaceAll("[.,]", "")
                    + "." + s.substring(lastSep + 1);
        } else {
            digits = s;
        }
        try {
            return new BigDecimal(digits);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    /** Doc so kg: chap nhan ca dau phay va dau cham lam thap phan. */
    public static BigDecimal parseWeight(String raw) {
        if (raw == null) {
            return BigDecimal.ZERO;
        }
        String s = raw.trim().replaceAll("\\s", "").replace(',', '.');
        if (s.isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    /** Canh bao khi gia tri VND nam trong 1-999: rat co the go thieu 3 so 0. */
    public static boolean looksLikeMissingZeros(BigDecimal vndValue) {
        if (vndValue == null) {
            return false;
        }
        return vndValue.compareTo(BigDecimal.ONE) >= 0
                && vndValue.compareTo(new BigDecimal("999")) <= 0;
    }

    /** Dinh dang so tien VND: lam tron ve dong, ngan cach hang nghin. */
    public static String fmtVnd(BigDecimal v) {
        if (v == null) {
            return "0";
        }
        long rounded = v.setScale(0, RoundingMode.HALF_UP).longValue();
        return String.format("%,d", rounded).replace(',', '.');
    }

    /** Dinh dang tien te co thap phan (USD/CNY): giu 2 chu so le, khong Math.round mat xu. */
    public static String fmtMoney(BigDecimal v, String currency) {
        if (v == null) {
            return "0";
        }
        if (hasDecimals(currency)) {
            return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
        }
        return fmtVnd(v);
    }

    public enum PostalMode {
        PER_LOT,    // Tinh cho ca lo: khong nhan so luong
        PER_UNIT    // Tinh tren tung may: nhan so luong
    }

    public record CostInput(
            BigDecimal importPrice,      // gia nhap theo don vi tien te goc
            String currency,
            BigDecimal rate,             // ty gia -> VND
            BigDecimal shipPerKgVnd,     // phi van chuyen / kg (VND)
            BigDecimal weightKg,
            int quantity,
            BigDecimal postalAmount,     // phi buu chinh (gia tri goc)
            String postalCurrency,       // tien te cua phi buu chinh
            BigDecimal postalRate,       // ty gia ap cho phi buu chinh
            PostalMode postalMode,
            BigDecimal serviceTaxPct,    // phi dich vu / thue % tren gia nhap
            BigDecimal otherFeeVnd       // phi khac / sua chua / dong goi (VND, tinh cho ca lo)
    ) {
    }

    public record CostResult(
            BigDecimal importVndPerUnit, // gia nhap quy doi VND / may (da cong thue/dich vu)
            BigDecimal shipVndPerUnit,   // phi ship / may
            BigDecimal postalVndTotal,   // phi buu chinh tong cong (da ap dung che do lo/may)
            BigDecimal totalCostVnd,     // tong chi phi ca lo
            BigDecimal costPerUnitVnd,   // gia von / may
            BigDecimal otherFeeVnd
    ) {
    }

    /**
     * Cong thuc von (da sua loi nhan nham phi buu chinh theo so luong):
     *   giaVon/may = giaNhap*tyGia*(1+thue%) + ship/kg*kg + phiKhac/lo/qty
     *                + (phiBuuChinh theo che do: ca lo thi chia deu, tung may thi cong nguyen)
     *   tong = qty * (giaNhap*tyGia*(1+thue%) + ship/kg*kg)
     *        + (ca lo ? phiBuuChinh : phiBuuChinh*qty) + phiKhac
     */
    public static CostResult calc(CostInput in) {
        int qty = Math.max(1, in.quantity());
        BigDecimal rate = in.rate() == null ? BigDecimal.ZERO : in.rate();
        BigDecimal importVnd = in.importPrice().multiply(rate);
        BigDecimal taxFactor = BigDecimal.ONE.add(
                (in.serviceTaxPct() == null ? BigDecimal.ZERO : in.serviceTaxPct())
                        .divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP));
        BigDecimal importVndAfterTax = importVnd.multiply(taxFactor);

        BigDecimal shipPerUnit = in.shipPerKgVnd().multiply(in.weightKg());
        BigDecimal postalRate = in.postalRate() == null ? rate : in.postalRate();
        BigDecimal postalVndSingle = in.postalAmount().multiply(postalRate);
        BigDecimal postalTotal = in.postalMode() == PostalMode.PER_LOT
                ? postalVndSingle
                : postalVndSingle.multiply(BigDecimal.valueOf(qty));

        BigDecimal other = in.otherFeeVnd() == null ? BigDecimal.ZERO : in.otherFeeVnd();
        BigDecimal total = importVndAfterTax.add(shipPerUnit)
                .multiply(BigDecimal.valueOf(qty))
                .add(postalTotal).add(other);
        BigDecimal perUnit = total.divide(BigDecimal.valueOf(qty), 0, RoundingMode.HALF_UP);
        return new CostResult(importVndAfterTax, shipPerUnit, postalTotal, total, perUnit, other);
    }

    /** Trung vi cua danh sach gia thi truong (VND). */
    public static BigDecimal median(List<BigDecimal> values) {
        List<BigDecimal> sorted = new ArrayList<>(values);
        sorted.removeIf(v -> v == null || v.compareTo(BigDecimal.ZERO) <= 0);
        if (sorted.isEmpty()) {
            return BigDecimal.ZERO;
        }
        sorted.sort(BigDecimal::compareTo);
        int n = sorted.size();
        if (n % 2 == 1) {
            return sorted.get(n / 2);
        }
        return sorted.get(n / 2 - 1).add(sorted.get(n / 2))
                .divide(new BigDecimal("2"), 0, RoundingMode.HALF_UP);
    }

    /** Nhan dinh dua tren gia von / may so voi gia thi truong trung vi. */
    public static String verdict(BigDecimal costPerUnit, BigDecimal marketMedian) {
        if (marketMedian == null || marketMedian.compareTo(BigDecimal.ZERO) <= 0
                || costPerUnit == null || costPerUnit.compareTo(BigDecimal.ZERO) <= 0) {
            return "Chua du gia thi truong de nhan dinh";
        }
        BigDecimal ratio = marketMedian.divide(costPerUnit, 4, RoundingMode.HALF_UP);
        if (ratio.compareTo(new BigDecimal("1.15")) >= 0) {
            return "Gia nhap tot";
        }
        if (ratio.compareTo(BigDecimal.ONE) > 0) {
            return "Lai mong";
        }
        return "Rui ro / co the lo";
    }

    /** Gia ban goi y: trung vi thi truong neu co, khong thi von * 1.2, lam tron 50.000d. */
    public static BigDecimal suggestedPrice(BigDecimal costPerUnit, BigDecimal marketMedian) {
        BigDecimal base = (marketMedian != null && marketMedian.compareTo(BigDecimal.ZERO) > 0)
                ? marketMedian
                : costPerUnit.multiply(new BigDecimal("1.2"));
        BigDecimal step = new BigDecimal("50000");
        return base.divide(step, 0, RoundingMode.HALF_UP).multiply(step);
    }

    /** Lai rong / may = gia ban tham khao - gia von / may. */
    public static BigDecimal netProfitPerUnit(BigDecimal marketPrice, BigDecimal costPerUnit) {
        if (marketPrice == null || costPerUnit == null) {
            return BigDecimal.ZERO;
        }
        return marketPrice.subtract(costPerUnit);
    }

    /** Rut gon tu khoa tim kiem: chi lay 2-3 tu dau cua ten san pham. */
    public static String shortKeywords(String productName) {
        if (productName == null) {
            return "";
        }
        String[] words = productName.trim().split("\\s+");
        int take = Math.min(words.length, 3);
        // Neu tu thu 3 la thong so ky thuat (i7, 16GB, 512GB...), chi lay 2 tu dau.
        if (take == 3 && words[2].matches("(?i)(i[3579]|ryzen|core|\\d+GB|\\d+TB|\\d+inch|\\d+\\.\\d+).*")) {
            take = 2;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < take; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(words[i]);
        }
        return sb.toString();
    }
}
