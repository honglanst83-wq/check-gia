package com.checkgia;

import com.checkgia.service.OcrPriceExtractor;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Unit test cho logic trich gia tu text OCR — cac case trong danh sach loi. */
class OcrPriceExtractorTest {

    @Test
    void shippingAmount_slicesFromKeyword_notFirstNumber() {
        // Dong co ca gia san pham va phi gui: phai lay 1540, khong lay nham 10798.
        BigDecimal ship = OcrPriceExtractor.extractShippingAmount(
                "価格 10,798円 送料 1,540円");
        assertEquals(new BigDecimal("1540"), ship);
    }

    @Test
    void shippingAmount_englishKeyword() {
        assertEquals(new BigDecimal("800"),
                OcrPriceExtractor.extractShippingAmount("Price 5000 shipping 800"));
    }

    @Test
    void yearLikeNumbers_keptWhenNotADate() {
        // Gia 2.024 yen phai duoc giu, chi loai khi kem ky tu ngay thang.
        assertEquals(1, OcrPriceExtractor.extractNumbers("2,024円").size());
        assertEquals(new BigDecimal("2024"),
                OcrPriceExtractor.extractNumbers("2,024円").get(0));
        // "2024年" la nam -> so 2024 bi loai (chi con lai khong co so nao bang 2024).
        assertFalse(OcrPriceExtractor.extractNumbers("2024年製").contains(new BigDecimal("2024")));
        // "2024/01/15" la ngay -> so 2024 bi loai.
        assertFalse(OcrPriceExtractor.extractNumbers("2024/01/15").contains(new BigDecimal("2024")));
    }

    @Test
    void importPrice_prefersPriceLine_notShippingLine() {
        BigDecimal price = OcrPriceExtractor.extractImportPrice(
                "価格 10,798円\n送料 1,540円");
        assertEquals(new BigDecimal("10798"), price);
    }

    @Test
    void detectCurrency_yen() {
        assertEquals("JPY", OcrPriceExtractor.detectCurrency("価格 10,798円"));
        assertEquals("USD", OcrPriceExtractor.detectCurrency("Price $49.99"));
        assertEquals("VND", OcrPriceExtractor.detectCurrency("Giá 9.900.000đ"));
    }
}
