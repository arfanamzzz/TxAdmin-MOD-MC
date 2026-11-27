package dev.txadmin.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.util.List;
import java.util.function.Consumer;

/**
 * Menu utama txAdmin: panel di sisi kiri layar, TANPA kursor mouse, ukuran dan warna meniru txAdmin asli.
 * Keyboard (semua tombol bisa diganti di Options > Controls > txAdmin): panah atas/bawah pindah baris,
 * kiri/kanan ubah nilai, Enter pilih, Tab ganti tab, Backspace tutup.
 */
public final class MainMenu {
    private MainMenu() { }

    private static final int PANEL = 0xEB202D34, HL = 0xE63D4B51, TEAL = 0xFF37D6A6;
    private static final int WHITE = 0xFFF0F0F0, GRAY = 0xFFA3ADB2, GRAY_HOT = 0xFFD5DADC, ICON = 0xC9D3D8;

    private static final String[] MODES = {"normal", "noclip", "god", "jump"};
    private static final String[] MODE_LABEL = {"Normal", "NoClip", "God Mode", "Super Jump"};
    private static final String[] TP = {"Player", "Coords", "Back", "Copy Coords"};
    private static final String[] VEH = {"Spawn", "Fix", "Delete", "Boost"};
    private static final String[] HEAL = {"Myself", "Player", "Everyone"};
    private static final String[] LABEL = {"Player Mode: ", "Teleport: ", "Vehicle: ", "Heal: ", "Send Announcement", "Reset World Area", "Toggle Player IDs"};
    private static final String[] ICON_KEY = {"MODE", "TP", "VEH", "HEAL", "ANN", "RESET", "IDS"};
    private static final String[] ICON_DATA = {Sprites.ICON_MODE, Sprites.ICON_TP, Sprites.ICON_VEH, Sprites.ICON_HEAL,
            Sprites.ICON_ANN, Sprites.ICON_RESET, Sprites.ICON_IDS};
    private static final boolean[] HAS_VALUE = {true, true, true, true, false, false, false};
    private static final int ROWS = 7;

    public static KeyMapping up, down, left, right, enter, back, tab;

    /** Layar yang sedang terbuka (dilacak lewat event Fabric, karena Minecraft.screen sudah tidak ada di 26.3). */
    public static Screen current = null;

    public static boolean hasScreen() { return current != null; }

    private static boolean open = false;
    private static int sel = 0;
    private static int modeSel = 0, tpSel = 0, vehSel = 0, healSel = 0, seenVersion = -1;

    public static boolean isOpen() { return open; }

    public static void open() {
        open = true;
        sel = 0;
        syncMode();
        Net.send("state");
        Sfx.play("select");
    }

    /** Dipakai setelah kotak ketik tertutup. */
    public static void reopen() { open = true; }

    public static void close() {
        if (open) Sfx.play("back");
        open = false;
    }

    public static void toggle() { if (open) close(); else open(); }

    private static void syncMode() {
        for (int i = 0; i < MODES.length; i++) if (MODES[i].equals(State.mode)) modeSel = i;
        seenVersion = State.version;
    }

    // ---------- input (dipanggil tiap tick) ----------
    public static void tick(Minecraft mc) {
        boolean active = open && !hasScreen() && mc.player != null;
        if (open && (mc.player == null || hasScreen())) open = false;
        if (!active) {
            while (up.consumeClick()) { }
            while (down.consumeClick()) { }
            while (left.consumeClick()) { }
            while (right.consumeClick()) { }
            while (enter.consumeClick()) { }
            while (back.consumeClick()) { }
            while (tab.consumeClick()) { }
            return;
        }
        while (up.consumeClick()) move(-1);
        while (down.consumeClick()) move(1);
        while (left.consumeClick()) change(-1);
        while (right.consumeClick()) change(1);
        while (enter.consumeClick()) select(mc);
        while (back.consumeClick()) close();
        while (tab.consumeClick()) nextTab(mc);
    }

    private static void nextTab(Minecraft mc) {
        Sfx.play("select");
        open = false;
        Net.send("players");
        mc.setScreenAndShow(new PlayersScreen());
    }

    private static void move(int d) {
        sel = Math.max(0, Math.min(ROWS - 1, sel + d));
        Sfx.play("nav");
    }

    private static int wrap(int v, int d, int n) { return (v + n + d) % n; }

    private static void change(int d) {
        switch (sel) {
            case 0 -> modeSel = wrap(modeSel, d, MODES.length);
            case 1 -> tpSel = wrap(tpSel, d, TP.length);
            case 2 -> vehSel = wrap(vehSel, d, VEH.length);
            case 3 -> healSel = wrap(healSel, d, HEAL.length);
            default -> { return; }
        }
        Sfx.play("nav");
    }

    private static void prompt(Minecraft mc, String title, String desc, String placeholder, String initial, int max, Consumer<String> done) {
        open = false;
        mc.setScreenAndShow(new PromptScreen(null, title, desc, placeholder, initial, max, done, MainMenu::reopen));
    }

