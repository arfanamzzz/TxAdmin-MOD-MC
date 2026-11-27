package dev.txadmin.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Gambar kotak bersudut membulat (mirip tampilan web txAdmin). */
public final class Ui {
    private Ui() { }

    public static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        rrect(g, x, y, w, h, color, 2);
    }

    public static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color, int r) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) { g.fill(x, y, x + w, y + h, color); return; }
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.floor(Math.sqrt(Math.max(0, (double) r * r - dy * dy)));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }
}
