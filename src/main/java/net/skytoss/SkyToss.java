package net.skytoss;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

public class SkyToss implements ClientModInitializer {

    private static KeyMapping key;

    // 0 = ничего не делаем, 1 = жемчуг брошен, ждём заряд ветра, 2 = возвращаем всё как было
    private int step = 0;
    private int savedSlot;
    private float savedPitch;
    private int windSlot;

    // Задержка между жемчугом и зарядом ветра (в тиках, 1 тик = 50 мс)
    private static final int DELAY_TICKS = 4;
    private int wait = 0;

    @Override
    public void onInitializeClient() {
        key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.skytoss.toss",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_R,               // по умолчанию R, меняется в Настройки → Управление
                KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null) {
            step = 0;
            return;
        }
        Inventory inv = player.getInventory();

        switch (step) {
            case 0 -> {
                if (!key.consumeClick() || mc.screen != null) return;
                while (key.consumeClick()) { } // не копим нажатия

                int pearlSlot = findInHotbar(inv, Items.ENDER_PEARL);
                windSlot = findInHotbar(inv, Items.WIND_CHARGE);
                if (pearlSlot < 0 || windSlot < 0) return;
                if (player.getCooldowns().isOnCooldown(inv.getItem(pearlSlot))) return;

                savedSlot = inv.getSelectedSlot();
                savedPitch = player.getXRot();

                // 1) жемчуг строго вверх
                player.setXRot(-90.0F);
                inv.setSelectedSlot(pearlSlot);
                mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                wait = DELAY_TICKS;
                step = 1;
            }
            case 1 -> {
                // держим взгляд вверх, пока идёт задержка
                player.setXRot(-90.0F);
                if (--wait > 0) return;
                // 2) заряд ветра строго вверх
                inv.setSelectedSlot(windSlot);
                mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                step = 2;
            }
            case 2 -> {
                // 3) возвращаем слот и взгляд
                inv.setSelectedSlot(savedSlot);
                player.setXRot(savedPitch);
                step = 0;
            }
            default -> step = 0;
        }
    }

    private static int findInHotbar(Inventory inv, Item item) {
        for (int i = 0; i < 9; i++) {
            if (inv.getItem(i).is(item)) return i;
        }
        return -1;
    }
}
