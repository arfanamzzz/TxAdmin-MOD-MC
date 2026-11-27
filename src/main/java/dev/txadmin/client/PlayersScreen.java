package dev.txadmin.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.EditBox;

import java.util.ArrayList;
import java.util.List;

/** Halaman PLAYERS: Online Players, Search, filter (kotak pilihan di bawahnya), dan kartu pemain. */
public final class PlayersScreen extends TxBase {
    private static final double CX = 57, CY = 181, CW = 241, CH = 55, GX = 14, GY = 8;
    private static final String[] FILTERS = {"No Filter", "Is Admin"};
    private EditBox search;
    private String q = "";
    private int filter = 0, offsetRows = 0, sel = 0, seen = -1, cols = 4, rows = 8;
    private boolean dropOpen = false;
    private final List<State.Row> view = new ArrayList<>();

    public PlayersScreen() {
        super("Online Players");
        activeTab = "PLAYERS";
    }

    @Override
    protected void build() {
        cols = Math.max(1, (int) ((1310 - 60 + GX) / (CW + GX)));
        rows = Math.max(1, (int) ((h - 43 - 20 - CY + GY) / (CH + GY)));
        search = edit(1042, 161, 136, 20, "", 32, false);
        search.setValue(q);
        search.setResponder(t -> { q = t; offsetRows = 0; sel = 0; refresh(); });
        hit(1192, 150, 122, 26, () -> dropOpen = !dropOpen);
        for (int i = 0; i < FILTERS.length; i++) {
            final int f = i;
            hit(1192, 178 + i * 26, 122, 26, () -> { if (dropOpen) { filter = f; dropOpen = false; offsetRows = 0; sel = 0; refresh(); } });
        }
        for (int i = 0; i < cols * rows; i++) {
            final int slot = i;
            hit(CX + (i % cols) * (CW + GX), CY + (i / cols) * (CH + GY), CW, CH, () -> open(offsetRows * cols + slot));
        }
        refresh();
    }

    private void refresh() {
        view.clear();
        String t = q.trim().toLowerCase();
        for (State.Row r : State.players) {
            if (filter == 1 && !r.admin()) continue;
            if (!t.isEmpty() && !r.name().toLowerCase().contains(t) && !String.valueOf(r.id()).equals(t)) continue;
            view.add(r);
        }
        sel = Math.max(0, Math.min(sel, view.size() - 1));
        int maxOff = Math.max(0, (view.size() + cols - 1) / cols - rows);
        offsetRows = Math.max(0, Math.min(offsetRows, maxOff));
        seen = State.playersVersion;
    }

    private void open(int idx) {
        if (idx < 0 || idx >= view.size()) return;
        State.Row r = view.get(idx);
        Sfx.play("select");
        Net.send("info|" + r.id());
        this.minecraft.setScreenAndShow(new PlayerScreen(r.id(), r.name(), "actions"));
    }

    private void keepVisible() {
        int row = sel / cols;
        if (row < offsetRows) offsetRows = row;
        if (row >= offsetRows + rows) offsetRows = row - rows + 1;
    }

    @Override
    protected boolean navKey(int key) {
        if (view.isEmpty()) return false;
        int old = sel;
        if (key == InputConstants.KEY_RIGHT) sel = Math.min(view.size() - 1, sel + 1);
        else if (key == InputConstants.KEY_LEFT) sel = Math.max(0, sel - 1);
        else if (key == InputConstants.KEY_DOWN) sel = Math.min(view.size() - 1, sel + cols);
        else if (key == InputConstants.KEY_UP) sel = Math.max(0, sel - cols);
        else if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) { open(sel); return true; }
        else return false;
        keepVisible();
        if (old != sel) Sfx.play("nav");
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        int maxOff = Math.max(0, (view.size() + cols - 1) / cols - rows);
        offsetRows = Math.max(0, Math.min(maxOff, offsetRows - (int) Math.signum(sy)));
        return true;
    }

    @Override
    protected void drawBack(Dc d, int mx, int my) {
        drawHeader(d);
        d.rrect(28, 113, 1310, h - 113 - 43, PAGE, 12);
    }

    @Override
    protected void drawFront(Dc d, int mx, int my) {
        if (seen != State.playersVersion) refresh();
        d.textC("Online Players", 63, 147, TEAL, 17);
        d.textC(State.online + "/" + State.max + " Players - OneSync (on)", 63, 167, MUTED, 11);

        d.text("Search", 1017, 139, 0xFF8F999E, 9);
        d.bits(Icons.MAGNIFIER, 1019, 158, 1.5, 0xFFB0BEC5);
        d.fill(1017, 183, 161, 1, 0xFF8A949A);
        d.text("Filter by", 1192, 139, 0xFF8F999E, 9);
        d.textC(FILTERS[filter], 1200, 168, WHITE, 11);
        d.bits(Icons.CARET, 1298, 165, 1.5, 0xFFB0BEC5);
        d.fill(1192, 183, 122, 1, 0xFF8A949A);

        if (view.isEmpty()) d.textC("No players found", 63, 205, MUTED, 12);
        for (int i = 0; i < cols * rows; i++) {
            int idx = offsetRows * cols + i;
            if (idx >= view.size()) break;
            State.Row r = view.get(idx);
            double x = CX + (i % cols) * (CW + GX), y = CY + (i / cols) * (CH + GY);
            boolean hot = idx == sel || (mx >= d.s(x) && mx < d.s(x + CW) && my >= d.s(y) && my < d.s(y + CH));
            d.rrect(x, y, CW, CH, hot ? 0xFF2A322F : ROW, 6);
            d.bits(Icons.WALK, x + 18, y + 14, 1.8, 0xFF22D38A);
            double tx = x + 42;
            d.textC(r.id() + " |", tx, y + 23, 0xFF8F999E, 12);
            tx += d.tw(r.id() + " |", 12) + 6;
            if (r.admin()) { d.bits(Icons.SHIELD, tx, y + 17, 1.2, 0xFF4C8DF6); tx += 16; }
            d.textC(r.name(), tx, y + 23, WHITE, 12);
            tx += d.tw(r.name(), 12) + 8;
            d.textC((r.dist() < 0 ? "-" : r.dist()) + " m", tx, y + 23, 0xFF8F999E, 11);
            d.fill(x + 14, y + 40, CW - 28, 4, 0xFF2B3A33);
            d.fill(x + 14, y + 40, (CW - 28) * Math.max(0, Math.min(20, r.hp())) / 20.0, 4, 0xFF24A471);
        }
        if (dropOpen) {
            d.rrect(1192, 178, 122, FILTERS.length * 26 + 4, 0xFF2B3438, 4);
            for (int i = 0; i < FILTERS.length; i++) {
                if (i == filter) d.rrect(1196, 180 + i * 26, 114, 24, 0xFF3D4B51, 3);
                d.textC(FILTERS[i], 1204, 192 + i * 26, WHITE, 11);
            }
        }
    }
}
