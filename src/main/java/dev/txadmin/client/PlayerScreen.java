package dev.txadmin.client;

import net.minecraft.client.gui.components.EditBox;

import java.util.ArrayList;
import java.util.List;

/** Dialog satu pemain: Actions, Info, IDs, History, dan Ban (sidebar kiri, Ban berwarna merah saat aktif). */
public final class PlayerScreen extends TxBase {
    private static final double DW = 640, DH = 380;
    private static final String[][] TABS = {{"actions", "Actions"}, {"info", "Info"}, {"ids", "IDs"}, {"history", "History"}, {"ban", "Ban"}};
    private static final int RED = 0xFFE7001A, BTN = 0xFF2C3A40, DIALOG = 0xF5202D34, LINE = 0xFF3A4A52;

    private record B(double x, double y, double w, double hh, String label, int tc, int bg, int bgHot) { }

    private final int pid;
    private final String pname, tab;
    private final List<B> bs = new ArrayList<>();
    private EditBox note, reason, msg;
    private int durSel = 0, seenInfo = -1, seenHist = -1;
    private boolean durOpen = false;
    private double dx, dy, cx, cw;

    public PlayerScreen(int id, String name, String tab) {
        super("[" + id + "] " + name);
        this.pid = id;
        this.pname = name;
        this.tab = tab;
    }

    private void open(String t) { this.minecraft.setScreenAndShow(new PlayerScreen(pid, pname, t)); }
    private void act(String action, String text) { Net.send("act|" + action + "|" + pid + "|" + text); }

    private void actText(String action, boolean required) {
        String t = msg == null ? "" : msg.getValue().trim();
        if (required && t.isEmpty()) { Hud.toast("error", "Write a message first"); return; }
        act(action, t);
    }

    private void addB(double x, double y, double w, double hh, String label, int tc, int bg, int bgHot, Runnable r) {
        bs.add(new B(x, y, w, hh, label, tc, bg, bgHot));
        hit(x, y, w, hh, r);
    }

    private static String durLabel(String d) {
        if (d.equalsIgnoreCase("perm") || d.equals("0")) return "Permanent";
        try {
            int n = Integer.parseInt(d.substring(0, d.length() - 1));
            return switch (Character.toLowerCase(d.charAt(d.length() - 1))) {
                case 'm' -> n + (n == 1 ? " minute" : " minutes");
                case 'h' -> n + (n == 1 ? " hour" : " hours");
                case 'd' -> n + (n == 1 ? " day" : " days");
                default -> d;
            };
        } catch (Exception e) { return d; }
    }

