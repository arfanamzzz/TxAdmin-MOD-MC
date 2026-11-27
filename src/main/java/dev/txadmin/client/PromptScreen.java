package dev.txadmin.client;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;

import java.util.List;
import java.util.function.Consumer;

/** Kotak ketik di tengah layar, meniru dialog txAdmin (judul teal, deskripsi, kolom bergaris bawah, CANCEL / SUBMIT). */
public final class PromptScreen extends TxBase {
    private final Screen parent;
    private final String title, desc, placeholder, initial;
    private final int max;
    private final Consumer<String> onSubmit;
    private final Runnable afterClose;
    private EditBox box;
    private boolean sent = false;
    private List<String> lines = List.of();
    private double bx, by, bw = 430, bh, inputY, btnY;

    public PromptScreen(Screen parent, String title, String desc, String placeholder, String initial, int max,
                        Consumer<String> onSubmit, Runnable afterClose) {
        super(title);
        this.parent = parent;
        this.title = title;
        this.desc = desc;
        this.placeholder = placeholder;
        this.initial = initial == null ? "" : initial;
        this.max = max;
        this.onSubmit = onSubmit;
        this.afterClose = afterClose;
    }

    @Override
    protected void build() {
        lines = new Dc(null, this.font, this.width).wrap(desc, bw - 40, 11, 3);
        double descTop = 48;
        inputY = descTop + lines.size() * 14 + 14;
        btnY = inputY + 24 + 18;
        bh = btnY + 34;
        bx = (1366 - bw) / 2;
        by = (h - bh) / 2;
        box = edit(bx + 46, by + inputY + 2, bw - 80, 20, placeholder, max, false);
        box.setValue(initial);
        this.setInitialFocus(box);
        hit(bx + bw - 176, by + btnY, 78, 28, this::leave);
        hit(bx + bw - 92, by + btnY, 78, 28, this::submit);
    }

    private void submit() {
        String v = box.getValue().trim();
        if (v.isEmpty()) { Hud.toast("error", "Type something first"); return; }
        if (sent) return;
        sent = true;
        onSubmit.accept(v);
        leave();
    }

    private void leave() {
        Sfx.play("back");
        this.minecraft.setScreenAndShow(parent);
        if (afterClose != null) afterClose.run();
    }

    @Override protected void onEnter() { submit(); }

    @Override
    protected void drawBack(Dc d, int mx, int my) {
        d.rrect(bx, by, bw, bh, 0xF52B3438, 8);
        d.text(title, bx + 20, by + 18, TEAL, 16);
        double ty = by + 48;
        for (String l : lines) { d.text(l, bx + 20, ty, 0xFFC5CDD0, 11); ty += 14; }
        d.bits(Icons.PENCIL, bx + 22, by + inputY + 6, 1.7, 0xFFB0BEC5);
        d.fill(bx + 20, by + inputY + 26, bw - 40, 2, TEAL);
    }

    @Override
    protected void drawFront(Dc d, int mx, int my) {
        d.textMid("CANCEL", bx + bw - 137, by + btnY + 14, 0xFFC5CDD0, 11);
        d.textMid("SUBMIT", bx + bw - 53, by + btnY + 14, TEAL, 11);
    }
}
