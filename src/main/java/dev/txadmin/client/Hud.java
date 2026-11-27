package dev.txadmin.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * Notifikasi ala txAdmin: kotak notifikasi di bawah (biru / hijau / merah), bar mode di atas (biru),
 * banner pengumuman oranye, layar peringatan (warn), dan petunjuk tombol saat NoClip.
 */
public final class Hud {
    private Hud() { }

    public static final int BLUE = 0xFF34A7F6, GREEN = 0xFF5CFF5A, RED = 0xFFE53935, ORANGE = 0xFFF3A109;

    private record Notif(String kind, String text, long until) { }

    private static final List<Notif> notifs = new ArrayList<>();
    private static String annAuthor = "", annText = "", annId = "";
    private static long annUntil = 0;
    private static String warnAdmin = "", warnReason = "";
    private static long warnStart = 0, warnReady = 0, warnEnd = 0;

    public static void toast(String kind, String text) {
        long now = System.currentTimeMillis();
        notifs.removeIf(n -> n.until < now);
        for (Notif n : notifs) if (n.text.equals(text) && n.kind.equals(kind) && n.until - now > 3000) return;
        notifs.add(new Notif(kind, text, now + 4000));
        while (notifs.size() > 4) notifs.remove(0);
        Sfx.play("toast");
    }

    public static void clear() {
        notifs.clear();
        annUntil = 0; annText = ""; annId = "";
        warnEnd = 0;
    }

    public static void announce(String id, String author, String text) {
        if (id.equals(annId) && System.currentTimeMillis() < annUntil + 60000) return;
        annId = id; annAuthor = author; annText = text;
        annUntil = System.currentTimeMillis() + 12000;
        Sfx.play("announce");
    }

    public static void warn(int seconds, String admin, String reason) {
        warnAdmin = admin; warnReason = reason;
        warnStart = System.currentTimeMillis();
        warnReady = warnStart + Math.max(1, seconds) * 1000L;
        warnEnd = warnStart + 120000L;
        Sfx.play("warn");
    }

    public static void warnEnd() { warnEnd = 0; }

