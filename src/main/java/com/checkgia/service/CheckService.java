package com.checkgia.service;

import com.checkgia.model.Check;
import com.checkgia.repository.CheckRepository;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Luu lich su check gia: toi da 30 mon, cu nhat tu xoa khi vuot gioi han. */
@Service
public class CheckService {

    public static final int MAX_HISTORY = 30;

    private final CheckRepository repo;

    public CheckService(CheckRepository repo) {
        this.repo = repo;
    }

    public List<Check> listAll() {
        return repo.findAll().stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .toList();
    }

    @Transactional
    public Check save(Check check) {
        Check saved = repo.save(check);
        // Giu toi da 30 mon: xoa mon cu nhat neu vuot.
        List<Check> all = listAll();
        if (all.size() > MAX_HISTORY) {
            for (int i = MAX_HISTORY; i < all.size(); i++) {
                repo.deleteById(all.get(i).getId());
            }
        }
        return saved;
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }

    /** Xuat CSV (UTF-8 BOM de mo dung tieng Viet trong Excel). */
    public String exportCsv() {
        StringWriter sw = new StringWriter();
        sw.write("\uFEFF");
        sw.write("Ngay,Ten san pham,Tien te,Gia nhap,Ty gia,Phi ship/kg,So kg,So luong,"
                + "Phi buu chinh,Tong chi phi,Gia von/may,Gia thi truong trung vi,Nhan dinh,Gia ban goi y\n");
        for (Check c : listAll()) {
            sw.write(String.join(",",
                    c.getCreatedAt() == null ? "" : c.getCreatedAt().toString(),
                    csv(c.getProductName()),
                    csv(c.getCurrency()),
                    num(c.getImportPrice()),
                    num(c.getExchangeRate()),
                    num(c.getShipPerKgVnd()),
                    num(c.getWeightKg()),
                    String.valueOf(c.getQuantity()),
                    num(c.getPostalAmount()),
                    num(c.getTotalCostVnd()),
                    num(c.getCostPerUnitVnd()),
                    num(c.getMarketMedianVnd()),
                    csv(c.getVerdict()),
                    num(c.getSuggestedPriceVnd())));
            sw.write("\n");
        }
        return sw.toString();
    }

    private static String csv(String s) {
        if (s == null) {
            return "";
        }
        String v = s.replace("\"", "\"\"");
        return "\"" + v + "\"";
    }

    private static String num(BigDecimal v) {
        return v == null ? "" : v.toPlainString();
    }
}
