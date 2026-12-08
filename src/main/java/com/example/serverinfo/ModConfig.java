package com.example.serverinfo;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import com.mojang.blaze3d.platform.InputConstants;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("sris.json");

    public static ModConfig INSTANCE = new ModConfig();

    // Общие
    public boolean technicalMode = false;
    public String language = "auto";             // "auto", "ru", "en"
    public String pluginSort = "accuracy";       // "accuracy", "alphabet"
    public boolean hideIp = false;               // Скрыть IP-адрес (Streamer Mode)
    public boolean fastTps = false;              // true = быстро (2 сек), false = плавно (10 сек)
    public boolean copyJson = false;             // true = JSON, false = Текст
    public Set<String> hiddenRows = new HashSet<>(); // Ключи скрытых строк таблицы

    // Интерфейс
    public String theme = "classic";             // classic, sodium, oled, newyear, amethyst, modrinth, sunset, ruby
    public boolean compactRows = false;
    public boolean hideMainMenuButton = false;   // Скрыть кнопку Changelog в главном меню

    // Кнопка в меню паузы
    public boolean hidePauseButton = false;
    public String pauseButtonPos = "top_right";  // top_right, top_left, bottom_left, bottom_right
    public float pauseButtonAlpha = 1.0f;
    public String pauseButtonText = "SRIs";
    public int openKeyCode = InputConstants.UNKNOWN.getValue();
    public int pluginsKeyCode = InputConstants.UNKNOWN.getValue();


    public static void load() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                String json = Files.readString(CONFIG_PATH);
                ModConfig loaded = GSON.fromJson(json, ModConfig.class);
                if (loaded != null) {
                    if (loaded.pauseButtonText == null) loaded.pauseButtonText = "SRIs";
                    if (loaded.pauseButtonPos == null) loaded.pauseButtonPos = "top_right";
                    if (loaded.pluginSort == null) loaded.pluginSort = "accuracy";
                    if (loaded.theme == null) loaded.theme = "classic";
                    if (loaded.language == null) loaded.language = "auto";
                    if (loaded.hiddenRows == null) loaded.hiddenRows = new HashSet<>();
                    INSTANCE = loaded;
                }
            } else {
                save();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(INSTANCE));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public ModConfig copy() {
        ModConfig c = new ModConfig();
        c.technicalMode = this.technicalMode;
        c.language = this.language;
        c.pluginSort = this.pluginSort;
        c.hideIp = this.hideIp;
        c.fastTps = this.fastTps;
        c.copyJson = this.copyJson;
        c.hiddenRows = new HashSet<>(this.hiddenRows);
        c.theme = this.theme;
        c.compactRows = this.compactRows;
        c.hideMainMenuButton = this.hideMainMenuButton;
        c.hidePauseButton = this.hidePauseButton;
        c.pauseButtonPos = this.pauseButtonPos;
        c.pauseButtonAlpha = this.pauseButtonAlpha;
        c.pauseButtonText = this.pauseButtonText;
        c.openKeyCode = this.openKeyCode;
        c.pluginsKeyCode = this.pluginsKeyCode;
        return c;
    }

    public void applyFrom(ModConfig other) {
        this.technicalMode = other.technicalMode;
        this.language = other.language;
        this.pluginSort = other.pluginSort;
        this.hideIp = other.hideIp;
        this.fastTps = other.fastTps;
        this.copyJson = other.copyJson;
        this.hiddenRows = new HashSet<>(other.hiddenRows);
        this.theme = other.theme;
        this.compactRows = other.compactRows;
        this.hideMainMenuButton = other.hideMainMenuButton;
        this.hidePauseButton = other.hidePauseButton;
        this.pauseButtonPos = other.pauseButtonPos;
        this.pauseButtonAlpha = other.pauseButtonAlpha;
        this.pauseButtonText = other.pauseButtonText;
        this.openKeyCode = other.openKeyCode;
        this.pluginsKeyCode = other.pluginsKeyCode;
    }

    public int getAccentColor() {
        return switch (theme) {
            case "sodium" -> 0xFF38E5B8;
            case "oled" -> 0xFFFFFFFF;
            case "newyear" -> 0xFFE63946;
            case "amethyst" -> 0xFFC77DFF;
            case "modrinth" -> 0xFF1BD96A;  // Фирменный зелёный Modrinth
            case "sunset" -> 0xFFFF8C42;    // Тёплый закатный оранжевый
            case "ruby" -> 0xFFFF3B5C;      // Рубиновый алый
            default -> 0xFFFFAA00;          // Классика
        };
    }

    public int getTitleColor() {
        return switch (theme) {
            case "newyear" -> 0xFFFFFFFF;
            default -> getAccentColor();
        };
    }

    public int getBorderColor() {
        return switch (theme) {
            case "newyear" -> 0xFFE6EEF5;
            case "modrinth" -> 0xFF234E36;
            case "sunset" -> 0xFF7A4438;
            case "ruby" -> 0xFF7A2436;
            default -> 0xFF555555;
        };
    }

    public int getWindowBgColor() {
        return switch (theme) {
            case "sodium" -> 0xCC0D1117;
            case "oled" -> 0xFA000000;
            case "newyear" -> 0xEE0D2218;
            case "amethyst" -> 0xEE160D24;
            case "modrinth" -> 0xEE0F1115;
            case "sunset" -> 0xEE181020;
            case "ruby" -> 0xEE180D11;
            default -> 0xEE141414;
        };
    }

    public int getHeaderBgColor() {
        return switch (theme) {
            case "sodium" -> 0xDD161B22;
            case "oled" -> 0xFF0A0A0A;
            case "newyear" -> 0xFFD92638;
            case "amethyst" -> 0xFF2D1846;
            case "modrinth" -> 0xFF16181C;
            case "sunset" -> 0xFF2D1B36;
            case "ruby" -> 0xFF38121B;
            default -> 0xFF2B2B2B;
        };
    }

        // Окраска самой таблицы для всех 8 тем
    public int getTableBgColor() {
        return switch (theme) {
            case "sodium" -> 0xFF132024;
            case "oled" -> 0xFF080808;
            case "newyear" -> 0xFF132E21;
            case "amethyst" -> 0xFF211336;
            case "modrinth" -> 0xFF13221A;
            case "sunset" -> 0xFF26172E;
            case "ruby" -> 0xFF291118;
            default -> 0xFF211E18; // Классика
        };
    }
}

