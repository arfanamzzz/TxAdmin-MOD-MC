package dev.txadmin.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.lang.reflect.Method;

/** Teks berukuran bebas. Memakai refleksi pada pose() agar tidak bergantung pada nama kelas Minecraft 26.x. */
public final class Txt {
    private Txt() { }

    private static boolean tried = false, ok = false;
    private static Method pose, push, pop, translate, scale;

    private static boolean init(GuiGraphicsExtractor g) {
        if (tried) return ok;
        tried = true;
        try {
            pose = g.getClass().getMethod("pose");
            Class<?> pc = pose.getReturnType();
            push = pc.getMethod("pushMatrix");
            pop = pc.getMethod("popMatrix");
            translate = pc.getMethod("translate", float.class, float.class);
            scale = pc.getMethod("scale", float.class, float.class);
            ok = true;
        } catch (Throwable t) { ok = false; }
        return ok;
    }

    public static void draw(GuiGraphicsExtractor g, Font f, String text, int x, int y, int color, float s) {
        if (Math.abs(s - 1f) < 0.03f || !init(g)) { g.text(f, text, x, y, color, false); return; }
        Object p = null;
        try {
            p = pose.invoke(g);
            push.invoke(p);
            try {
                translate.invoke(p, (float) x, (float) y);
                scale.invoke(p, s, s);
                g.text(f, text, 0, 0, color, false);
            } finally {
                pop.invoke(p);
            }
        } catch (Throwable t) {
            ok = false;
            g.text(f, text, x, y, color, false);
        }
    }
}