    private static void select(Minecraft mc) {
        Sfx.play("select");
        switch (sel) {
            case 0 -> Net.send("mode|" + MODES[modeSel]);
            case 1 -> {
                switch (tpSel) {
                    case 0 -> prompt(mc, "Teleport", "Provide the ID of the player you want to teleport to.", "e.g. 3", "", 32, id -> Net.send("tp|" + id));
                    case 1 -> prompt(mc, "Teleport", "Provide coordinates in an x, y, z format to go through the wormhole.", "340, 480, 12", "", 64, c -> Net.send("tpc|" + c));
                    case 2 -> Net.send("tpx|back");
                    default -> Net.send("copycoords");
                }
            }
            case 2 -> {
                switch (vehSel) {
                    case 0 -> prompt(mc, "Spawn Vehicle", "Provide the name of the vehicle you want to spawn (boat, minecart, horse, donkey, ...).", "boat", "", 32, n -> Net.send("veh|spawn|" + n));
                    case 1 -> Net.send("veh|fix");
                    case 2 -> Net.send("veh|delete");
                    default -> Net.send("veh|boost");
                }
            }
            case 3 -> {
                if (healSel == 0) Net.send("heal|myself");
                else if (healSel == 2) Net.send("heal|everyone");
                else prompt(mc, "Heal", "Provide the ID of the player you want to heal.", "e.g. 3", "", 32, id -> Net.send("heal|player|" + id));
            }
            case 4 -> prompt(mc, "Send Announcement", "Send an announcement to all online players.", "Message", "", 256, m -> Net.send("announce|" + m));
            case 5 -> prompt(mc, "Reset World Area",
                    "Please enter the radius where you wish to reset entities in (0-300). This will not clear entities spawned server side.",
                    "300", "300", 4, r -> Net.send("resetarea|" + r));
            case 6 -> Net.send("ids|toggle");
            default -> { }
        }
    }

    private static String value(int row) {
        return switch (row) {
            case 0 -> MODE_LABEL[modeSel];
            case 1 -> TP[tpSel];
            case 2 -> VEH[vehSel];
            case 3 -> HEAL[healSel];
            default -> "";
        };
    }

    private static String tip() {
        return switch (sel) {
            case 0 -> switch (modeSel) {
                case 0 -> "Return to the default player mode.";
                case 1 -> "Toggle noclip, flying through everything.";
                case 2 -> "Toggle invincibility, preventing you from taking damage.";
                default -> "Toggle super jump, letting you jump much higher.";
            };
            case 1 -> switch (tpSel) {
                case 0 -> "Teleport to a player by their ID.";
                case 1 -> "Teleport to the provided coordinates.";
                case 2 -> "Teleport back to your previous location.";
                default -> "Copy your current coordinates to the clipboard.";
            };
            case 2 -> switch (vehSel) {
                case 0 -> "Spawn a vehicle by its name and get in it.";
                case 1 -> "Repair the vehicle you are in.";
                case 2 -> "Delete the vehicle you are in.";
                default -> "Give the vehicle you are in a speed boost.";
            };
            case 3 -> switch (healSel) {
                case 0 -> "Heal yourself.";
                case 1 -> "Heal a player by their ID.";
                default -> "Heal every player on the server.";
            };
            case 4 -> "Send an announcement to all online players.";
            case 5 -> "Reset a specified world area to its default state.";
            default -> "Show or hide the IDs of nearby players.";
        };
    }

    // ---------- gambar ----------
    public static void render(Dc d, double screenH) {
        Minecraft mc = Minecraft.getInstance();
        if (!open || hasScreen()) return;
        if (seenVersion != State.version) syncMode();

        double x = 28, y = 14, w = 255, h = 314;
        d.rrect(x, y, w, h, PANEL, 12);

        Sprites.drawArgb(d, x + 55, y + 8, 2.0, "logo", Sprites.LOGO);
        d.text("v1.0.0", x + 204, y + 34, 0xFF39B58D, 9);

        String[] tabs = {"MAIN", "PLAYERS", "TXADMIN"};
        double[] tc = {56, 127.5, 199};
        for (int i = 0; i < tabs.length; i++) {
            d.textMid(tabs[i], x + tc[i], y + 65, i == 0 ? TEAL : 0xFF9AA5AA, 10);
        }
        d.fill(x + 20, y + 81, 72, 2, TEAL);

        for (int i = 0; i < ROWS; i++) {
            double cy = y + 102 + i * 28.4;
            boolean hot = sel == i;
            if (hot) d.rrect(x + 12, cy - 13, 232, 26, HL, 13);
            Sprites.drawAlpha(d, x + 32 - 6.4, cy - 6.4, 1.6, "icon" + ICON_KEY[i], ICON_DATA[i], ICON);
            d.textC(LABEL[i], x + 63, cy, WHITE, 12);
            if (HAS_VALUE[i]) {
                d.textC(value(i), x + 63 + d.tw(LABEL[i], 12), cy, hot ? GRAY_HOT : GRAY, 12);
                int ac = hot ? 0xFFE6EAEC : GRAY;
                d.bits(new String[]{"...X", "..X.", ".X..", "X...", ".X..", "..X.", "...X"}, x + 215, cy - 5.6, 1.6, ac);
                d.bits(new String[]{"X...", ".X..", "..X.", "...X", "..X.", ".X..", "X..."}, x + 226, cy - 5.6, 1.6, ac);
            }
        }
        d.bits(new String[]{"X.....X", ".X...X.", "..X.X..", "...X..."}, x + 123, y + 297, 1.4, 0xFF8E989D);

        // penjelasan baris yang dipilih
        List<String> lines = d.wrap(tip(), 230, 10.5, 2);
        double tw = 0;
        for (String l : lines) tw = Math.max(tw, d.tw(l, 10.5));
        double ty = y + h + 12;
        d.rrect(x + 25, ty, tw + 24, lines.size() * 15 + 12, 0xF02D313A, 6);
        double yy = ty + 6;
        for (String l : lines) { d.text(l, x + 37, yy + 2, 0xFFF0F0F0, 10.5); yy += 15; }
    }
}
