package com.checkgia.service;

import com.checkgia.model.AppSetting;
import com.checkgia.repository.AppSettingRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Ty gia VND: mac dinh tham khao 10/12/2026 (JPY 161, USD 25935.8, CNY 3660, KRW 17.6),
 * nut "Cap nhat ty gia moi nhat" goi API mien phi open.er-api.com, fallback
 * ve ty gia da luu gan nhat neu mat mang.
 */
@Service
public class ExchangeRateService {

    private static final Logger log = LoggerFactory.getLogger(ExchangeRateService.class);
    private static final String RATES_KEY = "rates.last";
    private static final String RATES_DATE_KEY = "rates.lastDate";

    private final AppSettingRepository settings;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8)).build();

    @Value("${app.rates-api-url:https://open.er-api.com/v6/latest/USD}")
    private String ratesApiUrl;

    public ExchangeRateService(AppSettingRepository settings) {
        this.settings = settings;
    }

    /** Ty gia mac dinh (tham khao 10/12/2026) — chi dung khi chua co du lieu nao. */
    public Map<String, BigDecimal> defaultRates() {
        Map<String, BigDecimal> m = new LinkedHashMap<>();
        m.put("VND", BigDecimal.ONE);
        m.put("JPY", new BigDecimal("161"));
        m.put("USD", new BigDecimal("25935.8"));
        m.put("CNY", new BigDecimal("3660"));
        m.put("KRW", new BigDecimal("17.6"));
        return m;
    }

    /** Ty gia dang luu (da cap nhat gan nhat hoac mac dinh). */
    public Map<String, BigDecimal> currentRates() {
        Map<String, BigDecimal> rates = defaultRates();
        settings.findById(RATES_KEY).ifPresent(s -> {
            try {
                JsonNode node = mapper.readTree(s.getValue());
                for (String cur : new String[]{"JPY", "USD", "CNY", "KRW"}) {
                    if (node.has(cur)) {
                        rates.put(cur, new BigDecimal(node.get(cur).asText()));
                    }
                }
            } catch (Exception e) {
                log.warn("Khong doc duoc ty gia da luu, dung mac dinh", e);
            }
        });
        return rates;
    }

    public String lastRatesDate() {
        return settings.findById(RATES_DATE_KEY).map(AppSetting::getValue).orElse("10/12/2026 (mac dinh)");
    }

    /**
     * Cap nhat ty gia moi nhat tu API mien phi. Tra ve true neu lay duoc,
     * false neu mat mang/loi — khi do giu nguyen ty gia da luu (fallback).
     * API tra ty gia theo USD: VND per USD, JPY per USD... -> VND per JPY
     * = (VND/USD) / (JPY/USD).
     */
    public boolean refreshRates() {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(ratesApiUrl))
                    .timeout(Duration.ofSeconds(10))
                    .header("Accept", "application/json").GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                log.warn("API ty gia tra {}", res.statusCode());
                return false;
            }
            JsonNode root = mapper.readTree(res.body());
            JsonNode rates = root.path("rates");
            BigDecimal vndPerUsd = new BigDecimal(rates.path("VND").asText());
            Map<String, BigDecimal> fresh = new LinkedHashMap<>();
            fresh.put("VND", BigDecimal.ONE);
            for (String cur : new String[]{"JPY", "USD", "CNY", "KRW"}) {
                if ("USD".equals(cur)) {
                    fresh.put(cur, vndPerUsd);
                } else {
                    BigDecimal perUsd = new BigDecimal(rates.path(cur).asText());
                    fresh.put(cur, vndPerUsd.divide(perUsd, 4, java.math.RoundingMode.HALF_UP));
                }
            }
            settings.save(new AppSetting(RATES_KEY, mapper.writeValueAsString(fresh)));
            settings.save(new AppSetting(RATES_DATE_KEY, LocalDate.now().toString()));
            return true;
        } catch (Exception e) {
            log.warn("Khong cap nhat duoc ty gia (mat mang?), dung ty gia da luu", e);
            return false;
        }
    }

    /** Luu ty gia nguoi dung chinh tay (theo tung tien te) de dung lam mac dinh lan sau. */
    public void saveManualRate(String currency, BigDecimal rate) {
        settings.save(new AppSetting("rates.manual." + currency.toUpperCase(), rate.toPlainString()));
    }

    public BigDecimal manualRate(String currency) {
        return settings.findById("rates.manual." + currency.toUpperCase())
                .map(s -> {
                    try {
                        return new BigDecimal(s.getValue());
                    } catch (Exception e) {
                        return null;
                    }
                }).orElse(null);
    }
}