    @Override
    protected void build() {
        bs.clear();
        dx = (1366 - DW) / 2;
        dy = (h - DH) / 2;
        cx = dx + 183;
        cw = 429;
        for (int i = 0; i < TABS.length; i++) {
            final String t = TABS[i][0];
            hit(dx + 12, dy + 60 + i * 34, 141, 34, () -> { Sfx.play("select"); if (!t.equals(tab)) open(t); });
        }
        hit(dx + DW - 44, dy + 6, 36, 36, this::onClose);

        switch (tab) {
            case "info" -> {
                note = edit(cx + 10, dy + 200, cw - 20, 20, "Note about this player", 256, false);
                if (State.infoId == pid) note.setValue(State.note);
                addB(cx, dy + 238, 112, 28, "SAVE NOTE", 0xFF0B1F16, 0xFF16FF9D, 0xFF4DFFB8,
                        () -> Net.send("note|" + pid + "|" + note.getValue()));
            }
            case "history" -> Net.send("hist|" + pid);
            case "ban" -> {
                reason = edit(cx + 10, dy + 98, cw - 20, 20, "", 200, false);
                List<String> durs = State.durs;
                for (int i = 0; i < durs.size(); i++) {
                    final int di = i;
                    hit(cx, dy + 162 + i * 28, cw, 28, () -> { if (durOpen) { durSel = di; durOpen = false; } });
                }
                hit(cx, dy + 130, cw, 32, () -> durOpen = !durOpen);
                addB(cx, dy + 192, 92, 28, "APPLY BAN", 0xFF0B1F16, 0xFF16FF9D, 0xFF4DFFB8, () -> {
                    if (durOpen) return;
                    Net.send("ban|" + pid + "|" + State.durs.get(Math.min(durSel, State.durs.size() - 1)) + "|" + reason.getValue().trim());
                });
            }
            case "ids" -> { }
            default -> {
                msg = edit(cx + 10, dy + 86, cw - 20, 20, "Message / reason (for DM, WARN, KICK)", 200, false);
                double w = (cw - 20) / 3.0;
                double c1 = cx, c2 = cx + w + 10, c3 = cx + 2 * (w + 10);
                int mt = 0xFFF5C542, it = 0xFF4CD964, tt = 0xFFFF6B6B;
                addB(c1, dy + 118, w, 28, "DM", mt, BTN, HOVER, () -> actText("dm", true));
                addB(c2, dy + 118, w, 28, "WARN", mt, BTN, HOVER, () -> actText("warn", false));
                addB(c3, dy + 118, w, 28, "KICK", mt, BTN, HOVER, () -> actText("kick", false));
                addB(c1, dy + 152, w, 28, "GIVE ADMIN", mt, BTN, HOVER, () -> act("giveadmin", ""));
                addB(c1, dy + 210, w, 28, "HEAL", it, BTN, HOVER, () -> act("heal", ""));
                addB(c2, dy + 210, w, 28, "GO TO", it, BTN, HOVER, () -> act("goto", ""));
                addB(c3, dy + 210, w, 28, "BRING", it, BTN, HOVER, () -> act("bring", ""));
                addB(c1, dy + 244, w, 28, "SPECTATE", it, BTN, HOVER, () -> act("spectate", ""));
                addB(c2, dy + 244, w, 28, "FREEZE", it, BTN, HOVER, () -> act("freeze", ""));
                addB(c1, dy + 300, w, 28, "DRUNK", tt, BTN, HOVER, () -> act("drunk", ""));
                addB(c2, dy + 300, w, 28, "SET FIRE", tt, BTN, HOVER, () -> act("fire", ""));
                addB(c3, dy + 300, w, 28, "WILD ATTACK", tt, BTN, HOVER, () -> act("wolves", ""));
            }
        }
    }

    @Override
    protected void drawBack(Dc d, int mx, int my) {
        d.rrect(dx, dy, DW, DH, DIALOG, 12);
        d.textC("[" + pid + "] " + pname, dx + 17, dy + 24, WHITE, 15);
        d.bits(Icons.CLOSE, dx + DW - 31, dy + 19, 1.7, 0xFFE6EAEC);
        d.fill(dx, dy + 47, DW, 1, LINE);
        d.fill(dx + 165, dy + 60, 1, DH - 74, LINE);

        String[][] iconKeys = {{"A"}, {"I"}, {"D"}, {"H"}, {"B"}};
        String[][][] icons = {{Icons.BOLT}, {Icons.PERSON}, {Icons.LIST}, {Icons.BOOK}, {Icons.BAN}};
        for (int i = 0; i < TABS.length; i++) {
            double y = dy + 60 + i * 34;
            boolean on = TABS[i][0].equals(tab);
            boolean hover = mx >= d.s(dx + 12) && mx < d.s(dx + 153) && my >= d.s(y) && my < d.s(y + 34);
            if (on) d.rrect(dx + 12, y + 2, 141, 30, TABS[i][0].equals("ban") ? RED : HOVER, 4);
            else if (hover) d.rrect(dx + 12, y + 2, 141, 30, 0x553D4B51, 4);
            d.bits(icons[i][0], dx + 28, y + 11, 1.6, 0xFFF0F0F0);
            d.textC(TABS[i][1], dx + 62, y + 17, 0xFFF0F0F0, 12);
        }
    }

    private void frame(Dc d, double x, double y, double w, double hh, int color, String label) {
        d.frame(x, y, w, hh, color);
        if (label != null) {
            double lw = d.tw(label, 9) + 8;
            d.fill(x + 8, y - 1, lw, 3, DIALOG);
            d.text(label, x + 12, y - 5, color, 9);
        }
    }

