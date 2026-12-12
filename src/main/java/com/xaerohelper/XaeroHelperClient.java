package com.xaerohelper;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class XaeroHelperClient implements ClientModInitializer {
    public static final String MOD_ID = "xaerohelper";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ModConfig CONFIG;

    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));

    private static KeyBinding toggleArrowKey;
    private static KeyBinding toggleTraderKey;
    private static KeyBinding openSettingsKey;

    @Override
    public void onInitializeClient() {
        CONFIG = ModConfig.load();

        toggleArrowKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.xaerohelper.toggle_arrow", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORY));
        toggleTraderKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.xaerohelper.toggle_trader", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY));
        openSettingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.xaerohelper.open_settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            handleKeys(client);
            if (isActive()) {
                ItemTracker.tick(client);
                TraderDetector.tick(client);
            } else {
                ItemTracker.clear();
            }
        });

        // Рисуем стрелку сразу после хотбара
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
                Identifier.of(MOD_ID, "item_arrow"), ArrowHud::render);
    }

    /** Мод работает, только если стоит миникарта Xaero (или проверка отключена). */
    public static boolean isActive() {
        if (!CONFIG.requireXaero) return true;
        FabricLoader fl = FabricLoader.getInstance();
        return fl.isModLoaded("xaerominimap") || fl.isModLoaded("xaerominimapfair");
    }

    private static void handleKeys(MinecraftClient client) {
        while (toggleArrowKey.wasPressed()) {
            CONFIG.arrowEnabled = !CONFIG.arrowEnabled;
            CONFIG.save();
            notify(client, "Стрелка к предметам: ", CONFIG.arrowEnabled);
        }
        while (toggleTraderKey.wasPressed()) {
            CONFIG.traderAlertEnabled = !CONFIG.traderAlertEnabled;
            CONFIG.save();
            notify(client, "Оповещение о торговце: ", CONFIG.traderAlertEnabled);
        }
        while (openSettingsKey.wasPressed()) {
            client.setScreen(new SettingsScreen(client.currentScreen));
        }
    }

    private static void notify(MinecraftClient client, String what, boolean on) {
        if (client.player == null) return;
        client.player.sendMessage(Text.literal(what)
                .append(on ? Text.literal("ВКЛ").formatted(Formatting.GREEN)
                           : Text.literal("ВЫКЛ").formatted(Formatting.RED)), true);
    }
}
