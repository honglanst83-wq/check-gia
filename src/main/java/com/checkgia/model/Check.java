package com.checkgia.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Mot lan check gia da luu (toi da 30 mon — xem CheckService). */
@Entity
@Table(name = "checks")
public class Check {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String productName;

    @Column(length = 200)
    private String keywords;

    @Column(length = 10)
    private String currency = "JPY";

    @Column(precision = 19, scale = 2)
    private BigDecimal importPrice = BigDecimal.ZERO;

    @Column(precision = 19, scale = 4)
    private BigDecimal exchangeRate = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    private BigDecimal shipPerKgVnd = BigDecimal.ZERO;

    @Column(precision = 10, scale = 3)
    private BigDecimal weightKg = BigDecimal.ZERO;

    private int quantity = 1;

    @Column(precision = 19, scale = 2)
    private BigDecimal postalAmount = BigDecimal.ZERO;

    @Column(length = 10)
    private String postalCurrency = "VND";

    /** PER_LOT = tinh cho ca lo, PER_UNIT = tinh tren tung may. */
    @Column(length = 10)
    private String postalMode = "PER_LOT";

    @Column(precision = 5, scale = 2)
    private BigDecimal serviceTaxPct = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    private BigDecimal otherFeeVnd = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    private BigDecimal totalCostVnd = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    private BigDecimal costPerUnitVnd = BigDecimal.ZERO;

    /** Gia thi truong tham khao (nhap tay), ngan cach boi dau phay. */
    @Column(length = 500)
    private String marketPricesCsv;

    @Column(precision = 19, scale = 2)
    private BigDecimal marketMedianVnd = BigDecimal.ZERO;

    @Column(length = 100)
    private String verdict;

    @Column(precision = 19, scale = 2)
    private BigDecimal suggestedPriceVnd = BigDecimal.ZERO;

    @Column(length = 500)
    private String photoPath;

    private LocalDateTime createdAt = LocalDateTime.now();

    // --- getters / setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getKeywords() { return keywords; }
    public void setKeywords(String keywords) { this.keywords = keywords; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public BigDecimal getImportPrice() { return importPrice; }
    public void setImportPrice(BigDecimal importPrice) { this.importPrice = importPrice; }
    public BigDecimal getExchangeRate() { return exchangeRate; }
    public void setExchangeRate(BigDecimal exchangeRate) { this.exchangeRate = exchangeRate; }
    public BigDecimal getShipPerKgVnd() { return shipPerKgVnd; }
    public void setShipPerKgVnd(BigDecimal shipPerKgVnd) { this.shipPerKgVnd = shipPerKgVnd; }
    public BigDecimal getWeightKg() { return weightKg; }
    public void setWeightKg(BigDecimal weightKg) { this.weightKg = weightKg; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getPostalAmount() { return postalAmount; }
    public void setPostalAmount(BigDecimal postalAmount) { this.postalAmount = postalAmount; }
    public String getPostalCurrency() { return postalCurrency; }
    public void setPostalCurrency(String postalCurrency) { this.postalCurrency = postalCurrency; }
    public String getPostalMode() { return postalMode; }
    public void setPostalMode(String postalMode) { this.postalMode = postalMode; }
    public BigDecimal getServiceTaxPct() { return serviceTaxPct; }
    public void setServiceTaxPct(BigDecimal serviceTaxPct) { this.serviceTaxPct = serviceTaxPct; }
    public BigDecimal getOtherFeeVnd() { return otherFeeVnd; }
    public void setOtherFeeVnd(BigDecimal otherFeeVnd) { this.otherFeeVnd = otherFeeVnd; }
    public BigDecimal getTotalCostVnd() { return totalCostVnd; }
    public void setTotalCostVnd(BigDecimal totalCostVnd) { this.totalCostVnd = totalCostVnd; }
    public BigDecimal getCostPerUnitVnd() { return costPerUnitVnd; }
    public void setCostPerUnitVnd(BigDecimal costPerUnitVnd) { this.costPerUnitVnd = costPerUnitVnd; }
    public String getMarketPricesCsv() { return marketPricesCsv; }
    public void setMarketPricesCsv(String marketPricesCsv) { this.marketPricesCsv = marketPricesCsv; }
    public BigDecimal getMarketMedianVnd() { return marketMedianVnd; }
    public void setMarketMedianVnd(BigDecimal marketMedianVnd) { this.marketMedianVnd = marketMedianVnd; }
    public String getVerdict() { return verdict; }
    public void setVerdict(String verdict) { this.verdict = verdict; }
    public BigDecimal getSuggestedPriceVnd() { return suggestedPriceVnd; }
    public void setSuggestedPriceVnd(BigDecimal suggestedPriceVnd) { this.suggestedPriceVnd = suggestedPriceVnd; }
    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
