package net.skytoss;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class SkyToss implements ClientModInitializer {

    private static KeyMapping key;

    /** Задержка между жемчугом и зарядом ветра: 5 тиков = 0,25 сек. */
    private static final int DELAY_TICKS = 5;

    /** Скорость заряда ветра (блоков за тик) в ванилле. */
    private static final double WIND_SPEED = 1.5;

    // 0 = ждём кнопку, 1 = жемчуг брошен, ждём и кидаем заряд
    private int step = 0;
    private int wait = 0;
    private int savedSlot;
    private float savedYaw;
    private float savedPitch;
    private int windSlot;

    @Override
    public void onInitializeClient() {
        key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.skytoss.toss",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_R,               // меняется в Настройки → Управление
                KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || mc.level == null) {
            step = 0;
            return;
        }
        Inventory inv = player.getInventory();

        switch (step) {
            case 0 -> {
                if (!key.consumeClick() || mc.screen != null) return;
                while (key.consumeClick()) { }

                int pearlSlot = findInHotbar(inv, Items.ENDER_PEARL);
                windSlot = findInHotbar(inv, Items.WIND_CHARGE);
                if (pearlSlot < 0 || windSlot < 0) return;
                if (player.getCooldowns().isOnCooldown(inv.getItem(pearlSlot))) return;
                if (player.getCooldowns().isOnCooldown(inv.getItem(windSlot))) return;

                savedSlot = inv.getSelectedSlot();
                savedYaw = player.getYRot();
                savedPitch = player.getXRot();

                // 1) жемчуг строго вверх
                player.setXRot(-90.0F);
                inv.setSelectedSlot(pearlSlot);
                mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);

                wait = DELAY_TICKS;
                step = 1;
            }
            case 1 -> {
                player.setXRot(-90.0F);           // всё время ожидания смотрим вверх
                if (--wait > 0) return;

                // 2) ищем свой жемчуг и целимся зарядом ветра точно в него
                Entity pearl = findOwnPearl(mc, player);
                if (pearl != null) {
                    aimAt(player, interceptPoint(mc, player, pearl));
                }
                inv.setSelectedSlot(windSlot);
                mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);

                // 3) сразу после броска возвращаем взгляд и слот
                player.setYRot(savedYaw);
                player.setXRot(savedPitch);
                inv.setSelectedSlot(savedSlot);
                step = 0;
            }
            default -> step = 0;
        }
    }

    /** Самый свежий эндер-жемчуг рядом с игроком (тот, что мы только что кинули). */
    private static Entity findOwnPearl(Minecraft mc, LocalPlayer player) {
        Entity best = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e.getType() != EntityType.ENDER_PEARL) continue;
            if (e.tickCount > DELAY_TICKS + 10) continue;          // старые не трогаем
            if (e.distanceToSqr(player) > 40 * 40) continue;
            if (best == null || e.tickCount < best.tickCount) best = e;
        }
        return best;
    }

    /**
     * Предсказываем полёт жемчуга (гравитация 0.03, сопротивление 0.99)
     * и ищем точку, куда заряд ветра долетит ровно в тот же тик, что и жемчуг.
     */
    private static Vec3 interceptPoint(Minecraft mc, LocalPlayer player, Entity pearl) {
        Vec3 start = player.getEyePosition();

        // пинг: на сервере жемчуг уже дальше, чем мы видим, а заряд появится позже
        int lag = 0;
        if (mc.getConnection() != null) {
            var info = mc.getConnection().getPlayerInfo(player.getUUID());
            if (info != null) lag = Math.min(20, Math.round(info.getLatency() / 50.0F));
        }
        Vec3 pm = player.getDeltaMovement();
        Vec3 shooterVel = new Vec3(pm.x, player.onGround() ? 0.0 : pm.y, pm.z);

        Vec3 pos = pearl.position();
        Vec3 vel = pearl.getDeltaMovement();

        Vec3 bestTarget = pos;
        double bestErr = Double.MAX_VALUE;

        // прокручиваем жемчуг вперёд на время пинга
        for (int i = 0; i < lag; i++) {
            pos = pos.add(vel);
            vel = vel.scale(0.99).add(0.0, -0.03, 0.0);
        }

        for (int k = 1; k <= 60; k++) {
            // порядок как в ванилле: движение, сопротивление, гравитация
            pos = pos.add(vel);
            vel = vel.scale(0.99).add(0.0, -0.03, 0.0);

            // куда должен лететь сам заряд с учётом того, что к нему добавится скорость игрока
            Vec3 need = pos.subtract(start).subtract(shooterVel.scale(k));
            double err = Math.abs(need.length() - WIND_SPEED * k);
            if (err < bestErr) {
                bestErr = err;
                bestTarget = start.add(need);
            }
        }
        return bestTarget;
    }

    private static void aimAt(LocalPlayer player, Vec3 target) {
        Vec3 d = target.subtract(player.getEyePosition());
        double horiz = Math.sqrt(d.x * d.x + d.z * d.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, horiz));
        player.setYRot(yaw);
        player.setXRot(pitch);
    }

    private static int findInHotbar(Inventory inv, Item item) {
        for (int i = 0; i < 9; i++) {
            if (inv.getItem(i).is(item)) return i;
        }
        return -1;
    }
}
