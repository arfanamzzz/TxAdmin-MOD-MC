package dev.txadmin.client;

import java.util.ArrayList;
import java.util.List;

/** Halaman TXADMIN: Server Log (dengan filter logger) dan kontrol server. */
public final class ConsoleScreen extends TxBase {
    private static final String[] CATS = {"join", "chat", "death", "menu", "explosion", "command", "system"};
    private static final String[] CAT_LABEL = {"Player join/leave", "Chat Messages", "Player Death", "Menu Actions", "Explosions", "Commands", "System Events"};
    private static final boolean[] ON = {true, true, true, true, true, true, true};
    private static final int BOX = 0xFF1B2328, BORDER = 0xFF2D7A64, GREEN = 0xFF4ADE80;

    private int ticks = 0, scroll = 0;
    private double lx = 100, ly = 170, lw = 300, rx = 420, rw = 888, bh = 520;

    public ConsoleScreen() {
        super("TXADMIN");
        activeTab = "TXADMIN";
    }

    private void btn(double x, double y, double w, double hh, Runnable r) { hit(x, y, w, hh, r); }

    @Override
    protected void build() {
        bh = h - 43 - 20 - ly;
        btn(lx + 12, 286, 276, 26, () -> Net.send("srv|clearlog"));
        btn(lx + 12, 340, 134, 26, () -> this.minecraft.setScreenAndShow(new PromptScreen(this, "Restart Server",
                "Provide the number of minutes before the server restarts (1-60). Players are warned during the countdown.",
                "5", "5", 3, m -> Net.send("srv|restart|" + m), null)));
        btn(lx + 154, 340, 134, 26, () -> Net.send("srv|cancel"));
        btn(lx + 12, 372, 276, 26, () -> Net.send("srv|whitelist"));
        for (int i = 0; i < CATS.length; i++) {
            final int c = i;
            hit(lx + 12, 440 + i * 26, 276, 24, () -> { ON[c] = !ON[c]; scroll = 0; Sfx.play("nav"); });
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (++ticks % 40 == 0) Net.send("console");
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.max(0, scroll + (int) Math.signum(sy) * 3);
        return true;
    }

    private List<State.Log> visibleLogs() {
        List<State.Log> out = new ArrayList<>();
        for (State.Log l : State.logs) {
            for (int i = 0; i < CATS.length; i++) if (CATS[i].equals(l.cat()) && ON[i]) { out.add(l); break; }
        }
        return out;
    }

    @Override
    protected void drawBack(Dc d, int mx, int my) {
        drawHeader(d);
        d.rrect(28, 113, 1310, h - 113 - 43, PAGE, 12);
    }

    private void button(Dc d, double x, double y, double w, double hh, String label, boolean enabled, int mx, int my) {
        boolean hot = enabled && mx >= d.s(x) && mx < d.s(x + w) && my >= d.s(y) && my < d.s(y + hh);
        d.rrect(x, y, w, hh, hot ? 0xFF3D4B51 : 0xFF2C3A40, 4);
        d.textMid(label, x + w / 2, y + hh / 2, enabled ? WHITE : 0xFF6F7A80, 10.5);
    }

    @Override
    protected void drawFront(Dc d, int mx, int my) {
        // rel ikon di kiri
        d.rrect(28, 113, 40, h - 113 - 43, 0xFF0F1416, 12);
        d.rrect(34, 121, 28, 28, TEAL, 6);
        d.bits(Icons.LIST, 41, 130, 1.5, 0xFF0B1F16);
        for (int i = 0; i < 5; i++) d.rrect(40, 170 + i * 36, 16, 16, 0xFF2C3A40, 4);

        d.textMid("Server Log", rx + rw / 2, 141, WHITE, 16);

        // kotak kiri
        d.rrect(lx, ly, lw, bh, BOX, 4);
        d.frame(lx, ly, lw, bh, BORDER);
        d.textMid("Mode: LIVE", lx + lw / 2, 200, GREEN, 13);
        List<State.Log> all = State.logs;
        String from = all.isEmpty() ? "-" : all.get(0).time();
        String to = all.isEmpty() ? "-" : all.get(all.size() - 1).time();
        d.textMid("From: " + from, lx + lw / 2, 224, WHITE, 11);
        d.textMid("To: " + to, lx + lw / 2, 242, WHITE, 11);
        button(d, lx + 12, 252, 134, 24, "< View Older", false, mx, my);
        button(d, lx + 154, 252, 134, 24, "View Newer >", false, mx, my);
        button(d, lx + 12, 286, 276, 26, "Clear Console", true, mx, my);
        d.fill(lx + 12, 326, lw - 24, 1, BORDER);
        button(d, lx + 12, 340, 134, 26, "Restart Server", true, mx, my);
        button(d, lx + 154, 340, 134, 26, "Cancel Restart", true, mx, my);
        button(d, lx + 12, 372, 276, 26, "Whitelist: " + (State.whitelist ? "ON" : "OFF") + "  |  TPS " + State.tps, true, mx, my);
        d.fill(lx + 12, 412, lw - 24, 1, BORDER);
        d.textMid("Logger Filters", lx + lw / 2, 428, WHITE, 13);
        for (int i = 0; i < CATS.length; i++) {
            double y = 440 + i * 26;
            d.textC(CAT_LABEL[i], lx + 24, y + 12, WHITE, 11);
            double sx = lx + lw - 56;
            d.rrect(sx, y + 4, 32, 16, ON[i] ? 0xFF2E8B57 : 0xFF3A4348, 8);
            d.circle(ON[i] ? sx + 24 : sx + 8, y + 12, 7, ON[i] ? 0xFF57FE7A : 0xFF8F999E);
        }

        // kotak log kanan
        d.rrect(rx, ly, rw, bh, BOX, 4);
        d.frame(rx, ly, rw, bh, BORDER);
        List<State.Log> logs = visibleLogs();
        int lines = Math.max(1, (int) ((bh - 20) / 15));
        int maxScroll = Math.max(0, logs.size() - lines);
        scroll = Math.min(scroll, maxScroll);
        int end = logs.size() - scroll, start = Math.max(0, end - lines);
        double y = ly + 12;
        for (int i = start; i < end; i++) {
            State.Log l = logs.get(i);
            double x = rx + 12;
            String ts = "[" + l.time() + "] ";
            d.text(ts, x, y, 0xFF8F999E, 10.5);
            x += d.tw(ts, 10.5);
            if (!l.actor().isEmpty()) {
                d.text(l.actor(), x, y, GREEN, 10.5);
                x += d.tw(l.actor() + " ", 10.5);
            }
            String t = l.text();
            while (d.tw(t, 10.5) > rx + rw - 12 - x && t.length() > 4) t = t.substring(0, t.length() - 1);
            d.text(t, x, y, 0xFFE6EAEC, 10.5);
            y += 15;
        }
        if (logs.isEmpty()) d.text("(no activity yet)", rx + 12, ly + 12, 0xFF6F7A80, 10.5);
    }
}
