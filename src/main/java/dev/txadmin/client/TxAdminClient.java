package dev.txadmin.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class TxAdminClient implements ClientModInitializer {
    // Cara resmi (docs Fabric 26.3): Type.KEYBOARD + kode tombol InputConstants.KEY_*
    // Tombol bawaan bisa diganti sendiri di Options > Controls > Key Binds > txAdmin
    private static KeyMapping key(String name, int code, KeyMapping.Category cat) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYBOARD, code, cat));
    }

    @Override
    public void onInitializeClient() {
        PayloadTypeRegistry.serverboundPlay().register(TxPayload.TYPE, TxPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TxPayload.TYPE, TxPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(TxPayload.TYPE,
                (payload, context) -> context.client().execute(() -> Net.handle(payload.data())));

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("txadmin", "hud"), Hud::render);

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            MainMenu.current = screen;
            ScreenEvents.remove(screen).register(s -> { if (MainMenu.current == s) MainMenu.current = null; });
        });

        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("txadmin", "main"));
        KeyMapping menu = key("key.txadmin.menu", InputConstants.KEY_HOME, cat);
        KeyMapping noclip = key("key.txadmin.noclip", InputConstants.KEY_END, cat);
        KeyMapping god = key("key.txadmin.god", InputConstants.KEY_PAGEUP, cat);
        KeyMapping heal = key("key.txadmin.heal", InputConstants.KEY_PAGEDOWN, cat);
        KeyMapping ids = key("key.txadmin.ids", InputConstants.KEY_INSERT, cat);
        MainMenu.up = key("key.txadmin.nav_up", InputConstants.KEY_UP, cat);
        MainMenu.down = key("key.txadmin.nav_down", InputConstants.KEY_DOWN, cat);
        MainMenu.left = key("key.txadmin.nav_left", InputConstants.KEY_LEFT, cat);
        MainMenu.right = key("key.txadmin.nav_right", InputConstants.KEY_RIGHT, cat);
        MainMenu.enter = key("key.txadmin.nav_enter", InputConstants.KEY_RETURN, cat);
        MainMenu.back = key("key.txadmin.nav_back", InputConstants.KEY_BACKSPACE, cat);
        MainMenu.tab = key("key.txadmin.nav_tab", InputConstants.KEY_TAB, cat);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) MainMenu.toggle();
            while (noclip.consumeClick()) Net.send("mode|" + ("noclip".equals(State.mode) ? "normal" : "noclip"));
            while (god.consumeClick()) Net.send("mode|" + ("god".equals(State.mode) ? "normal" : "god"));
            while (heal.consumeClick()) Net.send("heal|myself");
            while (ids.consumeClick()) Net.send("ids|toggle");
            MainMenu.tick(client);
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> { Hud.clear(); Net.send("hello"); });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { Hud.clear(); MainMenu.close(); });
    }
}