    @Override
    protected void drawFront(Dc d, int mx, int my) {
        switch (tab) {
            case "info" -> {
                d.textC("Player info", cx + 4, dy + 74, WHITE, 15);
                if (State.infoId == pid) {
                    d.textC("Session Time: " + State.session, cx + 4, dy + 108, MUTED, 12);
                    d.textC("Play time: " + State.played, cx + 4, dy + 128, MUTED, 12);
                    d.textC("Joined: " + State.joined, cx + 4, dy + 148, MUTED, 12);
                    if (seenInfo != State.infoVersion && note != null) { note.setValue(State.note); seenInfo = State.infoVersion; }
                } else d.textC("Loading...", cx + 4, dy + 108, MUTED, 12);
                frame(d, cx, dy + 194, cw, 32, 0xFF8A949A, "Note about this player");
            }
            case "ids" -> {
                d.textC("Player IDs", cx + 4, dy + 74, WHITE, 15);
                if (State.infoId == pid) {
                    d.textC("Name: " + pname, cx + 4, dy + 108, MUTED, 12);
                    d.textC("Session ID: " + pid, cx + 4, dy + 128, MUTED, 12);
                    d.textC("UUID: " + State.uuid, cx + 4, dy + 148, MUTED, 12);
                    d.textC("IP: " + State.ip, cx + 4, dy + 168, MUTED, 12);
                } else d.textC("Loading...", cx + 4, dy + 108, MUTED, 12);
            }
            case "history" -> {
                d.textC("History", cx + 4, dy + 74, WHITE, 15);
                if (State.histId == pid) {
                    if (State.history.isEmpty()) d.textC("No history for this player.", cx + 4, dy + 108, MUTED, 12);
                    double y = dy + 100;
                    int n = 0;
                    for (String line : State.history) {
                        if (n++ >= 14) break;
                        String l = line;
                        while (d.tw(l, 10.5) > cw - 10 && l.length() > 6) l = l.substring(0, l.length() - 1);
                        d.textC(l, cx + 4, y + 8, 0xFFC5CDD0, 10.5);
                        y += 17;
                    }
                } else d.textC("Loading...", cx + 4, dy + 108, MUTED, 12);
            }
            case "ban" -> {
                d.textC("Ban player", cx + 4, dy + 74, WHITE, 15);
                frame(d, cx, dy + 94, cw, 30, 0xFF16FF9D, "Reason *");
                String cur = durLabel(State.durs.get(Math.min(durSel, State.durs.size() - 1)));
                frame(d, cx, dy + 132, cw, 30, 0xFF8A949A, "Duration *");
                d.textC(cur, cx + 12, dy + 147, WHITE, 12);
                d.bits(Icons.CARET, cx + cw - 24, dy + 144, 1.5, 0xFFB0BEC5);
                if (!durOpen) d.text("Please select a duration", cx + 10, dy + 168, 0xFF8F999E, 9);
                if (durOpen) {
                    d.rrect(cx, dy + 164, cw, State.durs.size() * 28 + 4, 0xFF2B3438, 4);
                    for (int i = 0; i < State.durs.size(); i++) {
                        if (i == durSel) d.rrect(cx + 4, dy + 166 + i * 28, cw - 8, 26, HOVER, 3);
                        d.textC(durLabel(State.durs.get(i)), cx + 14, dy + 179 + i * 28, WHITE, 12);
                    }
                }
            }
            default -> {
                d.textC("Moderation", cx + 4, dy + 70, 0xFFF5C542, 11);
                frame(d, cx, dy + 80, cw, 32, 0xFF8A949A, null);
                d.textC("Interaction", cx + 4, dy + 198, 0xFF4CD964, 11);
                d.textC("Troll", cx + 4, dy + 288, 0xFFFF6B6B, 11);
            }
        }
        for (B b : bs) {
            boolean hot = mx >= d.s(b.x) && mx < d.s(b.x + b.w) && my >= d.s(b.y) && my < d.s(b.y + b.hh);
            if (durOpen && tab.equals("ban")) hot = false;
            d.rrect(b.x, b.y, b.w, b.hh, hot ? b.bgHot : b.bg, 4);
            d.textMid(b.label, b.x + b.w / 2, b.y + b.hh / 2, b.tc, 10.5);
        }
    }
}
