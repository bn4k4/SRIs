package com.example.serverinfo;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public class SettingsScreen extends Screen {
    private final Screen parent;
    private final ModConfig backupConfig;

    private int selectedTab = 0; // 0 = Общие, 1 = Интерфейс
    private int hoveredOptionIndex = -1;
    private int listeningKeyTarget = 0; // 0 = нет, 1 = главное окно, 2 = плагины

    private final List<ListItem> items = new ArrayList<>();
    private EditBox pauseTextBox;

    private sealed interface ListItem permits HeaderItem, OptionItem, TextInputItem {}

    private record HeaderItem(String title) implements ListItem {}

    private record OptionItem(
        String name,
        String description,
        Supplier<String> valueGetter,
        BooleanSupplier isDefault,
        Runnable onToggle,
        Runnable onReset
    ) implements ListItem {}

    private record TextInputItem(
        String name,
        String description,
        BooleanSupplier isDefault,
        Runnable onReset
    ) implements ListItem {}

    public SettingsScreen(Screen parent) {
        super(Component.literal("SRIs — Settings"));
        this.parent = parent;
        this.backupConfig = ModConfig.INSTANCE.copy();
    }

    @Override
    protected void init() {
        rebuildUI();
    }

    @Override
    public void tick() {
        super.tick();
        if (listeningKeyTarget != 0 && this.minecraft != null) {
            if (InputConstants.isKeyDown(InputConstants.KEY_ESCAPE)) {
                if (listeningKeyTarget == 1) ModConfig.INSTANCE.openKeyCode = InputConstants.UNKNOWN.getValue();
                else if (listeningKeyTarget == 2) ModConfig.INSTANCE.pluginsKeyCode = InputConstants.UNKNOWN.getValue();
                listeningKeyTarget = 0;
                rebuildUI();
                return;
            }
            for (int key = 32; key <= 348; key++) {
                if (key == InputConstants.KEY_ESCAPE) continue;
                try {
                    if (InputConstants.isKeyDown(key)) {
                        if (listeningKeyTarget == 1) ModConfig.INSTANCE.openKeyCode = key;
                        else if (listeningKeyTarget == 2) ModConfig.INSTANCE.pluginsKeyCode = key;
                        listeningKeyTarget = 0;
                        rebuildUI();
                        return;
                    }
                } catch (Exception ignored) {}
            }
        }
    }

    private String getKeyName(int keyCode, boolean isListening) {
        if (isListening) return LangManager.tr("Нажмите клавишу...", "Press a key...");
        if (keyCode == InputConstants.UNKNOWN.getValue()) return LangManager.tr("Нет", "None");
        if (keyCode >= 32 && keyCode <= 96) {
            return String.valueOf((char) keyCode);
        }
        return switch (keyCode) {
            case 258 -> "TAB";
            case 340 -> "LSHIFT";
            case 341 -> "LCTRL";
            case 342 -> "LALT";
            case 344 -> "RSHIFT";
            case 345 -> "RCTRL";
            case 346 -> "RALT";
            default -> "KEY " + keyCode;
        };
    }

    private String getThemeDisplayName(String themeId) {
        return switch (themeId) {
            case "sodium" -> "Sodium";
            case "oled" -> LangManager.tr("Контраст", "OLED");
            case "newyear" -> LangManager.tr("Новогодний", "New Year");
            case "amethyst" -> LangManager.tr("Аметист", "Amethyst");
            case "modrinth" -> LangManager.tr("Модринт", "Modrinth");
            case "sunset" -> LangManager.tr("Закат", "Sunset");
            case "ruby" -> LangManager.tr("Рубин", "Ruby");
            default -> LangManager.tr("Классика", "Classic");
        };
    }

    private void rebuildUI() {
        this.clearWidgets();
        items.clear();
        pauseTextBox = null;
        ModConfig cfg = ModConfig.INSTANCE;

        if (selectedTab == 0) {
            // --- Вкладка: Общие ---
            items.add(new OptionItem(
                LangManager.tr("Режим отображения", "Display Mode"),
                LangManager.tr(
                    "Простой режим показывает понятные названия строк, а Технический — ключи протокола.",
                    "Simple mode shows readable labels, while Technical mode displays raw protocol keys."
                ),
                () -> cfg.technicalMode ? LangManager.tr("Техн.", "Technical") : LangManager.tr("Простой", "Simple"),
                () -> !cfg.technicalMode,
                () -> cfg.technicalMode = !cfg.technicalMode,
                () -> cfg.technicalMode = false
            ));

            items.add(new OptionItem(
                LangManager.tr("Язык интерфейса", "Language"),
                LangManager.tr(
                    "Выберите язык мода: Авто, Русский или English.",
                    "Choose mod language: Auto, Russian, or English."
                ),
                () -> switch (cfg.language) {
                    case "ru" -> "Русский";
                    case "en" -> "English";
                    default -> LangManager.tr("Авто", "Auto");
                },
                () -> "auto".equals(cfg.language),
                () -> cfg.language = switch (cfg.language) {
                    case "auto" -> "ru";
                    case "ru" -> "en";
                    default -> "auto";
                },
                () -> cfg.language = "auto"
            ));

            items.add(new OptionItem(
                LangManager.tr("Сортировка плагинов", "Plugin Sorting"),
                LangManager.tr(
                    "По точности — сначала [Точно], затем [По команде]. По алфавиту — строгий порядок A-Z.",
                    "By Accuracy — [Exact] first, then [By Cmd]. Alphabetical — strict A-Z order."
                ),
                () -> "alphabet".equals(cfg.pluginSort)
                    ? LangManager.tr("По алфавиту", "Alphabetical")
                    : LangManager.tr("По точности", "By Accuracy"),
                () -> "accuracy".equals(cfg.pluginSort),
                () -> cfg.pluginSort = "accuracy".equals(cfg.pluginSort) ? "alphabet" : "accuracy",
                () -> cfg.pluginSort = "accuracy"
            ));

            items.add(new OptionItem(
                LangManager.tr("Скрыть IP-адрес", "Hide Server IP"),
                LangManager.tr(
                    "Режим стримера: скрывает IP сервера в таблице и при копировании в буфер обмена.",
                    "Streamer mode: hides the server IP in the table and when copying to clipboard."
                ),
                () -> cfg.hideIp ? LangManager.tr("Вкл", "ON") : LangManager.tr("Выкл", "OFF"),
                () -> !cfg.hideIp,
                () -> cfg.hideIp = !cfg.hideIp,
                () -> cfg.hideIp = false
            ));

            items.add(new OptionItem(
                LangManager.tr("Видимость строк", "Row Visibility"),
                LangManager.tr(
                    "Открывает отдельное окно, где можно выключить или вернуть любую строку в таблице.",
                    "Opens a separate window to hide or show any individual row in the table."
                ),
                () -> (RowVisibilityScreen.ALL_ROWS.size() - cfg.hiddenRows.size()) + "/" + RowVisibilityScreen.ALL_ROWS.size(),
                () -> cfg.hiddenRows.isEmpty(),
                () -> {
                    if (this.minecraft != null) {
                        this.minecraft.gui.setScreen(new RowVisibilityScreen(this));
                    }
                },
                () -> cfg.hiddenRows.clear()
            ));

            items.add(new OptionItem(
                LangManager.tr("Формат копирования", "Copy Format"),
                LangManager.tr(
                    "Текст — аккуратный список для чата и Discord. JSON — структурированный формат для разработчиков.",
                    "Text — readable list for chat/Discord. JSON — structured format for developers."
                ),
                () -> cfg.copyJson ? "JSON" : LangManager.tr("Текст", "Text"),
                () -> !cfg.copyJson,
                () -> cfg.copyJson = !cfg.copyJson,
                () -> cfg.copyJson = false
            ));
        } else {
            // --- Вкладка: Интерфейс ---
            items.add(new OptionItem(
                LangManager.tr("Темы оформления", "UI Themes"),
                LangManager.tr(
                    "Открывает окно выбора темы оформления с предпросмотром.",
                    "Opens the UI theme selection screen with live preview."
                ),
                () -> getThemeDisplayName(cfg.theme),
                () -> "classic".equals(cfg.theme),
                () -> {
                    if (this.minecraft != null) {
                        this.minecraft.gui.setScreen(new ThemeSelectionScreen(this));
                    }
                },
                () -> cfg.theme = "classic"
            ));

            items.add(new OptionItem(
                LangManager.tr("Компактные строки", "Compact Rows"),
                LangManager.tr(
                    "Уменьшает высоту строк в главной таблице.",
                    "Reduces row height in the main table."
                ),
                () -> cfg.compactRows ? LangManager.tr("Вкл", "ON") : LangManager.tr("Выкл", "OFF"),
                () -> !cfg.compactRows,
                () -> cfg.compactRows = !cfg.compactRows,
                () -> cfg.compactRows = false
            ));

            items.add(new OptionItem(
                LangManager.tr("Кнопка в главном меню", "Main Menu Button"),
                LangManager.tr(
                    "Показывает кнопку с историей изменений SRIs в правом верхнем углу главного меню.",
                    "Shows the SRIs changelog button in the top-right corner of the main menu."
                ),
                () -> cfg.hideMainMenuButton ? LangManager.tr("Скрыть", "Hidden") : LangManager.tr("Показать", "Shown"),
                () -> !cfg.hideMainMenuButton,
                () -> cfg.hideMainMenuButton = !cfg.hideMainMenuButton,
                () -> cfg.hideMainMenuButton = false
            ));

            items.add(new HeaderItem(LangManager.tr("Кнопка в меню паузы", "Pause Menu Button")));

            items.add(new OptionItem(
                LangManager.tr("Скрыть кнопку", "Hide Button"),
                LangManager.tr(                    "Убирает кнопку из меню паузы. Открыть мод всегда можно командой /sris.",
                    "Hides the button from the Pause Menu. You can always open the mod with /sris."
                ),
                () -> cfg.hidePauseButton ? LangManager.tr("Да", "Yes") : LangManager.tr("Нет", "No"),
                () -> !cfg.hidePauseButton,
                () -> cfg.hidePauseButton = !cfg.hidePauseButton,
                () -> cfg.hidePauseButton = false
            ));

            items.add(new OptionItem(
                LangManager.tr("Позиция кнопки", "Button Position"),
                LangManager.tr(
                    "Угол экрана в меню паузы, где располагается кнопка мода.",
                    "Pause Menu corner where the mod button is placed."
                ),
                () -> switch (cfg.pauseButtonPos) {
                    case "top_left" -> LangManager.tr("Слева сверху", "Top Left");
                    case "bottom_left" -> LangManager.tr("Слева снизу", "Bottom Left");
                    case "bottom_right" -> LangManager.tr("Справа снизу", "Bottom Right");
                    default -> LangManager.tr("Справа сверху", "Top Right");
                },
                () -> "top_right".equals(cfg.pauseButtonPos),
                () -> cfg.pauseButtonPos = switch (cfg.pauseButtonPos) {
                    case "top_right" -> "top_left";
                    case "top_left" -> "bottom_left";
                    case "bottom_left" -> "bottom_right";
                    default -> "top_right";
                },
                () -> cfg.pauseButtonPos = "top_right"
            ));

            items.add(new OptionItem(
                LangManager.tr("Прозрачность кнопки", "Button Opacity"),
                LangManager.tr(
                    "Настраивает прозрачность кнопки SRIs в меню паузы.",
                    "Sets the opacity of the SRIs button in the Pause Menu."
                ),
                () -> Math.round(cfg.pauseButtonAlpha * 100) + "%",
                () -> Math.abs(cfg.pauseButtonAlpha - 1.0f) < 0.01f,
                () -> {
                    if (cfg.pauseButtonAlpha > 0.8f) cfg.pauseButtonAlpha = 0.75f;
                    else if (cfg.pauseButtonAlpha > 0.6f) cfg.pauseButtonAlpha = 0.50f;
                    else if (cfg.pauseButtonAlpha > 0.3f) cfg.pauseButtonAlpha = 0.25f;
                    else cfg.pauseButtonAlpha = 1.0f;
                },
                () -> cfg.pauseButtonAlpha = 1.0f
            ));

            items.add(new TextInputItem(
                LangManager.tr("Текст на кнопке", "Button Text"),
                LangManager.tr(
                    "Введите свой текст для кнопки в меню паузы (по умолчанию SRIs).",
                    "Enter custom text for the Pause Menu button (default is SRIs)."
                ),
                () -> "SRIs".equals(cfg.pauseButtonText),
                () -> cfg.pauseButtonText = "SRIs"
            ));

            items.add(new HeaderItem(LangManager.tr("Горячие клавиши", "Hotkeys")));

            items.add(new OptionItem(
                LangManager.tr("Окно информации", "Server Info Screen"),
                LangManager.tr(
                    "Клавиша для быстрого открытия главного окна SRIs в игре (ESC — очистить).",
                    "Keybind to open the main SRIs screen in-game (ESC to clear)."
                ),
                () -> getKeyName(cfg.openKeyCode, listeningKeyTarget == 1),
                () -> cfg.openKeyCode == InputConstants.UNKNOWN.getValue(),
                () -> {
                    listeningKeyTarget = (listeningKeyTarget == 1) ? 0 : 1;
                    rebuildUI();
                },
                () -> {
                    listeningKeyTarget = 0;
                    cfg.openKeyCode = InputConstants.UNKNOWN.getValue();
                }
            ));

            items.add(new OptionItem(
                LangManager.tr("Список плагинов", "Server Plugins Screen"),
                LangManager.tr(
                    "Клавиша для мгновенного открытия списка плагинов сервера (ESC — очистить).",
                    "Keybind to directly open the server plugins list (ESC to clear)."
                ),
                () -> getKeyName(cfg.pluginsKeyCode, listeningKeyTarget == 2),
                () -> cfg.pluginsKeyCode == InputConstants.UNKNOWN.getValue(),
                () -> {
                    listeningKeyTarget = (listeningKeyTarget == 2) ? 0 : 2;
                    rebuildUI();
                },
                () -> {
                    listeningKeyTarget = 0;
                    cfg.pluginsKeyCode = InputConstants.UNKNOWN.getValue();
                }
            ));
        }

        // Верхние вкладки
        String[] tabs = {
            LangManager.tr("Общие", "General"),
            LangManager.tr("Интерфейс", "Interface")
        };
        int leftAreaW = (int) (this.width * 0.66);
        int tabW = leftAreaW / tabs.length;
        for (int i = 0; i < tabs.length; i++) {
            final int tabIdx = i;
            this.addRenderableWidget(
                Button.builder(Component.literal(tabs[i]), b -> {
                    listeningKeyTarget = 0;
                    selectedTab = tabIdx;
                    rebuildUI();
                }).bounds(i * tabW + 2, 6, tabW - 4, 20).build()
            );
        }

        // Элементы списка
        int leftW = leftAreaW - 16;
        int y = 34;
        for (ListItem item : items) {
            if (item instanceof HeaderItem) {
                y += 17;
            } else if (item instanceof OptionItem opt) {
                int rowBoxW = leftW - 22;
                String label = opt.name() + ": " + opt.valueGetter().get();
                this.addRenderableWidget(
                    Button.builder(Component.literal(label), b -> {
                        opt.onToggle().run();
                        rebuildUI();
                    }).bounds(10, y, rowBoxW, 20).build()
                );

                Button resetBtn = Button.builder(Component.literal("↺"), b -> {
                    opt.onReset().run();
                    rebuildUI();
                }).bounds(10 + leftW - 20, y, 20, 20).build();
                resetBtn.active = !opt.isDefault().getAsBoolean();
                this.addRenderableWidget(resetBtn);

                y += 22;
            } else if (item instanceof TextInputItem txt) {
                int rowBoxW = leftW - 22;
                int inputW = Math.min(110, rowBoxW / 2);
                pauseTextBox = new EditBox(
                    this.font,
                    10 + rowBoxW - inputW,
                    y + 1,
                    inputW,
                    18,
                    Component.literal(txt.name())
                );
                pauseTextBox.setMaxLength(20);
                pauseTextBox.setValue(cfg.pauseButtonText);
                pauseTextBox.setResponder(val -> cfg.pauseButtonText = val);
                this.addRenderableWidget(pauseTextBox);

                Button resetBtn = Button.builder(Component.literal("↺"), b -> {
                    txt.onReset().run();
                    rebuildUI();
                }).bounds(10 + leftW - 20, y, 20, 20).build();
                resetBtn.active = !txt.isDefault().getAsBoolean();
                this.addRenderableWidget(resetBtn);

                y += 22;
            }
        }

        // Кнопки Сбросить, Отменить, Готово
        int rightPanelX = leftAreaW + 6;
        int rightPanelW = this.width - rightPanelX - 10;
        int bottomY = this.height - 28;
        int halfW = (rightPanelW - 4) / 2;

        this.addRenderableWidget(
            Button.builder(Component.literal(LangManager.tr("Сбросить", "Reset")), b -> {
                listeningKeyTarget = 0;
                ModConfig.INSTANCE.applyFrom(new ModConfig());
                rebuildUI();
            }).bounds(rightPanelX, bottomY - 24, halfW, 20).build()
        );

        this.addRenderableWidget(
            Button.builder(Component.literal(LangManager.tr("Отменить", "Undo")), b -> {
                listeningKeyTarget = 0;
                ModConfig.INSTANCE.applyFrom(backupConfig);
                rebuildUI();
            }).bounds(rightPanelX + halfW + 4, bottomY - 24, halfW, 20).build()
        );

        this.addRenderableWidget(
            Button.builder(Component.literal(LangManager.tr("Готово", "Done")), b -> {
                listeningKeyTarget = 0;
                ModConfig.save();
                this.onClose();
            }).bounds(rightPanelX, bottomY, rightPanelW, 20).build()
        );
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int accent = ModConfig.INSTANCE.getAccentColor();
        int leftAreaW = (int) (this.width * 0.66);
        int rightPanelX = leftAreaW + 6;

        graphics.fill(0, 0, this.width, this.height, 0xCC0D0D0D);

        int tabW = leftAreaW / 2;
        int activeTx = selectedTab * tabW;
        graphics.fill(activeTx + 2, 26, activeTx + tabW - 2, 28, accent);

        int leftW = leftAreaW - 16;
        int y = 34;
        hoveredOptionIndex = -1;

        for (int i = 0; i < items.size(); i++) {
            ListItem item = items.get(i);
            if (item instanceof HeaderItem hdr) {
                graphics.fill(10, y + 12, 10 + leftW, y + 13, 0xFF3A3A3A);
                graphics.text(this.font, hdr.title(), 12, y + 2, accent);
                y += 17;
            } else if (item instanceof OptionItem) {
                if (mouseX >= 10 && mouseX <= 10 + leftW && mouseY >= y && mouseY <= y + 20) {
                    hoveredOptionIndex = i;
                }
                y += 22;
            } else if (item instanceof TextInputItem txt) {
                if (mouseX >= 10 && mouseX <= 10 + leftW && mouseY >= y && mouseY <= y + 20) {
                    hoveredOptionIndex = i;
                }
                graphics.text(this.font, txt.name(), 14, y + 6, 0xFFFFFFFF);
                y += 22;
            }
        }

        // Правая панель описания
        graphics.fill(rightPanelX - 2, 6, this.width - 8, this.height - 6, 0xAA141414);
        graphics.fill(rightPanelX - 2, 6, rightPanelX - 1, this.height - 6, 0xFF3A3A3A);

        int descIdx = hoveredOptionIndex >= 0 ? hoveredOptionIndex : 0;
        if (descIdx < items.size()) {
            ListItem activeItem = items.get(descIdx);
            String title = "";
            String desc = "";
            if (activeItem instanceof OptionItem opt) {
                title = opt.name();
                desc = opt.description();
            } else if (activeItem instanceof TextInputItem txt) {
                title = txt.name();
                desc = txt.description();
            }

            if (!title.isEmpty()) {                graphics.text(this.font, title, rightPanelX + 6, 14, accent);
                graphics.fill(rightPanelX + 6, 26, this.width - 14, 27, 0xFF333333);

                var lines = this.font.split(Component.literal(desc), this.width - rightPanelX - 20);
                int dy = 34;
                for (var line : lines) {
                    graphics.text(this.font, line, rightPanelX + 6, dy, 0xFFCCCCCC);
                    dy += 11;
                }
            }
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        listeningKeyTarget = 0;
        ModConfig.save();
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}


