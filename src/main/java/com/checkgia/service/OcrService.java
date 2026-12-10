package com.checkgia.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Doc gia trong anh.
 *
 * Thu tu uu tien:
 *  1. OpenAI vision (gpt-4o-mini) khi co OPENAI_API_KEY — doc text trong anh,
 *     roi dung OcrPriceExtractor de trich gia nhap / phi buu chinh.
 *  2. Lenh `tesseract` neu co san tren server (sau khi tien xu ly dark mode).
 *  3. Neu khong co cach nao: tra ve trang thai NOT_CONFIGURED, giao dien bao
 *     ro "chua cau hinh OCR, vui long nhap tay" — KHONG doan gia tu ngoai hinh.
 *
 * Chi dien khi anh ghi RO gia (tem gia / tin rao / hoa don).
 */
@Service
public class OcrService {

    private static final Logger log = LoggerFactory.getLogger(OcrService.class);

    @Value("${app.openai-api-key:}")
    private String openAiApiKey;

    @Value("${app.openai-model:gpt-4o-mini}")
    private String openAiModel;

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15)).build();

    public enum Status {
        OK, NOT_CONFIGURED, FAILED
    }

    public record OcrResult(Status status, String rawText, BigDecimal importPrice,
                            BigDecimal shippingAmount, String currency, String message) {
    }

    public OcrResult readPrices(File imageFile) {
        try {
            // Tien xu ly dark mode: grayscale, tang tuong phan, dao mau neu anh toi.
            ImagePreprocessor.ProcessedImage processed =
                    ImagePreprocessor.preprocessFile(imageFile);
            File png = File.createTempFile("ocr-", ".png");
            ImagePreprocessor.writePng(processed, png);
            try {
                String text = null;
                if (openAiApiKey != null && !openAiApiKey.isBlank()) {
                    text = readWithOpenAi(png);
                } else if (isTesseractAvailable()) {
                    text = readWithTesseract(png);
                }
                if (text == null) {
                    return new OcrResult(Status.NOT_CONFIGURED, null, null, null, "VND",
                            "Chua cau hinh OCR (chua co OPENAI_API_KEY va chua cai tesseract). "
                            + "Vui long nhap gia tay — web khong doan gia tu anh.");
                }
                BigDecimal price = OcrPriceExtractor.extractImportPrice(text);
                BigDecimal ship = OcrPriceExtractor.extractShippingAmount(text);
                String currency = OcrPriceExtractor.detectCurrency(text);
                if (price == null && ship == null) {
                    return new OcrResult(Status.FAILED, text, null, null, currency,
                            "Khong thay gia tien ro rang trong anh. Vui long nhap tay.");
                }
                return new OcrResult(Status.OK, text, price, ship, currency,
                        "Da doc duoc gia tu anh — vui long kiem tra lai truoc khi luu.");
            } finally {
                png.delete();
            }
        } catch (Exception e) {
            log.warn("OCR that bai", e);
            return new OcrResult(Status.FAILED, null, null, null, "VND",
                    "Doc anh that bai: " + e.getMessage() + ". Vui long nhap tay.");
        }
    }

    private boolean isTesseractAvailable() {
        try {
            Process p = new ProcessBuilder("tesseract", "--version")
                    .redirectErrorStream(true).start();
            return p.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private String readWithTesseract(File png) throws Exception {
        File out = File.createTempFile("ocr-out-", "");
        try {
            Process p = new ProcessBuilder("tesseract", png.getAbsolutePath(),
                    out.getAbsolutePath(), "-l", "jpn+eng+vie", "--psm", "6")
                    .redirectErrorStream(true).start();
            int code = p.waitFor();
            File txt = new File(out.getAbsolutePath() + ".txt");
            if (code == 0 && txt.exists()) {
                return Files.readString(txt.toPath());
            }
            return null;
        } finally {
            new File(out.getAbsolutePath() + ".txt").delete();
            out.delete();
        }
    }

    private String readWithOpenAi(File png) throws Exception {
        String b64 = Base64.getEncoder().encodeToString(Files.readAllBytes(png.toPath()));
        String body = mapper.writeValueAsString(mapper.createObjectNode()
                .put("model", openAiModel)
                .put("max_tokens", 500)
                .set("messages", mapper.createArrayNode().add(
                        mapper.createObjectNode()
                                .put("role", "user")
                                .set("content", mapper.createArrayNode()
                                        .add(mapper.createObjectNode()
                                                .put("type", "text")
                                                .put("text", "Doc toan bo chu va so tien trong anh nay, "
                                                        + "ghi dung nguyen van tung dong (gia san pham, phi gui, ngay thang). "
                                                        + "Chi ghi nhung gi nhin thay, khong doan."))
                                        .add(mapper.createObjectNode()
                                                .put("type", "image_url")
                                                .set("image_url", mapper.createObjectNode()
                                                        .put("url", "data:image/png;base64," + b64)))))));
        HttpRequest req = HttpRequest.newBuilder(
                        URI.create("https://api.openai.com/v1/chat/completions"))
                .timeout(Duration.ofSeconds(60))
                .header("Authorization", "Bearer " + openAiApiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) {
            log.warn("OpenAI tra {}", res.statusCode());
            return null;
        }
        JsonNode root = mapper.readTree(res.body());
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        return content.isMissingNode() ? null : content.asText();
    }
}
