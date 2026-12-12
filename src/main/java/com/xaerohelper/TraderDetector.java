package com.xaerohelper;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Когда на миникарте появляется «Манекен» (сущность mannequin или
 * сущность, в имени которой есть слово из настроек) — пишет «Вы нашли торговца!».
 */
public final class TraderDetector {
    /** Кто сейчас в радиусе (чтобы не спамить каждый тик) */
    private static final Set<UUID> inRange = new HashSet<>();
    /** Когда последний раз оповещали о конкретном торговце */
    private static final Map<UUID, Long> lastAlert = new HashMap<>();

    private TraderDetector() {}

    public static void tick(MinecraftClient client) {
        ModConfig cfg = XaeroHelperClient.CONFIG;
        if (client.world == null || client.player == null) {
            inRange.clear();
            return;
        }
        if (!cfg.traderAlertEnabled) {
            inRange.clear();
            return;
        }

        double r2 = (double) cfg.radius * cfg.radius;
        double px = client.player.getX(), pz = client.player.getZ();
        Set<UUID> now = new HashSet<>();

        for (Entity e : client.world.getEntities()) {
            if (e == client.player || !isTrader(e, cfg)) continue;
            double dx = e.getX() - px, dz = e.getZ() - pz;
            if (dx * dx + dz * dz > r2) continue;

            UUID id = e.getUuid();
            now.add(id);
            if (!inRange.contains(id)) {
                long t = System.currentTimeMillis();
                Long last = lastAlert.get(id);
                if (last == null || t - last >= cfg.traderCooldownSec * 1000L) {
                    lastAlert.put(id, t);
                    alert(client, e, Math.sqrt(dx * dx + dz * dz));
                }
            }
        }
        inRange.clear();
        inRange.addAll(now);
    }

    private static boolean isTrader(Entity e, ModConfig cfg) {
        Identifier typeId = Registries.ENTITY_TYPE.getId(e.getType());
        if (typeId != null && typeId.getPath().equals("mannequin")) return true;

        String word = cfg.traderWord == null ? "" : cfg.traderWord.trim().toLowerCase(Locale.ROOT);
        if (word.isEmpty()) return false;
        String name = e.getName().getString().toLowerCase(Locale.ROOT);
        if (name.contains(word)) return true;
        Text custom = e.getCustomName();
        return custom != null && custom.getString().toLowerCase(Locale.ROOT).contains(word);
    }

    private static void alert(MinecraftClient client, Entity e, double dist) {
        ModConfig cfg = XaeroHelperClient.CONFIG;
        Text msg = Text.literal("[Xaero Helper] ").formatted(Formatting.GRAY)
                .append(Text.literal("Вы нашли торговца! ").formatted(Formatting.GOLD, Formatting.BOLD))
                .append(Text.literal("(" + Math.round(dist) + " м, X: " + (int) e.getX()
                        + " Z: " + (int) e.getZ() + ")").formatted(Formatting.YELLOW));
        client.inGameHud.getChatHud().addMessage(msg);

        if (cfg.traderTitle) {
            client.inGameHud.setTitleTicks(5, 50, 10);
            client.inGameHud.setTitle(Text.literal("Вы нашли торговца!").formatted(Formatting.GOLD));
            client.inGameHud.setSubtitle(Text.literal(Math.round(dist) + " м").formatted(Formatting.YELLOW));
        }
        if (cfg.traderSound) {
            client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f));
        }
    }
}
