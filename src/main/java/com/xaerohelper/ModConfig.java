package com.xaerohelper;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Настройки мода. Хранятся в config/xaerohelper.json */
public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("xaerohelper.json");

    /** Показывать стрелку к предметам */
    public boolean arrowEnabled = true;
    /** Показывать название предмета и расстояние над стрелкой */
    public boolean arrowShowText = true;
    /** Насколько выше хотбара рисовать стрелку (в пикселях GUI) */
    public int arrowYOffset = 40;
    /** Размер стрелки (масштаб в процентах) */
    public int arrowScale = 150;

    /** Оповещать о торговце (манекене) */
    public boolean traderAlertEnabled = true;
    /** Показывать оповещение крупным текстом по центру экрана */
    public boolean traderTitle = true;
    /** Звук при оповещении */
    public boolean traderSound = true;
    /** Слово в имени сущности, по которому ищем торговца */
    public String traderWord = "манекен";
    /** Повторное оповещение о том же торговце не чаще чем раз в N секунд */
    public int traderCooldownSec = 60;

    /** Радиус в блоках — подгоните под зум вашей миникарты Xaero */
    public int radius = 64;
    /** Работать только если установлен Xaero's Minimap */
    public boolean requireXaero = true;

    public static ModConfig load() {
        try {
            if (Files.exists(FILE)) {
                try (Reader r = Files.newBufferedReader(FILE)) {
                    ModConfig c = GSON.fromJson(r, ModConfig.class);
                    if (c != null) return c;
                }
            }
        } catch (Exception e) {
            XaeroHelperClient.LOGGER.warn("Не удалось прочитать конфиг, использую стандартный", e);
        }
        ModConfig c = new ModConfig();
        c.save();
        return c;
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE)) {
                GSON.toJson(this, w);
            }
        } catch (Exception e) {
            XaeroHelperClient.LOGGER.warn("Не удалось сохранить конфиг", e);
        }
    }
}
