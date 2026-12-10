package com.checkgia.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Trich xuat gia tien tu text OCR — logic thuan (khong can OCR engine),
 * ke thua phan sua o ban link tinh:
 *  1. Phi buu chinh: cat chuoi tu vi tri tu khoa 送料|配送料|shipping|phi gui
 *     tro ve cuoi dong roi moi trich so (khong lay so dau tien cua dong).
 *  2. Chi loai so 2020-2035 khi kem ky tu ngay thang (年, /, -) ngay truoc/sau.
 *  3. Chi dien khi anh ghi RO gia (tem gia / tin rao / hoa don), khong doan.
 */
public final class OcrPriceExtractor {

    private OcrPriceExtractor() {
    }

    private static final Pattern NUMBER = Pattern.compile("\\d{1,3}(?:[,.]\\d{3})+(?:[.,]\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?");
    private static final Pattern SHIPPING_KEYWORD =
            Pattern.compile("送料|配送料|ゆうパック|shipping|phí gửi|phí ship|phi gui|phi ship", Pattern.CASE_INSENSITIVE);
    private static final Pattern PRICE_KEYWORD =
            Pattern.compile("価格|税込|合計|price|giá|gia", Pattern.CASE_INSENSITIVE);

    /** Kiem tra so co phai nam (2020-2035) kem ky tu ngay thang hay khong. */
    static boolean isYearLike(String text, int numberStart, int numberEnd) {
        String num = text.substring(numberStart, numberEnd).replaceAll("[,.]", "");
        int n;
        try {
            n = Integer.parseInt(num);
        } catch (NumberFormatException e) {
            return false;
        }
        if (n < 2020 || n > 2035) {
            return false;
        }
        // Ky tu ngay truoc hoac ngay sau so: 年, /, -
        if (numberStart > 0) {
            char before = text.charAt(numberStart - 1);
            if (before == '年' || before == '/' || before == '-') {
                return true;
            }
        }
        if (numberEnd < text.length()) {
            char after = text.charAt(numberEnd);
            if (after == '年' || after == '/' || after == '-') {
                return true;
            }
        }
        return false;
    }

    /** Trich tat ca so tien trong mot doan text (loai bo so nam). */
    public static List<BigDecimal> extractNumbers(String text) {
        List<BigDecimal> out = new ArrayList<>();
        if (text == null) {
            return out;
        }
        Matcher m = NUMBER.matcher(text);
        while (m.find()) {
            if (isYearLike(text, m.start(), m.end())) {
                continue;
            }
            String raw = m.group();
            // Dau phay/cham cuoi cung co 1-2 chu so -> thap phan, con lai la hang nghin.
            int lastDot = raw.lastIndexOf('.');
            int lastComma = raw.lastIndexOf(',');
            int lastSep = Math.max(lastDot, lastComma);
            String digits;
            if (lastSep >= 0 && raw.length() - lastSep - 1 <= 2
                    && raw.substring(lastSep + 1).matches("\\d{1,2}")
                    && raw.substring(0, lastSep).replaceAll("[.,]", "").length() <= 3) {
                digits = raw.substring(0, lastSep).replaceAll("[.,]", "")
                        + "." + raw.substring(lastSep + 1);
            } else {
                digits = raw.replaceAll("[.,]", "");
            }
            try {
                out.add(new BigDecimal(digits));
            } catch (NumberFormatException ignored) {
                // bo qua
            }
        }
        return out;
    }

    /**
     * Tim phi buu chinh: quet tung dong, gap tu khoa phi gui thi cat tu vi tri
     * tu khoa tro ve cuoi dong roi moi lay so dau tien trong doan cat.
     * Vi du: "価格 10,798円 送料 1,540円" -> 1540 (khong lay nham 10798).
     */
    public static BigDecimal extractShippingAmount(String ocrText) {
        if (ocrText == null) {
            return null;
        }
        for (String line : ocrText.split("\\R")) {
            Matcher kw = SHIPPING_KEYWORD.matcher(line);
            if (kw.find()) {
                String tail = line.substring(kw.start());
                List<BigDecimal> nums = extractNumbers(tail);
                if (!nums.isEmpty()) {
                    return nums.get(0);
                }
            }
        }
        return null;
    }

    /** Tim gia nhap: uu tien dong co tu khoa gia (価格/price/giá), lay so lon nhat trong dong. */
    public static BigDecimal extractImportPrice(String ocrText) {
        if (ocrText == null) {
            return null;
        }
        BigDecimal best = null;
        for (String line : ocrText.split("\\R")) {
            if (SHIPPING_KEYWORD.matcher(line).find()) {
                continue; // dong phi ship khong phai gia san pham
            }
            if (PRICE_KEYWORD.matcher(line).find()) {
                List<BigDecimal> nums = extractNumbers(line);
                for (BigDecimal n : nums) {
                    if (best == null || n.compareTo(best) > 0) {
                        best = n;
                    }
                }
            }
        }
        if (best != null) {
            return best;
        }
        // Fallback: so lon nhat trong toan bo text (tru dong phi ship).
        for (String line : ocrText.split("\\R")) {
            if (SHIPPING_KEYWORD.matcher(line).find()) {
                continue;
            }
            for (BigDecimal n : extractNumbers(line)) {
                if (best == null || n.compareTo(best) > 0) {
                    best = n;
                }
            }
        }
        return best;
    }

    /** Don vi tien te suy ra tu ky tu trong text (¥/円 -> JPY, $ -> USD, ₫ -> VND). */
    public static String detectCurrency(String ocrText) {
        if (ocrText == null) {
            return "VND";
        }
        if (ocrText.contains("円") || ocrText.contains("¥")) {
            return "JPY";
        }
        if (ocrText.contains("$")) {
            return "USD";
        }
        if (ocrText.contains("₫") || ocrText.toLowerCase().contains("vnd")) {
            return "VND";
        }
        return "VND";
    }
}
