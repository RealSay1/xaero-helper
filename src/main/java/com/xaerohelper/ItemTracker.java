package com.xaerohelper;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;

/**
 * Ищет ближайший лежащий предмет в радиусе миникарты
 * (те же предметы, что Xaero's Minimap рисует на радаре).
 */
public final class ItemTracker {
    private static ItemEntity target;
    private static int countInRange;

    private ItemTracker() {}

    public static void tick(MinecraftClient client) {
        target = null;
        countInRange = 0;
        if (client.world == null || client.player == null || !XaeroHelperClient.CONFIG.arrowEnabled) return;

        double r = XaeroHelperClient.CONFIG.radius;
        double r2 = r * r;
        double best = Double.MAX_VALUE;
        double px = client.player.getX(), pz = client.player.getZ();

        for (Entity e : client.world.getEntities()) {
            if (!(e instanceof ItemEntity item) || item.isRemoved()) continue;
            double dx = item.getX() - px, dz = item.getZ() - pz;
            double d2 = dx * dx + dz * dz; // миникарта плоская — считаем по горизонтали
            if (d2 > r2) continue;
            countInRange++;
            if (d2 < best) {
                best = d2;
                target = item;
            }
        }
    }

    public static void clear() {
        target = null;
        countInRange = 0;
    }

    public static ItemEntity getTarget() {
        return target != null && !target.isRemoved() ? target : null;
    }

    public static int getCountInRange() {
        return countInRange;
    }
}
