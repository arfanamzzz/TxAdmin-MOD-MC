package dev.txadmin.client;

import java.util.ArrayList;
import java.util.List;

/** Data terakhir dari server. */
public final class State {
    private State() { }

    public record Row(int id, String name, int dist, int hp, boolean admin) { }
    public record Log(String cat, String time, String actor, String text) { }

    // status
    public static String mode = "normal";
    public static boolean ids = false;
    public static int version = 0;
    public static List<String> durs = new ArrayList<>(List.of("30m", "1h", "1d", "7d", "perm"));

    // daftar pemain
    public static List<Row> players = new ArrayList<>();
    public static int online = 0, max = 0, playersVersion = 0;

    // info + riwayat satu pemain
    public static int infoId = -1, infoVersion = 0;
    public static String infoName = "", session = "", played = "", joined = "", uuid = "", ip = "", note = "";
    public static int histId = -1, histVersion = 0;
    public static List<String> history = new ArrayList<>();

    // console
    public static String tps = "", server = "";
    public static boolean restart = false, whitelist = false;
    public static List<Log> logs = new ArrayList<>();
    public static int consoleVersion = 0;

    /** mode=noclip;ids=1;durs=30m,1h */
    public static void parseState(String s) {
        for (String part : s.split(";")) {
            String[] kv = part.split("=", 2);
            if (kv.length < 2) continue;
            switch (kv[0]) {
                case "mode" -> mode = kv[1];
                case "ids" -> ids = kv[1].equals("1");
                case "durs" -> { if (!kv[1].isBlank()) durs = new ArrayList<>(List.of(kv[1].split(","))); }
                default -> { }
            }
        }
        version++;
    }

    /** online|max|id,name,dist,hp,adm;... */
    public static void parsePlayers(String rest) {
        String[] s = rest.split("\\|", 3);
        if (s.length < 3) return;
        try { online = Integer.parseInt(s[0]); max = Integer.parseInt(s[1]); } catch (NumberFormatException ignored) { }
        List<Row> l = new ArrayList<>();
        for (String row : s[2].split(";")) {
            String[] f = row.split(",");
            if (f.length < 5) continue;
            try { l.add(new Row(Integer.parseInt(f[0]), f[1], Integer.parseInt(f[2]), Integer.parseInt(f[3]), f[4].equals("1"))); }
            catch (NumberFormatException ignored) { }
        }
        players = l;
        playersVersion++;
    }

    /** id|name|session|played|joined|uuid|ip|note */
    public static void parseInfo(String rest) {
        String[] s = rest.split("\\|", 8);
        if (s.length < 8) return;
        try { infoId = Integer.parseInt(s[0]); } catch (NumberFormatException e) { return; }
        infoName = s[1]; session = s[2]; played = s[3]; joined = s[4]; uuid = s[5]; ip = s[6]; note = s[7];
        infoVersion++;
    }

    /** id|baris1\u0001baris2... */
    public static void parseHist(String rest) {
        String[] s = rest.split("\\|", 2);
        if (s.length < 2) return;
        try { histId = Integer.parseInt(s[0]); } catch (NumberFormatException e) { return; }
        List<String> l = new ArrayList<>();
        for (String line : s[1].split("\u0001")) if (!line.isBlank()) l.add(line);
        history = l;
        histVersion++;
    }

    /** tps|online|max|restart|whitelist|cat\u0002waktu\u0002pelaku\u0002teks \u0001 ... */
    public static void parseConsole(String rest) {
        String[] s = rest.split("\\|", 6);
        if (s.length < 6) return;
        tps = s[0];
        server = s[1] + "/" + s[2];
        restart = s[3].equals("1");
        whitelist = s[4].equals("1");
        List<Log> l = new ArrayList<>();
        for (String line : s[5].split("\u0001")) {
            String[] f = line.split("\u0002", 4);
            if (f.length == 4) l.add(new Log(f[0], f[1], f[2], f[3]));
        }
        logs = l;
        consoleVersion++;
    }
}