    /** Dipanggil oleh elemen HUD Fabric (permainan berjalan tanpa layar). */
    public static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        Dc d = new Dc(g, mc.font, mc.getWindow().getGuiScaledWidth());
        double h = mc.getWindow().getGuiScaledHeight() / d.k;
        MainMenu.render(d, h);
        drawOverlay(d, h);
    }

    /** Semua notifikasi (juga dipanggil dari layar txAdmin agar tidak tertutup panel). */
    public static void drawOverlay(Dc d, double h) {
        drawWarn(d, h);
        double y = 8;
        if (!State.mode.equals("normal")) {
            String t = switch (State.mode) { case "noclip" -> "NoClip enabled"; case "god" -> "God Mode enabled"; default -> "Super Jump enabled"; };
            box(d, 683 - 115, y, 230, 33, BLUE, "info", t);
            y += 39;
        }
        drawAnnouncement(d, y);
        drawNotifs(d, h);
        if (State.mode.equals("noclip")) drawHints(d, h);
    }

    private static void icon(Dc d, double cx, double cy, String kind, int bg) {
        d.circle(cx, cy, 8, 0xFFFFFFFF);
        if (kind.equals("success")) d.bits(Icons.CHECK, cx - 5.6, cy - 4.8, 1.6, bg);
        else if (kind.equals("error")) d.bits(new String[]{"XX", "XX", "XX", "XX", "..", "XX"}, cx - 1.6, cy - 4.8, 1.6, bg);
        else d.bits(new String[]{"XX", "..", "XX", "XX", "XX", "XX"}, cx - 1.6, cy - 4.8, 1.6, bg);
    }

    private static void box(Dc d, double x, double y, double w, double h, int bg, String kind, String text) {
        d.rrect(x, y, w, h, bg, 3);
        icon(d, x + 22, y + h / 2, kind, bg);
        d.textC(text, x + 42, y + h / 2, 0xFFFFFFFF, 12.5);
    }

    private static void drawNotifs(Dc d, double h) {
        long now = System.currentTimeMillis();
        notifs.removeIf(n -> n.until < now);
        double y = h - 168;
        for (int i = notifs.size() - 1; i >= 0; i--) {
            Notif n = notifs.get(i);
            int bg = switch (n.kind) { case "success" -> GREEN; case "error" -> RED; default -> BLUE; };
            int text = n.kind.equals("success") ? 0xFF0B3D12 : 0xFFFFFFFF;
            d.rrect(683 - 115, y, 230, 36, bg, 3);
            icon(d, 683 - 115 + 22, y + 18, n.kind, bg);
            d.textC(n.text, 683 - 115 + 42, y + 18, text, 12.5);
            y -= 42;
        }
    }

    private static void drawAnnouncement(Dc d, double y) {
        if (System.currentTimeMillis() > annUntil || annText.isEmpty()) return;
        double w = 275;
        List<String> lines = d.wrap(annText, w - 46, 12, 6);
        double h = 22 + 16 * (1 + lines.size());
        double x = 683 - w / 2;
        d.rrect(x, y, w, h, ORANGE, 3);
        d.bits(Icons.WARN, x + 12, y + 14, 1.6, 0xFFFFFFFF);
        d.text("Server Announcement by " + annAuthor + ":", x + 40, y + 11, 0xFFFFFFFF, 12.5);
        double ty = y + 11 + 16;
        for (String l : lines) { d.text(l, x + 40, ty, 0xFFFFFFFF, 12); ty += 16; }
    }

    private static void drawWarn(Dc d, double h) {
        long now = System.currentTimeMillis();
        if (now > warnEnd) return;
        d.fill(0, 0, 1366, h, 0x66B00000);
        double w = 440, bh = 130, x = 683 - w / 2, y = h / 2 - bh / 2;
        d.rrect(x, y, w, bh, 0xF0300808, 8);
        d.fill(x, y, w, 4, 0xFFEF4444);
        d.textMid("WARNING", 683, y + 26, 0xFFEF4444, 20);
        d.textMid("You have been warned by " + warnAdmin, 683, y + 52, 0xFFFFFFFF, 13);
        List<String> lines = d.wrap("Reason: " + warnReason, w - 40, 12, 2);
        double ty = y + 70;
        for (String l : lines) { d.textMid(l, 683, ty + 6, 0xFFFFC9C9, 12); ty += 15; }
        String foot = now < warnReady ? "You cannot move for " + ((warnReady - now) / 1000 + 1) + " seconds"
                : "Press SPACE (jump) to dismiss";
        d.textMid(foot, 683, y + bh - 16, now < warnReady ? 0xFFB6BFC4 : 0xFF5CFF5A, 12);
    }

    private static void drawHints(Dc d, double h) {
        String[][] items = {{"Up", "SPACE"}, {"Down", "SHIFT"}, {"Left/Right", "A", "D"}, {"Fwd/Back", "W", "S"}, {"Faster", "CTRL"}};
        double total = 14;
        for (String[] it : items) {
            total += d.tw(it[0], 11) + 8;
            for (int i = 1; i < it.length; i++) total += d.tw(it[i], 10) + 14 + 4;
            total += 10;
        }
        double x = 1366 - total - 16, y = h - 36;
        d.rrect(x, y, total, 26, 0xCC12161A, 4);
        double cx = x + 12;
        for (String[] it : items) {
            d.textC(it[0], cx, y + 13, 0xFFFFFFFF, 11);
            cx += d.tw(it[0], 11) + 8;
            for (int i = 1; i < it.length; i++) {
                double kw = d.tw(it[i], 10) + 14;
                d.rrect(cx, y + 4, kw, 18, 0xFFFFFFFF, 3);
                d.textMid(it[i], cx + kw / 2, y + 13, 0xFF111111, 10);
                cx += kw + 4;
            }
            cx += 10;
        }
    }
}
