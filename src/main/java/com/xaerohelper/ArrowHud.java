package com.xaerohelper;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Рисует стрелку над хотбаром по центру, указывающую на ближайший предмет. */
public final class ArrowHud {
    private static final int COLOR_FILL = 0xFFFFD23F;   // жёлтая стрелка
    private static final int COLOR_OUTLINE = 0xFF000000;

    private ArrowHud() {}

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        ModConfig cfg = XaeroHelperClient.CONFIG;
        if (!cfg.arrowEnabled || !XaeroHelperClient.isActive()) return;
        if (client.player == null || client.options.hudHidden) return;

        ItemEntity item = ItemTracker.getTarget();
        if (item == null) return;

        float delta = tickCounter.getTickProgress(false);
        Vec3d me = client.player.getLerpedPos(delta);
        Vec3d it = item.getLerpedPos(delta);
        double dx = it.x - me.x;
        double dz = it.z - me.z;

        // Угол на цель в системе yaw Minecraft (0 = юг, +90 = запад)
        float targetYaw = (float) (MathHelper.atan2(-dx, dz) * (180.0 / Math.PI));
        float rel = MathHelper.wrapDegrees(targetYaw - client.player.getYaw(delta));

        int cx = ctx.getScaledWindowWidth() / 2;
        int cy = ctx.getScaledWindowHeight() - 22 - cfg.arrowYOffset;
        float scale = cfg.arrowScale / 100f;

        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(cx, cy);
        m.scale(scale, scale);
        m.rotate((float) Math.toRadians(rel));
        drawArrow(ctx, COLOR_OUTLINE, 1);
        drawArrow(ctx, COLOR_FILL, 0);
        m.popMatrix();

        if (cfg.arrowShowText) {
            TextRenderer tr = client.textRenderer;
            double dist = Math.sqrt(dx * dx + (it.y - me.y) * (it.y - me.y) + dz * dz);
            String name = item.getStack().getName().getString();
            int count = item.getStack().getCount();
            String line = name + (count > 1 ? " x" + count : "") + " — " + Math.round(dist) + " м";
            int extra = ItemTracker.getCountInRange() - 1;
            if (extra > 0) line += "  (+" + extra + ")";
            int textY = cy - Math.round(12 * scale) - 10;
            ctx.drawText(tr, line, cx - tr.getWidth(line) / 2, textY, 0xFFFFFFFF, true);
        }
    }

    /**
     * Стрелка, направленная вверх (вперёд), центр в (0,0).
     * grow > 0 — рисуем увеличенную версию для чёрной обводки.
     */
    private static void drawArrow(DrawContext ctx, int color, int g) {
        // Древко
        ctx.fill(-2 - g, -2 - g, 2 + g, 10 + g, color);
        // Наконечник: треугольник из горизонтальных полосок
        int headHeight = 8;
        for (int i = 0; i < headHeight; i++) {
            int half = i + 1;
            int y = -10 + i;
            ctx.fill(-half - g, y - (i == 0 ? g : 0), half + g, y + 1 + (i == headHeight - 1 ? g : 0), color);
        }
    }
}
