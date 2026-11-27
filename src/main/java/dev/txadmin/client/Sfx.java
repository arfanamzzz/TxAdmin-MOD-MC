package dev.txadmin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Suara milik mod (file .ogg di assets/txadmin/sounds, bukan suara bawaan Minecraft). */
public final class Sfx {
    private Sfx() { }

    public static void play(String name) {
        try {
            SoundEvent ev = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("txadmin", name));
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ev, 1.0f));
        } catch (Exception ignored) { }
    }
}
