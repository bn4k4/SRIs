package com.example.serverinfo;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

public class ChangelogScreen extends Screen {
    private final Screen parent;
    private int selectedIndex = 0;
    private int scrollOffset = 0;

    public record VersionEntry(
        String version,
        String date,
        List<String> changesRu,
        List<String> changesEn
    ) {
        public List<String> getChanges() {
            return LangManager.isRussian() ? changesRu : changesEn;
        }
    }

    // Список версий (новые всегда сверху!)
    public static final List<VersionEntry> VERSIONS = List.of(
        new VersionEntry(
            "1.1.0",
            "2026-12-07",
            List.of(
                "• Добавлена поддержка Minecraft 26.3.",
                "• Добавлены 3 новые темы оформления: Модринт, Закат и Рубин (итого 8 тем).",
                "• Окраска фона таблицы для всех тем оформления.",
                "• Новые отдельные окна с галочками для выбора тем и настройки видимости каждой строки.",
                "• Режим стримера (скрытие IP-адреса), копирование в JSON и настройка горячих клавиш для плагинов.",
                "• Добавлена кнопка списка изменений в главном меню и команда /sris changelog."
            ),
            List.of(
                "• Added support for Minecraft 26.3.",
                "• Added 3 new UI themes: Modrinth, Sunset, and Ruby (8 themes total).",
                "• Colored table backgrounds for all UI themes.",
                "• Dedicated screens with checkmarks for theme selection and individual row visibility.",
                "• Streamer Mode (hide server IP), JSON clipboard export, and separate hotkey for server plugins.",
                "• Added main menu changelog button and /sris changelog command."
            )
        ),
        new VersionEntry(
            "1.0.0",
            "2026-12-05",
            List.of(
                "• Первый официальный релиз мода SRIs для Minecraft 26.2!",
                "• Отображение 30+ параметров сервера и мира в одном удобном окне.",
                "• Умный 3-уровневый сканер плагинов (по сетевым каналам, префиксам и словарю команд).",
                "• Простой и Технический режимы отображения, замер реального TPS сервера.",
                "• Гибкие настройки в стиле YACL, 5 тем оформления, русский и английский языки.",
                "• Клиентские команды /sris и /sris settings."
            ),
            List.of(
                "• First official release of SRIs for Minecraft 26.2!",
                "• Displays 30+ server and world parameters in a single clean window.",
                "• Smart 3-level plugin scanner (plugin channels, command prefixes, and command database).",
                "• Simple and Technical display modes, real-time server TPS measurement.",
                "• Flexible YACL-style settings, 5 UI themes, Russian and English localization.",
                "• Client-side commands /sris and /sris settings."
            )
        )
    );

    public ChangelogScreen(Screen parent) {
        super(Component.literal("SRIs — Changelog"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        rebuildUI();
    }

    private void rebuildUI() {
        this.clearWidgets();

        int leftAreaW = (int) (this.width * 0.34);
        int leftW = leftAreaW - 20;

        // Квадратная кнопка настроек слева от слова "SRIs"
        this.addRenderableWidget(
            Button.builder(Component.literal("⚙"), b -> {
                if (this.minecraft != null) {
                    this.minecraft.gui.setScreen(new SettingsScreen(this));
                }
            }).bounds(10, 8, 20, 20).build()
        );

        // Кнопки версий в левом столбце
        int y = 36;
        for (int i = 0; i < VERSIONS.size(); i++) {
            final int idx = i;
            VersionEntry entry = VERSIONS.get(i);
            String label = (i == selectedIndex ? "§a▶ " : "") + entry.version();
            this.addRenderableWidget(
                Button.builder(Component.literal(label), b -> {
                    selectedIndex = idx;
                    scrollOffset = 0;
                    rebuildUI();
                }).bounds(10, y, leftW, 20).build()
            );
            y += 23;
        }

        // Кнопка "Готово" внизу правой панели
        int rightPanelX = leftAreaW + 6;
        int rightPanelW = this.width - rightPanelX - 10;
        this.addRenderableWidget(
            Button.builder(Component.literal(LangManager.tr("Готово", "Done")), b -> this.onClose())
                .bounds(rightPanelX, this.height - 28, rightPanelW, 20)
                .build()
        );
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scrollOffset = Math.max(0, scrollOffset - (int) (scrollY * 14));
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int accent = ModConfig.INSTANCE.getAccentColor();
        int leftAreaW = (int) (this.width * 0.34);
        int rightPanelX = leftAreaW + 6;
        int leftW = leftAreaW - 20;

        graphics.fill(0, 0, this.width, this.height, 0xCC0D0D0D);

        // Заголовок "SRIs" справа от кнопки настроек ⚙
        graphics.text(this.font, "SRIs", 36, 14, accent);
        graphics.fill(10, 30, 10 + leftW, 31, accent);

        // Правая панель с историей изменений
        graphics.fill(rightPanelX - 2, 6, this.width - 8, this.height - 34, ModConfig.INSTANCE.getTableBgColor());
        graphics.fill(rightPanelX - 2, 6, rightPanelX - 1, this.height - 34, ModConfig.INSTANCE.getBorderColor());

        if (selectedIndex >= 0 && selectedIndex < VERSIONS.size()) {
            VersionEntry current = VERSIONS.get(selectedIndex);
            String header = LangManager.tr("Версия ", "Version ") + current.version() + " §7(" + current.date() + ")";
            graphics.text(this.font, header, rightPanelX + 8, 14, ModConfig.INSTANCE.getTitleColor());
            graphics.fill(rightPanelX + 8, 26, this.width - 16, 27, 0xFF444444);

            int textTop = 34;
            int textBottom = this.height - 38;
            int maxTextW = this.width - rightPanelX - 24;

            List<FormattedCharSequence> allWrapped = new ArrayList<>();
            for (String item : current.getChanges()) {
                allWrapped.addAll(this.font.split(Component.literal(item), maxTextW));
                allWrapped.add(FormattedCharSequence.EMPTY); // Пустая строка между пунктами
            }

            int totalH = allWrapped.size() * 11;
            int visibleH = Math.max(10, textBottom - textTop);
            int maxScroll = Math.max(0, totalH - visibleH);
            scrollOffset = Math.min(scrollOffset, maxScroll);

            graphics.enableScissor(rightPanelX + 4, textTop, this.width - 12, textBottom);
            int dy = textTop - scrollOffset;
            for (FormattedCharSequence line : allWrapped) {
                if (line != FormattedCharSequence.EMPTY) {
                    graphics.text(this.font, line, rightPanelX + 8, dy, 0xFFEEEEEE);
                }
                dy += 11;
            }
            graphics.disableScissor();
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}
