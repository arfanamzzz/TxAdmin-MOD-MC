package dev.txadmin.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public final class Net {
    private Net() { }

    public static void send(String msg) {
        if (Minecraft.getInstance().getConnection() == null) return;
        ClientPlayNetworking.send(new TxPayload(msg));
    }

    /** Salin teks ke clipboard (lewat refleksi agar tidak bergantung pada nama kelas Minecraft 26.x). */
    private static void copy(String text) {
        try {
            Minecraft mc = Minecraft.getInstance();
            Object kh = Minecraft.class.getField("keyboardHandler").get(mc);
            kh.getClass().getMethod("setClipboard", String.class).invoke(kh, text);
        } catch (Throwable ignored) { }
    }

    /** Pesan dari server. */
    public static void handle(String msg) {
        int i = msg.indexOf('|');
        String cmd = i < 0 ? msg : msg.substring(0, i);
        String rest = i < 0 ? "" : msg.substring(i + 1);
        Minecraft mc = Minecraft.getInstance();
        switch (cmd) {
            case "toast" -> {
                int j = rest.indexOf('|');
                if (j > 0) Hud.toast(rest.substring(0, j), rest.substring(j + 1));
            }
            case "state" -> State.parseState(rest);
            case "players" -> State.parsePlayers(rest);
            case "info" -> State.parseInfo(rest);
            case "hist" -> State.parseHist(rest);
            case "console" -> State.parseConsole(rest);
            case "sound" -> Sfx.play(rest);
            case "clip" -> { copy(rest); Hud.toast("success", "Coordinates copied: " + rest); }
            case "announce" -> {
                String[] s = rest.split("\\|", 3);
                if (s.length == 3) Hud.announce(s[0], s[1], s[2]);
            }
            case "warn" -> {
                String[] s = rest.split("\\|", 3);
                if (s.length == 3) {
                    int sec = 10;
                    try { sec = Integer.parseInt(s[0]); } catch (NumberFormatException ignored) { }
                    Hud.warn(sec, s[1], s[2]);
                }
            }
            case "warnend" -> Hud.warnEnd();
            case "open" -> {
                mc.setScreenAndShow(null);
                MainMenu.open();
            }
            default -> { }
        }
    }
}
