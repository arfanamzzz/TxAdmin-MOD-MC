package dev.txadmin.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * Konteks gambar dalam "piksel desain": layar acuan 1366 piksel lebar (seperti rekaman txAdmin asli).
 * Semua koordinat tata letak dihitung dalam ruang desain lalu diskalakan ke lebar GUI Minecraft.
 */
public final class Dc {
    public final GuiGraphicsExtractor g;
    public final Font font;
    public final double k;

    public Dc(GuiGraphicsExtractor g, Font font, int guiWidth) {
        this.g = g;
        this.font = font;
        this.k = guiWidth / 1366.0;
    }

    public static double kOf(int guiWidth) { return guiWidth / 1366.0; }

    public int s(double v) { return (int) Math.round(v * k); }

    public void fill(double x, double y, double w, double h, int c) {
        int x0 = s(x), y0 = s(y), x1 = s(x + w), y1 = s(y + h);
        if (x1 <= x0) x1 = x0 + 1;
        if (y1 <= y0) y1 = y0 + 1;
        g.fill(x0, y0, x1, y1, c);
    }

    public void rrect(double x, double y, double w, double h, int c, double r) {
        Ui.rrect(g, s(x), s(y), Math.max(1, s(w)), Math.max(1, s(h)), c, s(r));
    }

    /** Garis tepi 1 piksel GUI. */
    public void frame(double x, double y, double w, double h, int c) {
        int x0 = s(x), y0 = s(y), x1 = Math.max(x0 + 2, s(x + w)), y1 = Math.max(y0 + 2, s(y + h));
        g.fill(x0, y0, x1, y0 + 1, c);
        g.fill(x0, y1 - 1, x1, y1, c);
        g.fill(x0, y0, x0 + 1, y1, c);
        g.fill(x1 - 1, y0, x1, y1, c);
    }

    private double scale(double size) { return size * k / 8.0; }

    /** Lebar teks dalam piksel desain. */
    public double tw(String t, double size) { return font.width(t) * scale(size) / k; }

    /** y = bagian atas kotak teks. */
    public void text(String t, double x, double y, int color, double size) {
        Txt.draw(g, font, t, s(x), s(y), color, (float) scale(size));
    }

    /** y = titik tengah vertikal. */
    public void textC(String t, double x, double cy, int color, double size) { text(t, x, cy - size / 2.0, color, size); }

    /** Teks rata tengah pada cx. */
    public void textMid(String t, double cx, double cy, int color, double size) { textC(t, cx - tw(t, size) / 2.0, cy, color, size); }

    public List<String> wrap(String text, double maxW, double size, int maxLines) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : text.split(" ")) {
            String t = cur.length() == 0 ? word : cur + " " + word;
            if (tw(t, size) <= maxW || cur.length() == 0) cur = new StringBuilder(t);
            else { out.add(cur.toString()); cur = new StringBuilder(word); }
        }
        if (cur.length() > 0) out.add(cur.toString());
        if (out.size() > maxLines) {
            List<String> cut = new ArrayList<>(out.subList(0, maxLines));
            cut.set(maxLines - 1, cut.get(maxLines - 1) + "...");
            return cut;
        }
        return out;
    }

    /** Gambar bitmap ASCII ('X' = terisi). px = ukuran satu titik (piksel desain). */
    public void bits(String[] rows, double x, double y, double px, int color) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            int c = 0;
            while (c < row.length()) {
                if (row.charAt(c) != 'X') { c++; continue; }
                int s0 = c;
                while (c < row.length() && row.charAt(c) == 'X') c++;
                fill(x + s0 * px, y + r * px, (c - s0) * px, px, color);
            }
        }
    }

    public void circle(double cx, double cy, double r, int color) {
        int steps = Math.max(4, (int) Math.ceil(r * 2));
        for (int i = 0; i < steps; i++) {
            double dy = -r + (i + 0.5) * (2 * r / steps);
            double hw = Math.sqrt(Math.max(0, r * r - dy * dy));
            fill(cx - hw, cy + dy - r / steps, 2 * hw, 2 * r / steps + 0.5, color);
        }
    }
}
