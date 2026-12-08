package com.example.serverinfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

public class ThemeSelectionScreen extends Screen {
    private final Screen parent;
    private final String backupTheme;
    private String hoveredThemeId = null;

    private record ThemeEntry(String id, String nameRu, String nameEn) {
        String getName() {
            return LangManager.tr(nameRu, nameEn);
        }
    }

    private static final List<ThemeEntry> THEMES = List.of(
        new ThemeEntry("classic", "Классика", "Classic"),
        new ThemeEntry("sodium", "Sodium", "Sodium"),
        new ThemeEntry("oled", "Контраст", "OLED"),
        new ThemeEntry("newyear", "Новогодний", "New Year"),
        new ThemeEntry("amethyst", "Аметист", "Amethyst"),
        new ThemeEntry("modrinth", "Модринт", "Modrinth"),
        new ThemeEntry("sunset", "Закат", "Sunset"),
        new ThemeEntry("ruby", "Рубин", "Ruby")
    );

    public ThemeSelectionScreen(Screen parent) {
        super(Component.literal("SRIs — Themes"));
        this.parent = parent;
        this.backupTheme = ModConfig.INSTANCE.theme;
    }

    @Override
    protected void init() {
        rebuildUI();
    }

    private void rebuildUI() {
        this.clearWidgets();
        int leftAreaW = (int) (this.width * 0.56);
        int leftW = leftAreaW - 20;
        int y = 32;

        for (ThemeEntry entry : THEMES) {
            boolean selected = entry.id().equals(ModConfig.INSTANCE.theme);
            // Галочка справа на кнопке только у одной выбранной темы
            String label = entry.getName() + (selected ? "   §a✔" : "   §8○");
            this.addRenderableWidget(
                Button.builder(Component.literal(label), b -> {
                    ModConfig.INSTANCE.theme = entry.id();
                    rebuildUI();
                }).bounds(10, y, leftW, 20).build()
            );
            y += 23;
        }

        // Кнопки Сбросить, Отменить, Готово в правой панели
        int rightPanelX = leftAreaW + 6;
        int rightPanelW = this.width - rightPanelX - 10;
        int bottomY = this.height - 28;
        int halfW = (rightPanelW - 4) / 2;

        this.addRenderableWidget(
            Button.builder(Component.literal(LangManager.tr("Сбросить", "Reset")), b -> {
                ModConfig.INSTANCE.theme = "classic";
                rebuildUI();
            }).bounds(rightPanelX, bottomY - 24, halfW, 20).build()
        );

        this.addRenderableWidget(
            Button.builder(Component.literal(LangManager.tr("Отменить", "Undo")), b -> {
                ModConfig.INSTANCE.theme = backupTheme;
                rebuildUI();
            }).bounds(rightPanelX + halfW + 4, bottomY - 24, halfW, 20).build()
        );

        this.addRenderableWidget(
            Button.builder(Component.literal(LangManager.tr("Готово", "Done")), b -> {
                ModConfig.save();
                this.onClose();
            }).bounds(rightPanelX, bottomY, rightPanelW, 20).build()
        );
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int accent = ModConfig.INSTANCE.getAccentColor();
        int leftAreaW = (int) (this.width * 0.56);
        int rightPanelX = leftAreaW + 6;
        int leftW = leftAreaW - 20;

        graphics.fill(0, 0, this.width, this.height, 0xCC0D0D0D);

        // Заголовок левой панели
        graphics.text(this.font, LangManager.tr("Темы оформления", "UI Themes"), 12, 12, accent);
        graphics.fill(10, 24, 10 + leftW, 25, accent);

        // Определяем наведённую тему
        hoveredThemeId = null;
        int y = 32;
        for (ThemeEntry entry : THEMES) {
            if (mouseX >= 10 && mouseX <= 10 + leftW && mouseY >= y && mouseY <= y + 20) {
                hoveredThemeId = entry.id();
                break;
            }
            y += 23;
        }

        String previewThemeId = hoveredThemeId != null ? hoveredThemeId : ModConfig.INSTANCE.theme;
        ThemeEntry previewEntry = THEMES.stream()
            .filter(t -> t.id().equals(previewThemeId))
            .findFirst()
            .orElse(THEMES.get(0));

        // Правая панель: только заголовок темы и фото/превью (без лишнего текста)
        graphics.fill(rightPanelX - 2, 6, this.width - 8, this.height - 6, 0xAA141414);
        graphics.fill(rightPanelX - 2, 6, rightPanelX - 1, this.height - 6, 0xFF3A3A3A);

        ModConfig tempCfg = new ModConfig();
        tempCfg.theme = previewThemeId;

        graphics.text(this.font, previewEntry.getName(), rightPanelX + 8, 14, tempCfg.getTitleColor());
        graphics.fill(rightPanelX + 8, 26, this.width - 16, 27, 0xFF333333);

        // Область для скриншота темы
        int boxX = rightPanelX + 8;
        int boxY = 34;
        int boxW = this.width - rightPanelX - 24;
        int boxH = this.height - 96;

        Identifier texId = Identifier.fromNamespaceAndPath("sris", "textures/gui/themes/" + previewThemeId + ".png");
        boolean hasScreenshot = Minecraft.getInstance().getResourceManager().getResource(texId).isPresent();

        if (hasScreenshot && boxW > 20 && boxH > 20) {
            // Отрисовка твоего PNG-скриншота темы
            graphics.blit(RenderPipelines.GUI_TEXTURED, texId, boxX, boxY, 0.0f, 0.0f, boxW, boxH, boxW, boxH);
            graphics.fill(boxX - 1, boxY - 1, boxX + boxW + 1, boxY, tempCfg.getBorderColor());
            graphics.fill(boxX - 1, boxY + boxH, boxX + boxW + 1, boxY + boxH + 1, tempCfg.getBorderColor());
        } else if (boxW > 20 && boxH > 20) {
            // Живой цветной макет окна темы, если скриншот ещё не добавлен в папку
            graphics.fill(boxX - 2, boxY - 2, boxX + boxW + 2, boxY + boxH + 2, tempCfg.getBorderColor());
            graphics.fill(boxX, boxY, boxX + boxW, boxY + boxH, tempCfg.getWindowBgColor());
            graphics.fill(boxX, boxY, boxX + boxW, boxY + 20, tempCfg.getHeaderBgColor());
            graphics.text(this.font, "SRIs", boxX + 8, boxY + 6, tempCfg.getTitleColor());

            int tblX = boxX + 8;
            int tblY = boxY + 26;
            int tblW = boxW - 16;
            int tblH = boxH - 34;
            if (tblH > 10) {
                graphics.fill(tblX, tblY, tblX + tblW, tblY + tblH, tempCfg.getTableBgColor());
                for (int r = 0; r < 5 && tblY + 6 + r * 14 < tblY + tblH - 8; r++) {
                    int ry = tblY + 6 + r * 14;
                    graphics.fill(tblX + 6, ry, tblX + tblW / 2 - 6, ry + 6, 0xFF888888);
                    graphics.fill(tblX + tblW / 2 + 4, ry, tblX + tblW - 8, ry + 6, tempCfg.getAccentColor());
                }
            }
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        ModConfig.save();
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}
