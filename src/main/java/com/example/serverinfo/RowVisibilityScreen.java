package com.example.serverinfo;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RowVisibilityScreen extends Screen {
    private final Screen parent;
    private final Set<String> backupHiddenRows;

    private int scrollOffset = 0;
    private int hoveredIndex = -1;

    private static final int ROW_STEP = 22;

    public record RowDef(String key, String nameRu, String nameEn, String descRu, String descEn) {
        public String getName() { return LangManager.tr(nameRu, nameEn); }
        public String getDesc() { return LangManager.tr(descRu, descEn); }
    }

    public static final List<RowDef> ALL_ROWS = List.of(
        new RowDef("ip", "IP сервера", "Server IP", "Адрес текущего сервера.", "Current server address."),
        new RowDef("brand", "Ядро сервера", "Server Brand", "Движок или прокси сервера (Paper, Purpur, Velocity).", "Server engine or proxy software."),
        new RowDef("version", "Версия / Протокол", "Version / Protocol", "Версия игры и номер сетевого протокола.", "Game version and protocol number."),
        new RowDef("ping", "Пинг", "Ping", "Задержка соединения до сервера в миллисекундах.", "Network latency to the server in ms."),
        new RowDef("tps", "TPS сервера", "Server TPS", "Частота тиков сервера в секунду (норма 20.0).", "Server ticks per second (20.0 is optimal)."),
        new RowDef("secure_chat", "Репорты чата", "Chat Reports", "Требует ли сервер подпись сообщений чата.", "Whether secure chat signing is enforced."),
        new RowDef("resource_pack", "Ресурспак сервера", "Server Resource Pack", "Прислал ли сервер свой ресурспак при входе.", "Whether the server pushed a resource pack."),
        new RowDef("players", "Игроков в табе", "Tab Players", "Текущий онлайн и количество скрытых записей.", "Current online count and hidden tab entries."),
        new RowDef("commands", "Доступно команд", "Available Commands", "Общее количество команд в дереве клиента.", "Total commands available to the client."),
        new RowDef("gamemode", "Режим игры", "Game Mode", "Текущий игровой режим (Выживание, Творческий и др.).", "Current player game mode."),
        new RowDef("perm_level", "Уровень прав", "Permission Level", "Уровень прав оператора (0 — обычный игрок, 4 — владелец).", "Operator permission level (0–4)."),
        new RowDef("abilities", "Способности", "Abilities", "Разрешённый полёт, неуязвимость и мгновенное разрушение.", "Flight, invulnerability and instant build flags."),
        new RowDef("difficulty", "Сложность", "Difficulty", "Сложность мира и статус хардкора.", "World difficulty and hardcore status."),
        new RowDef("world_type", "Тип генерации", "World Type", "Обычный или плоский (суперплоскость) мир.", "Default or superflat world generation."),
        new RowDef("view_dist", "Прорисовка", "View Distance", "Серверная дальность прорисовки чанков.", "Server view distance in chunks."),
        new RowDef("sim_dist", "Симуляция", "Simulation Distance", "Дистанция симуляции мобов и механизмов вокруг игрока.", "Server simulation distance in chunks."),
        new RowDef("border_size", "Граница мира", "World Border", "Диаметр барьера мира в блоках.", "World border diameter in blocks."),
        new RowDef("border_center", "Центр границы", "Border Center", "Координаты X и Z центра границы мира.", "X and Z coordinates of the world border center."),
        new RowDef("spawn", "Точка спавна", "World Spawn", "Координаты X, Y, Z точки возрождения мира.", "World spawn X, Y, Z coordinates."),
        new RowDef("height", "Лимиты высоты", "Height Limits", "Минимальная и максимальная высота строительства.", "Min and max build height."),
        new RowDef("dimensions", "Измерения", "Dimensions", "Количество и список измерений на сервере.", "Count and list of server dimensions."),
        new RowDef("dimension", "Текущее измерение", "Current Dimension", "Измерение, в котором сейчас находится игрок.", "Dimension the player is currently in."),
        new RowDef("world_age", "Возраст мира", "World Age", "Сколько игровых дней прошло с создания мира.", "In-game days elapsed since world creation."),
        new RowDef("time", "Время суток", "Time of Day", "Текущее внутриигровое время (часы и минуты).", "Current in-game clock time."),
        new RowDef("weather", "Погода", "Weather", "Ясно, дождь или гроза в текущем мире.", "Clear, rain, or thunder weather."),
        new RowDef("reduced_debug", "Скрытая отладка F3", "Reduced Debug Info", "Скрывает ли сервер координаты в меню F3.", "Whether F3 debug info is reduced."),
        new RowDef("imm_respawn", "Мгнов. возрождение", "Immediate Respawn", "Возрождение без экрана смерти (gamerule).", "Respawn without death screen.")
    );

    public RowVisibilityScreen(Screen parent) {
        super(Component.literal("SRIs — Row Visibility"));
        this.parent = parent;
        this.backupHiddenRows = new HashSet<>(ModConfig.INSTANCE.hiddenRows);
    }

    @Override
    protected void init() {
        rebuildListWidgets();
    }

    private void rebuildListWidgets() {
        this.clearWidgets();

        int leftAreaW = (int) (this.width * 0.62);
        int leftW = leftAreaW - 20;

        int listTop = 30;
        int listBottom = this.height - 10;
        int visibleCount = Math.max(1, (listBottom - listTop) / ROW_STEP);
        int maxScroll = Math.max(0, ALL_ROWS.size() - visibleCount);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        for (int i = 0; i < visibleCount && (i + scrollOffset) < ALL_ROWS.size(); i++) {
            RowDef row = ALL_ROWS.get(i + scrollOffset);
            int y = listTop + i * ROW_STEP;
            boolean visible = !ModConfig.INSTANCE.hiddenRows.contains(row.key());
            String label = row.getName() + (visible ? "   §a✔" : "   §c✖");

            this.addRenderableWidget(
                Button.builder(Component.literal(label), b -> {
                    if (ModConfig.INSTANCE.hiddenRows.contains(row.key())) {
                        ModConfig.INSTANCE.hiddenRows.remove(row.key());
                    } else {
                        ModConfig.INSTANCE.hiddenRows.add(row.key());
                    }
                    rebuildListWidgets();
                }).bounds(10, y, leftW, 20).build()
            );
        }

        // Правая панель: Сбросить, Отменить, Готово
        int rightPanelX = leftAreaW + 6;
        int rightPanelW = this.width - rightPanelX - 10;
        int bottomY = this.height - 28;
        int halfW = (rightPanelW - 4) / 2;

        this.addRenderableWidget(
            Button.builder(Component.literal(LangManager.tr("Сбросить", "Reset")), b -> {
                ModConfig.INSTANCE.hiddenRows.clear();
                rebuildListWidgets();
            }).bounds(rightPanelX, bottomY - 24, halfW, 20).build()
        );

        this.addRenderableWidget(
            Button.builder(Component.literal(LangManager.tr("Отменить", "Undo")), b -> {
                ModConfig.INSTANCE.hiddenRows.clear();
                ModConfig.INSTANCE.hiddenRows.addAll(backupHiddenRows);
                rebuildListWidgets();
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
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int listTop = 30;
        int listBottom = this.height - 10;
        int visibleCount = Math.max(1, (listBottom - listTop) / ROW_STEP);
        int maxScroll = Math.max(0, ALL_ROWS.size() - visibleCount);
        if (maxScroll > 0) {
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) Math.signum(verticalAmount)));
            rebuildListWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int accent = ModConfig.INSTANCE.getAccentColor();
        int leftAreaW = (int) (this.width * 0.62);
        int rightPanelX = leftAreaW + 6;
        int leftW = leftAreaW - 20;

        graphics.fill(0, 0, this.width, this.height, 0xCC0D0D0D);

        int shown = ALL_ROWS.size() - ModConfig.INSTANCE.hiddenRows.size();
        String title = LangManager.tr("Видимость строк", "Row Visibility") + " (" + shown + "/" + ALL_ROWS.size() + ")";
        graphics.text(this.font, title, 12, 12, accent);
        graphics.fill(10, 24, 10 + leftW, 25, accent);

        int listTop = 30;
        int listBottom = this.height - 10;
        int visibleCount = Math.max(1, (listBottom - listTop) / ROW_STEP);
        hoveredIndex = -1;

        for (int i = 0; i < visibleCount && (i + scrollOffset) < ALL_ROWS.size(); i++) {
            int y = listTop + i * ROW_STEP;
            if (mouseX >= 10 && mouseX <= 10 + leftW && mouseY >= y && mouseY <= y + 20) {
                hoveredIndex = i + scrollOffset;
                break;
            }
        }

        // Правая панель описания
        graphics.fill(rightPanelX - 2, 6, this.width - 8, this.height - 6, 0xAA141414);
        graphics.fill(rightPanelX - 2, 6, rightPanelX - 1, this.height - 6, 0xFF3A3A3A);

        int descIdx = hoveredIndex >= 0 ? hoveredIndex : scrollOffset;
        if (descIdx >= 0 && descIdx < ALL_ROWS.size()) {
            RowDef activeRow = ALL_ROWS.get(descIdx);
            graphics.text(this.font, activeRow.getName(), rightPanelX + 6, 14, accent);
            graphics.fill(rightPanelX + 6, 26, this.width - 14, 27, 0xFF333333);

            var lines = this.font.split(Component.literal(activeRow.getDesc()), this.width - rightPanelX - 20);
            int dy = 34;
            for (var line : lines) {
                graphics.text(this.font, line, rightPanelX + 6, dy, 0xFFCCCCCC);
                dy += 11;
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
