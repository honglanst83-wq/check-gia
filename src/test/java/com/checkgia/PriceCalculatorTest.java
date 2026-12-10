package com.checkgia;

import com.checkgia.service.PriceCalculator;
import com.checkgia.service.PriceCalculator.CostInput;
import com.checkgia.service.PriceCalculator.CostResult;
import com.checkgia.service.PriceCalculator.PostalMode;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Unit test cho logic tinh toan — cac case trong danh sach loi cua Olivia. */
class PriceCalculatorTest {

    /** So sanh BigDecimal theo gia tri (bo qua scale, vd 5901800 == 5901800.000000). */
    private static void assertMoney(BigDecimal expected, BigDecimal actual) {
        assertEquals(0, expected.compareTo(actual),
                "expected " + expected + " but was " + actual);
    }

    @Test
    void usdKeepsTwoDecimals_49_99_not_4999() {
        assertEquals(new BigDecimal("49.99"),
                PriceCalculator.parseMoney("49.99", "USD"));
        assertEquals(new BigDecimal("1299.99"),
                PriceCalculator.parseMoney("1,299.99", "USD"));
        assertEquals(new BigDecimal("49.99"),
                PriceCalculator.parseMoney("49,99", "USD"));
    }

    @Test
    void vndDropsThousandSeparators() {
        assertEquals(new BigDecimal("180000"),
                PriceCalculator.parseMoney("180.000", "VND"));
        assertEquals(new BigDecimal("47980"),
                PriceCalculator.parseMoney("47.980", "JPY"));
    }

    @Test
    void parseRate_1_000_is_1000_not_1() {
        assertEquals(new BigDecimal("1000"), PriceCalculator.parseRate("1.000"));
        assertEquals(new BigDecimal("161.5"), PriceCalculator.parseRate("161,5"));
        assertEquals(new BigDecimal("161"), PriceCalculator.parseRate("161"));
        // Ty gia USD dang thap phan cham (do server/API cap) phai giu nguyen.
        assertEquals(new BigDecimal("25935.8"), PriceCalculator.parseRate("25935.8"));
        assertEquals(new BigDecimal("25935.8"), PriceCalculator.parseRate("25.935,8"));
    }

    @Test
    void parseWeight_acceptsCommaDecimal() {
        assertEquals(new BigDecimal("1.5"), PriceCalculator.parseWeight("1,5"));
        assertEquals(new BigDecimal("1.5"), PriceCalculator.parseWeight("1.5"));
        assertEquals(new BigDecimal("2"), PriceCalculator.parseWeight("2"));
    }

    @Test
    void missingZerosWarning_1_to_999() {
        assertTrue(PriceCalculator.looksLikeMissingZeros(new BigDecimal("180")));
        assertTrue(PriceCalculator.looksLikeMissingZeros(new BigDecimal("999")));
        assertFalse(PriceCalculator.looksLikeMissingZeros(new BigDecimal("180000")));
        assertFalse(PriceCalculator.looksLikeMissingZeros(BigDecimal.ZERO));
    }

    @Test
    void postalFeePerLot_notMultipliedByQuantity() {
        // Lo 3 may, phi buu chinh 1540 JPY x ty gia 170 = 261.800d, tinh cho ca lo.
        CostResult r = PriceCalculator.calc(new CostInput(
                new BigDecimal("10000"), "JPY", new BigDecimal("170"),
                new BigDecimal("180000"), new BigDecimal("1"), 3,
                new BigDecimal("1540"), "JPY", new BigDecimal("170"), PostalMode.PER_LOT,
                BigDecimal.ZERO, BigDecimal.ZERO));
        // Tong = 3 * (10000*170 + 180000) + 261800 = 3*1.880.000 + 261.800 = 5.901.800
        assertMoney(new BigDecimal("5901800"), r.totalCostVnd());
        assertMoney(new BigDecimal("261800"), r.postalVndTotal());
    }

    @Test
    void postalFeePerUnit_multipliedByQuantity() {
        CostResult r = PriceCalculator.calc(new CostInput(
                new BigDecimal("10000"), "JPY", new BigDecimal("170"),
                BigDecimal.ZERO, BigDecimal.ZERO, 3,
                new BigDecimal("1540"), "JPY", new BigDecimal("170"), PostalMode.PER_UNIT,
                BigDecimal.ZERO, BigDecimal.ZERO));
        // Tong = 3*1.700.000 + 3*261.800 = 5.885.400
        assertMoney(new BigDecimal("5885400"), r.totalCostVnd());
    }

    @Test
    void serviceTaxAppliesOnImportPriceOnly() {
        // Gia nhap 10.000 JPY x 161 = 1.610.000, thue 10% -> 1.771.000, ship 0, phi khac 0.
        CostResult r = PriceCalculator.calc(new CostInput(
                new BigDecimal("10000"), "JPY", new BigDecimal("161"),
                BigDecimal.ZERO, BigDecimal.ZERO, 1,
                BigDecimal.ZERO, "VND", BigDecimal.ONE, PostalMode.PER_LOT,
                new BigDecimal("10"), BigDecimal.ZERO));
        assertMoney(new BigDecimal("1771000"), r.totalCostVnd());
    }

    @Test
    void fullExample_dellLatitude() {
        // 47.980 JPY x 161 = 7.724.780 + 180.000/kg x 1,5kg = 270.000
        // + 200.000 phi buu chinh TINH CHO CA LO (chia deu 2 may = 100.000/may):
        // von/may = 8.094.780d, tong lo 2 may = 16.189.560d.
        // (Ban link tinh cu nhan phi buu chinh theo tung may nen ra 8.194.780d —
        //  do la dung loi da sua: phi buu chinh chung 1 don khong nhan theo so may.)
        CostResult r = PriceCalculator.calc(new CostInput(
                new BigDecimal("47980"), "JPY", new BigDecimal("161"),
                new BigDecimal("180000"), new BigDecimal("1.5"), 2,
                new BigDecimal("200000"), "VND", BigDecimal.ONE, PostalMode.PER_LOT,
                BigDecimal.ZERO, BigDecimal.ZERO));
        assertMoney(new BigDecimal("8094780"), r.costPerUnitVnd());
        assertMoney(new BigDecimal("16189560"), r.totalCostVnd());
    }

    @Test
    void verdictAndSuggestedPrice() {
        assertEquals("Gia nhap tot",
                PriceCalculator.verdict(new BigDecimal("8000000"), new BigDecimal("9637500")));
        assertEquals("Lai mong",
                PriceCalculator.verdict(new BigDecimal("9000000"), new BigDecimal("9637500")));
        assertEquals("Rui ro / co the lo",
                PriceCalculator.verdict(new BigDecimal("10000000"), new BigDecimal("9637500")));
        assertEquals(new BigDecimal("9650000"),
                PriceCalculator.suggestedPrice(new BigDecimal("8000000"), new BigDecimal("9637500")));
    }

    @Test
    void medianAndShortKeywords() {
        assertEquals(new BigDecimal("9637500"),
                PriceCalculator.median(List.of(
                        new BigDecimal("9375000"), new BigDecimal("9900000"))));
        assertEquals("Dell Latitude 7320",
                PriceCalculator.shortKeywords("Dell Latitude 7320 Core i7 16GB 512GB"));
        assertEquals("iPhone 12 Pro",
                PriceCalculator.shortKeywords("iPhone 12 Pro 128GB"));
    }
}
