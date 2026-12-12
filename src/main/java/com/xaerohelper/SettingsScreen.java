package com.xaerohelper;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Экран настроек мода (открывается клавишей, по умолчанию O). */
public class SettingsScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget wordField;

    public SettingsScreen(Screen parent) {
        super(Text.literal("Xaero Helper — настройки"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ModConfig c = XaeroHelperClient.CONFIG;
        int w = 150, h = 20, gap = 4;
        int left = this.width / 2 - w - gap / 2;
        int right = this.width / 2 + gap / 2;
        int y = 40;

        // --- Стрелка ---
        toggle(left, y, w, h, "Стрелка к предметам", () -> c.arrowEnabled, v -> c.arrowEnabled = v);
        toggle(right, y, w, h, "Текст над стрелкой", () -> c.arrowShowText, v -> c.arrowShowText = v);
        y += h + gap;
        number(left, y, w, h, "Высота стрелки", () -> c.arrowYOffset, v -> c.arrowYOffset = v, 0, 200, 5, "");
        number(right, y, w, h, "Размер стрелки", () -> c.arrowScale, v -> c.arrowScale = v, 50, 400, 25, "%");
        y += h + gap * 3;

        // --- Торговец ---
        toggle(left, y, w, h, "Оповещение о торговце", () -> c.traderAlertEnabled, v -> c.traderAlertEnabled = v);
        toggle(right, y, w, h, "Надпись на экране", () -> c.traderTitle, v -> c.traderTitle = v);
        y += h + gap;
        toggle(left, y, w, h, "Звук", () -> c.traderSound, v -> c.traderSound = v);
        number(right, y, w, h, "Пауза повтора", () -> c.traderCooldownSec, v -> c.traderCooldownSec = v, 0, 600, 10, " с");
        y += h + gap + 12;

        wordField = new TextFieldWidget(this.textRenderer, left, y, w * 2 + gap, h, Text.literal("Слово"));
        wordField.setMaxLength(64);
        wordField.setText(c.traderWord);
        wordField.setChangedListener(s -> c.traderWord = s);
        addDrawableChild(wordField);
        y += h + gap * 3;

        // --- Общие ---
        number(left, y, w, h, "Радиус", () -> c.radius, v -> c.radius = v, 8, 512, 8, " бл.");
        toggle(right, y, w, h, "Только с Xaero", () -> c.requireXaero, v -> c.requireXaero = v);
        y += h + gap * 3;

        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(this.width / 2 - 100, y, 200, h).build());
    }

    private void toggle(int x, int y, int w, int h, String label, Supplier<Boolean> get, Consumer<Boolean> set) {
        ButtonWidget[] ref = new ButtonWidget[1];
        ref[0] = ButtonWidget.builder(toggleText(label, get.get()), b -> {
            set.accept(!get.get());
            ref[0].setMessage(toggleText(label, get.get()));
        }).dimensions(x, y, w, h).build();
        addDrawableChild(ref[0]);
    }

    private static Text toggleText(String label, boolean on) {
        return Text.literal(label + ": ").append(on
                ? Text.literal("ВКЛ").formatted(Formatting.GREEN)
                : Text.literal("ВЫКЛ").formatted(Formatting.RED));
    }

    /** Кнопки «−» и «+» с подписью значения между ними */
    private void number(int x, int y, int w, int h, String label, Supplier<Integer> get, Consumer<Integer> set,
                        int min, int max, int step, String unit) {
        int bw = 20;
        ButtonWidget[] mid = new ButtonWidget[1];
        mid[0] = ButtonWidget.builder(Text.literal(label + ": " + get.get() + unit), b -> {})
                .dimensions(x + bw, y, w - bw * 2, h).build();
        mid[0].active = false;

        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            set.accept(Math.max(min, get.get() - step));
            mid[0].setMessage(Text.literal(label + ": " + get.get() + unit));
        }).dimensions(x, y, bw, h).build());
        addDrawableChild(mid[0]);
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            set.accept(Math.min(max, get.get() + step));
            mid[0].setMessage(Text.literal(label + ": " + get.get() + unit));
        }).dimensions(x + w - bw, y, bw, h).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 15, 0xFFFFFFFF);
        if (wordField != null) {
            ctx.drawText(this.textRenderer, "Слово в имени торговца:", wordField.getX(), wordField.getY() - 10,
                    0xFFAAAAAA, true);
        }
    }

    @Override
    public void close() {
        XaeroHelperClient.CONFIG.save();
        if (this.client != null) this.client.setScreen(parent);
    }
}
