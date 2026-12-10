package com.checkgia.service;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Tien xu ly anh truoc khi OCR — phan sua anh dark mode o ban link tinh:
 * thu nho, chuyen thang do xam (grayscale), tang tuong phan, tu dong dao
 * mau (invert) neu anh toi (do sang trung binh thap).
 */
public final class ImagePreprocessor {

    private ImagePreprocessor() {
    }

    public static final int MAX_WIDTH = 1600;
    /** Nguong do sang trung binh: duoi nguong nay thi anh duoc coi la nen toi. */
    public static final double DARK_THRESHOLD = 90.0;

    public record ProcessedImage(BufferedImage image, boolean inverted, double meanBrightness) {
    }

    public static ProcessedImage preprocess(BufferedImage src) {
        BufferedImage img = src;
        if (img.getWidth() > MAX_WIDTH) {
            double scale = (double) MAX_WIDTH / img.getWidth();
            int w = MAX_WIDTH;
            int h = (int) (img.getHeight() * scale);
            BufferedImage scaled = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = scaled.createGraphics();
            g.drawImage(img, 0, 0, w, h, null);
            g.dispose();
            img = scaled;
        }
        int w = img.getWidth();
        int h = img.getHeight();
        BufferedImage gray = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gray.createGraphics();
        g.drawImage(img, 0, 0, null);
        g.dispose();

        // Tinh do sang trung binh.
        long sum = 0;
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                sum += gray.getRaster().getSample(x, y, 0);
            }
        }
        int samples = ((h + 1) / 2) * ((w + 1) / 2);
        double mean = samples == 0 ? 128 : (double) sum / samples;

        boolean invert = mean < DARK_THRESHOLD;
        // Tang tuong phan: (v - 128) * 1.4 + 128, kem dao mau neu anh toi.
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int v = gray.getRaster().getSample(x, y, 0);
                int nv = (int) ((v - 128) * 1.4 + 128);
                if (invert) {
                    nv = 255 - nv;
                }
                nv = Math.max(0, Math.min(255, nv));
                gray.getRaster().setSample(x, y, 0, nv);
            }
        }
        return new ProcessedImage(gray, invert, mean);
    }

    public static ProcessedImage preprocessFile(File file) throws IOException {
        BufferedImage src = ImageIO.read(file);
        if (src == null) {
            throw new IOException("Khong doc duoc anh: " + file.getName());
        }
        return preprocess(src);
    }

    public static File writePng(ProcessedImage processed, File out) throws IOException {
        ImageIO.write(processed.image(), "png", out);
        return out;
    }
}
