package dev.txadmin.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Dasar layar txAdmin. Tata letak dalam "piksel desain" (lebar acuan 1366 seperti rekaman txAdmin asli),
 * diskalakan otomatis ke ukuran GUI. Halaman besar (PLAYERS / TXADMIN) memakai panel kepala kecil
 * berisi logo dan tab di pojok kiri atas.
 */
public abstract class TxBase extends Screen {
    public static final int PANEL = 0xF2202D34;
    public static final int PAGE = 0xF2131A1D;
    public static final int ROW = 0xFF202725;
    public static final int HOVER = 0xFF3D4B51;
    public static final int TEAL = 0xFF37D6A6;
    public static final int MUTED = 0xFFA3ADB2;
    public static final int WHITE = 0xFFF0F0F0;
    private static final String[] TABS = {"MAIN", "PLAYERS", "TXADMIN"};

    protected double k = 0.5, h = 768;
    protected String activeTab = "";

    protected TxBase(String title) { super(Component.literal(title)); }

    protected abstract void build();
    protected void drawBack(Dc d, int mx, int my) { }
    protected void drawFront(Dc d, int mx, int my) { }
    protected void onEnter() { }
    protected boolean navKey(int key) { return false; }

    protected int s(double v) { return (int) Math.round(v * k); }

    @Override
    protected void init() {
        k = Dc.kOf(this.width);
        h = this.height / k;
        if (!activeTab.isEmpty()) {
            for (int i = 0; i < TABS.length; i++) {
                final String t = TABS[i];
                hit(48 + i * 71.5, 60, 71.5, 38, () -> goTab(t));
            }
        }
        build();
    }

    protected void hit(double x, double y, double w, double hh, Runnable r) {
        Button b = Button.builder(Component.empty(), btn -> r.run())
                .bounds(s(x), s(y), Math.max(2, s(w)), Math.max(2, s(hh))).build();
        b.setAlpha(0f);
        this.addRenderableWidget(b);
    }

    protected EditBox edit(double x, double y, double w, double hh, String hint, int max, boolean bordered) {
        EditBox e = new EditBox(this.font, s(x), s(y), Math.max(10, s(w)), Math.max(10, s(hh)), Component.literal(hint));
        e.setHint(Component.literal(hint));
        e.setMaxLength(max);
        e.setBordered(bordered);
        this.addRenderableWidget(e);
        return e;
    }

    protected void goTab(String t) {
        if (t.equals(activeTab)) return;
        Sfx.play("select");
        switch (t) {
            case "MAIN" -> { this.minecraft.setScreenAndShow(null); MainMenu.open(); }
            case "PLAYERS" -> { Net.send("players"); this.minecraft.setScreenAndShow(new PlayersScreen()); }
            default -> { Net.send("console"); this.minecraft.setScreenAndShow(new ConsoleScreen()); }
        }
    }

    /** Panel kecil di kiri atas: logo, versi, dan tab. */
    protected void drawHeader(Dc d) {
        d.rrect(28, 14, 255, 86, PANEL, 12);
        Sprites.drawArgb(d, 83, 22, 2.0, "logo", Sprites.LOGO);
        d.text("v1.0.0", 232, 47, 0xFF39B58D, 9);
        double[] cx = {84, 155.5, 227};
        for (int i = 0; i < TABS.length; i++) {
            boolean on = TABS[i].equals(activeTab);
            d.textMid(TABS[i], cx[i], 79, on ? TEAL : 0xFF9AA5AA, 10);
            if (on) d.fill(cx[i] - 36, 95, 72, 2, TEAL);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        Dc d = new Dc(g, this.font, this.width);
        drawBack(d, mx, my);
        super.extractRenderState(g, mx, my, delta);
        drawFront(d, mx, my);
        Hud.drawOverlay(d, h);
    }

    private static boolean isEnter(int k) { return k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER; }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int key = e.key();
        if (this.getFocused() instanceof EditBox) {
            boolean r = super.keyPressed(e);
            if (r) return true;
            if (isEnter(key)) { onEnter(); return true; }
            if (key == InputConstants.KEY_UP || key == InputConstants.KEY_DOWN) return navKey(key);
            return false;
        }
        if (key == InputConstants.KEY_TAB && !activeTab.isEmpty()) {
            int i = 0;
            for (int t = 0; t < TABS.length; t++) if (TABS[t].equals(activeTab)) i = t;
            goTab(TABS[(i + 1) % TABS.length]);
            return true;
        }
        if (navKey(key)) return true;
        return super.keyPressed(e);
    }
}
