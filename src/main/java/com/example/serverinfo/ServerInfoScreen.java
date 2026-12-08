package com.example.serverinfo;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public class ServerInfoScreen extends Screen {
    private final Screen parent;
    private final List<InfoRow> rows = new ArrayList<>();
    private int scrollOffset = 0;

    private Button settingsButton;
    private Button copyButton;
    private int copyFeedbackTicks = 0;

    private static final int WIN_WIDTH = 340;
    private static final int WIN_HEIGHT = 200;

    private record InfoRow(String key, String value, String tooltip) {
        InfoRow(String key, String value) {
            this(key, value, null);
        }
    }

    public ServerInfoScreen(Screen parent) {
        super(Component.literal("SRIs"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        collectServerData();

        int winX = (this.width - WIN_WIDTH) / 2;
        int winY = (this.height - WIN_HEIGHT) / 2;

        settingsButton = Button.builder(Component.literal("⚙"), button -> {
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(new SettingsScreen(this));
            }
        })
        .bounds(winX + WIN_WIDTH - 22, winY + 3, 18, 18)
        .build();
        this.addRenderableWidget(settingsButton);

        boolean singleplayer = isSingleplayer();
        int pluginCount = singleplayer ? 0 : PluginsScreen.detectServerPlugins().size();
        String pluginsLabel = LangManager.tr("Плагины", "Plugins") + " (" + pluginCount + ")";
        Button pluginsBtn = Button.builder(Component.literal(pluginsLabel), button -> {
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(new PluginsScreen(this));
            }
        })
        .bounds(winX + 10, winY + WIN_HEIGHT - 26, 105, 20)
        .build();
        pluginsBtn.active = !singleplayer;
        this.addRenderableWidget(pluginsBtn);

        copyButton = Button.builder(Component.literal(LangManager.tr("Копировать", "Copy")), button -> {
            copyInfoToClipboard();
            copyButton.setMessage(Component.literal(LangManager.tr("§a✔ Скопировано!", "§a✔ Copied!")));
            copyFeedbackTicks = 40;
        })
        .bounds(winX + 120, winY + WIN_HEIGHT - 26, 100, 20)
        .build();
        copyButton.active = !singleplayer;
        this.addRenderableWidget(copyButton);

        this.addRenderableWidget(
            Button.builder(Component.literal(LangManager.tr("Готово", "Done")), button -> this.onClose())
                .bounds(winX + 225, winY + WIN_HEIGHT - 26, 105, 20)
                .build()
        );
    }

    @Override
    public void tick() {
        super.tick();
        collectServerData();

        if (copyFeedbackTicks > 0) {
            copyFeedbackTicks--;
            if (copyFeedbackTicks == 0 && copyButton != null) {
                copyButton.setMessage(Component.literal(LangManager.tr("Копировать", "Copy")));
            }
        }
    }

    private void collectServerData() {
        rows.clear();
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        ClientPacketListener connection = mc.getConnection();
        boolean tech = ModConfig.INSTANCE.technicalMode;

        if (level == null || connection == null) {
            rows.add(new InfoRow(LangManager.tr("Статус", "Status"), LangManager.tr("Нет подключения", "Disconnected")));
            return;
        }

        // --- Сеть и сервер ---
        ServerData serverData = mc.getCurrentServer();
        String ip = (serverData != null)
            ? (ModConfig.INSTANCE.hideIp ? LangManager.tr("[Скрыто]", "[Hidden]") : serverData.ip)
            : (tech ? "local" : LangManager.tr("Одиночный мир", "Singleplayer"));
        addRow("ip", tech ? "server.ip" : LangManager.tr("Адрес сервера", "Server Address"), ip);

        String brand = connection.serverBrand() != null ? connection.serverBrand() : "unknown";
        addRow("brand", tech ? "server.brand" : LangManager.tr("Ядро сервера", "Server Brand"), brand);

        String ver = SharedConstants.getCurrentVersion().name();
        int proto = SharedConstants.getCurrentVersion().protocolVersion();
        addRow("version",
            tech ? "protocol.version" : LangManager.tr("Версия игры", "Game Version"),
            tech ? ver + " (" + proto + ")" : ver
        );

        int ping = 0;
        if (mc.player != null) {
            PlayerInfo info = connection.getPlayerInfo(mc.player.getUUID());
            if (info != null) ping = info.getLatency();
        }
        addRow("ping",
            tech ? "player.latency" : LangManager.tr("Пинг", "Ping"),
            ping + (LangManager.isRussian() ? " мс" : " ms")
        );

        String tpsStr = TpsTracker.hasSamples()
            ? String.format(Locale.US, "%.1f", TpsTracker.getTps())
            : (tech ? "20.0 (init)" : LangManager.tr("20.0 (замер...)", "20.0 (sampling...)"));
        addRow("tps", tech ? "server.tps" : LangManager.tr("TPS сервера", "Server TPS"), tpsStr);

        boolean secureChat = TpsTracker.isSecureChat();
        addRow("secure_chat",
            tech ? "enforce-secure-profile" : LangManager.tr("Репорты чата", "Chat Reports"),
            tech ? String.valueOf(secureChat) : (secureChat ? LangManager.tr("Включены", "Enabled") : LangManager.tr("Отключены", "Disabled"))
        );

        int rpState = TpsTracker.getServerResourcePackState();
        String rpStatus = switch (rpState) {
            case 2 -> tech ? "required" : LangManager.tr("Обязательный", "Required");
            case 1 -> tech ? "optional" : LangManager.tr("Опциональный", "Optional");
            default -> tech ? "none" : LangManager.tr("Не установлен", "None");
        };
        addRow("resource_pack", tech ? "server.resourcePack" : LangManager.tr("Ресурспак сервера", "Server Resource Pack"), rpStatus);

        int listedCount = connection.getListedOnlinePlayers().size();
        int totalEntries = connection.getOnlinePlayers().size();
        int hiddenCount = Math.max(0, totalEntries - listedCount);
        String onlineStr = hiddenCount > 0
            ? (tech ? listedCount + " (+" + hiddenCount + " unlisted)" : listedCount + " (+" + hiddenCount + LangManager.tr(" скрытых)", " hidden)"))
            : String.valueOf(listedCount);
        addRow("players", tech ? "players.online" : LangManager.tr("Игроков в табе", "Players Online"), onlineStr);

        int cmdCount = connection.getCommands() != null ? connection.getCommands().getRoot().getChildren().size() : 0;
        addRow("commands", tech ? "commands.count" : LangManager.tr("Доступно команд", "Available Commands"), String.valueOf(cmdCount));

        // --- Режимы и права игрока ---
        GameType gameMode = mc.gameMode != null ? mc.gameMode.getPlayerMode() : null;
        String modeStr = (gameMode == null) ? "unknown" : (tech ? gameMode.name() : translateGameMode(gameMode));
        addRow("gamemode", tech ? "gamemode" : LangManager.tr("Режим игры", "Game Mode"), modeStr);

        GameType prevMode = mc.gameMode != null ? mc.gameMode.getPreviousPlayerMode() : null;
        String prevStr = (prevMode == null)
            ? (tech ? "none" : LangManager.tr("Нет", "None"))
            : (tech ? prevMode.name() : translateGameMode(prevMode));
        addRow("gamemode", tech ? "previousGamemode" : LangManager.tr("Предыдущий режим", "Previous Mode"), prevStr);

        int permLevel = TpsTracker.getPermissionLevel();
        addRow("perm_level",
            tech ? "player.permissionLevel" : LangManager.tr("Уровень прав", "Permission Level"),
            tech ? String.valueOf(permLevel) : translatePermission(permLevel)
        );

        if (mc.player != null) {
            Abilities ab = mc.player.getAbilities();
            addRow("abilities",
                tech ? "abilities.mayfly" : LangManager.tr("Разрешён полёт", "Flight Allowed"),
                tech ? String.valueOf(ab.mayfly) : boolStr(ab.mayfly)
            );
            addRow("abilities",
                tech ? "abilities.invulnerable" : LangManager.tr("Неуязвимость", "Invulnerable"),
                tech ? String.valueOf(ab.invulnerable) : boolStr(ab.invulnerable)
            );
            addRow("abilities",
                tech ? "abilities.speed" : LangManager.tr("Скорость (ходьба/полёт)", "Speed (Walk/Fly)"),
                String.format(Locale.US, "%.2f / %.2f", ab.getWalkingSpeed(), ab.getFlyingSpeed())
            );
        }

        // --- Мир и правила ---
        Difficulty diff = level.getDifficulty();
        String diffStr = tech ? diff.name() : translateDifficulty(diff);
        addRow("difficulty", tech ? "difficulty" : LangManager.tr("Сложность", "Difficulty"), diffStr);

        boolean diffLocked = level.getLevelData().isDifficultyLocked();
        addRow("difficulty",
            tech ? "difficulty.locked" : LangManager.tr("Сложность заблокирована", "Difficulty Locked"),
            tech ? String.valueOf(diffLocked) : boolStr(diffLocked)
        );

        boolean hardcore = level.getLevelData().isHardcore();
        addRow("difficulty", tech ? "hardcore" : LangManager.tr("Хардкор", "Hardcore"),
            tech ? String.valueOf(hardcore) : boolStr(hardcore)
        );

        String worldType = level.isDebug()
            ? (tech ? "debug" : LangManager.tr("Отладка", "Debug"))
            : (TpsTracker.isFlatWorld()
                ? (tech ? "flat" : LangManager.tr("Плоский", "Flat"))
                : (tech ? "default" : LangManager.tr("Обычный", "Default")));
        addRow("world_type", tech ? "level.type" : LangManager.tr("Тип генерации", "World Type"), worldType);

        int viewDist = TpsTracker.getServerViewDistance() > 0
            ? TpsTracker.getServerViewDistance()
            : mc.options.getEffectiveRenderDistance();
        int simDist = level.getServerSimulationDistance();
        String chunksUnit = LangManager.tr(" чанков", " chunks");
        addRow("view_dist", tech ? "view-distance" : LangManager.tr("Прорисовка", "Render Distance"), viewDist + chunksUnit);
        addRow("sim_dist", tech ? "simulation-distance" : LangManager.tr("Симуляция", "Simulation Distance"), simDist + chunksUnit);

        long borderSize = (long) level.getWorldBorder().getSize();
        addRow("border_size",
            tech ? "worldborder.size" : LangManager.tr("Границы мира", "World Border"),
            borderSize + LangManager.tr(" блоков", " blocks")
        );

        long borderX = (long) level.getWorldBorder().getCenterX();
        long borderZ = (long) level.getWorldBorder().getCenterZ();
        addRow("border_center", tech ? "worldborder.center" : LangManager.tr("Центр границы", "Border Center"), borderX + ", " + borderZ);

        BlockPos spawn = level.getLevelData().getRespawnData().pos();
        addRow("spawn",
            tech ? "level.spawnPos" : LangManager.tr("Точка спавна", "Spawn Point"),
            spawn.getX() + ", " + spawn.getY() + ", " + spawn.getZ()
        );

        int minY = level.getMinY();
        int maxY = level.getMaxY();
        addRow("height", tech ? "level.heightLimits" : LangManager.tr("Лимиты высоты", "Height Limits"), minY + " .. " + maxY);

        String dimId = level.dimension().identifier().toString();
        addRow("dimension",
            tech ? "level.dimension" : LangManager.tr("Измерение", "Dimension"),
            tech ? dimId : translateDimension(dimId)
        );

        Set<ResourceKey<Level>> levels = connection.levels();
        String allDimsTooltip = levels.stream()
            .map(k -> k.identifier().toString())
            .sorted()
            .collect(Collectors.joining(", "));
        addRowWithTooltip("dimensions",
            tech ? "server.levels" : LangManager.tr("Измерения сервера", "Server Dimensions"),
            levels.size() + (tech ? " total" : LangManager.tr(" шт. (наведите)", " total (hover)")),
            LangManager.tr("Миры: ", "Worlds: ") + allDimsTooltip
        );

        long gameTime = level.getGameTime();
        long days = gameTime / 24000L;
        addRow("world_age",
            tech ? "level.gameTime" : LangManager.tr("Возраст мира", "World Age"),
            tech ? days + " d (" + gameTime + " t)" : days + LangManager.tr(" игровых дн.", " in-game days")
        );

        long dayTime = level.getDefaultClockTime() % 24000L;
        addRow("time", tech ? "level.dayTime" : LangManager.tr("Время суток", "Time of Day"), dayTime + " / 24000");

        String weather = level.isThundering() ? (tech ? "thunder" : LangManager.tr("Гроза", "Thunder"))
                : (level.isRaining() ? (tech ? "rain" : LangManager.tr("Дождь", "Rain")) : (tech ? "clear" : LangManager.tr("Ясно", "Clear")));
        addRow("weather", tech ? "level.weather" : LangManager.tr("Погода", "Weather"), weather);

        boolean reducedDebug = mc.player != null && mc.player.isReducedDebugInfo();
        addRow("reduced_debug",
            tech ? "gamerule.reducedDebugInfo" : LangManager.tr("Скрытая отладка F3", "Reduced Debug F3"),
            tech ? String.valueOf(reducedDebug) : boolStr(reducedDebug)
        );

        boolean immediateRespawn = TpsTracker.isImmediateRespawn();
        addRow("imm_respawn",
            tech ? "gamerule.doImmediateRespawn" : LangManager.tr("Мгновенное возрождение", "Immediate Respawn"),
            tech ? String.valueOf(immediateRespawn) : boolStr(immediateRespawn)
        );
    }

    private void addRow(String filterKey, String key, String value) {
        if (!ModConfig.INSTANCE.hiddenRows.contains(filterKey)) {
            rows.add(new InfoRow(key, value));
        }
    }

    private void addRowWithTooltip(String filterKey, String key, String value, String tooltip) {
        if (!ModConfig.INSTANCE.hiddenRows.contains(filterKey)) {
            rows.add(new InfoRow(key, value, tooltip));
        }
    }

    private String boolStr(boolean val) {
        return val ? LangManager.tr("Да", "Yes") : LangManager.tr("Нет", "No");
    }

    private void copyInfoToClipboard() {
        if (this.minecraft == null) return;

                if (ModConfig.INSTANCE.copyJson) {
            com.google.gson.JsonObject obj = new com.google.gson.JsonObject();
            for (InfoRow row : rows) {
                String cleanVal = row.value().replaceAll("§.", "");
                if (row.tooltip() != null) {
                    cleanVal += " (" + row.tooltip().replaceAll("§.", "") + ")";
                }
                obj.addProperty(row.key(), cleanVal);
            }
            this.minecraft.keyboardHandler.setClipboard(
                new com.google.gson.GsonBuilder()
                    .disableHtmlEscaping()
                    .setPrettyPrinting()
                    .create()
                    .toJson(obj)
            );
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("=== SRIs: ").append(LangManager.tr("Информация о сервере", "Server Info")).append(" ===\n");
        for (InfoRow row : rows) {
            sb.append(row.key()).append(": ").append(row.value()).append("\n");
            if (row.tooltip() != null) {
                sb.append("  (").append(row.tooltip()).append(")\n");
            }
        }
        this.minecraft.keyboardHandler.setClipboard(sb.toString().trim());
    }

    private String translatePermission(int level) {
        return switch (level) {
            case 0 -> LangManager.tr("0 (Игрок)", "0 (Player)");
            case 1 -> LangManager.tr("1 (Модератор спавна)", "1 (Spawn Moderator)");
            case 2 -> LangManager.tr("2 (Гейммод / Команды)", "2 (Gamemode / Commands)");
            case 3 -> LangManager.tr("3 (Управление игроками)", "3 (Player Management)");
            case 4 -> LangManager.tr("4 (Полный администратор)", "4 (Full Admin)");
            default -> String.valueOf(level);
        };
    }

    private String translateGameMode(GameType mode) {
        return switch (mode) {
            case SURVIVAL -> LangManager.tr("Выживание", "Survival");
            case CREATIVE -> LangManager.tr("Творческий", "Creative");
            case ADVENTURE -> LangManager.tr("Приключение", "Adventure");
            case SPECTATOR -> LangManager.tr("Наблюдатель", "Spectator");
        };
    }

    private String translateDifficulty(Difficulty difficulty) {
        return switch (difficulty) {
            case PEACEFUL -> LangManager.tr("Мирная", "Peaceful");
            case EASY -> LangManager.tr("Лёгкая", "Easy");
            case NORMAL -> LangManager.tr("Нормальная", "Normal");
            case HARD -> LangManager.tr("Сложная", "Hard");
        };
    }

    private String translateDimension(String id) {
        return switch (id) {
            case "minecraft:overworld" -> LangManager.tr("Верхний мир", "Overworld");
            case "minecraft:the_nether" -> LangManager.tr("Незер", "The Nether");
            case "minecraft:the_end" -> LangManager.tr("Энд", "The End");
            default -> id;
        };
    }

    private int getRowHeight() {
        return ModConfig.INSTANCE.compactRows ? 13 : 16;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int rowHeight = getRowHeight();
        int tableHeight = WIN_HEIGHT - 64;
        int maxScroll = Math.max(0, rows.size() * rowHeight - tableHeight);

        scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - scrollY * rowHeight));
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int winX = (this.width - WIN_WIDTH) / 2;
        int winY = (this.height - WIN_HEIGHT) / 2;

        int winBg = ModConfig.INSTANCE.getWindowBgColor();
        int headerBg = ModConfig.INSTANCE.getHeaderBgColor();
        int rowHeight = getRowHeight();

        graphics.fill(winX - 2, winY - 2, winX + WIN_WIDTH + 2, winY + WIN_HEIGHT + 2, ModConfig.INSTANCE.getBorderColor());
        graphics.fill(winX - 1, winY - 1, winX + WIN_WIDTH + 1, winY + WIN_HEIGHT + 1, 0xFF222222);
        graphics.fill(winX, winY, winX + WIN_WIDTH, winY + WIN_HEIGHT, winBg);
        graphics.fill(winX, winY, winX + WIN_WIDTH, winY + 24, headerBg);

        String titleText = LangManager.tr("Информация о сервере", "Server Information");
        graphics.text(this.font, titleText, winX + 10, winY + 8, ModConfig.INSTANCE.getTitleColor());

        int tableTop = winY + 28;
        int tableBottom = winY + WIN_HEIGHT - 32;
        int dividerX = winX + 150;

        graphics.fill(winX + 6, tableTop - 1, winX + WIN_WIDTH - 6, tableBottom + 1, 0xFF3A3A3A);
        graphics.fill(winX + 7, tableTop, winX + WIN_WIDTH - 7, tableBottom, ModConfig.INSTANCE.getTableBgColor());

        Component hoveredTooltip = null;

        if (settingsButton != null && settingsButton.isHovered()) {
            hoveredTooltip = Component.literal(LangManager.tr("Настройки мода", "Mod Settings"));
        }

        if (isSingleplayer()) {
            graphics.centeredText(
                this.font,
                LangManager.tr("Вы в одиночном мире!", "You are in singleplayer!"),
                winX + WIN_WIDTH / 2,
                tableTop + (tableBottom - tableTop) / 2 - 4,
                0xFFFFFFFF
            );
            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
            if (hoveredTooltip != null) {
                graphics.setTooltipForNextFrame(this.font, hoveredTooltip, mouseX, mouseY);
            }
            return;
        }

        graphics.enableScissor(winX + 7, tableTop, winX + WIN_WIDTH - 7, tableBottom);

        int y = tableTop + 3 - scrollOffset;
        for (int i = 0; i < rows.size(); i++) {
            InfoRow row = rows.get(i);

            if (i % 2 == 0) {
                graphics.fill(winX + 7, y - 2, winX + WIN_WIDTH - 7, y + rowHeight - 3, 0x22FFFFFF);
            }

            if (mouseY >= tableTop && mouseY <= tableBottom
                    && mouseX >= winX + 7 && mouseX <= winX + WIN_WIDTH - 7
                    && mouseY >= y - 2 && mouseY <= y + rowHeight - 3) {
                graphics.fill(winX + 7, y - 2, winX + WIN_WIDTH - 7, y + rowHeight - 3, 0x33FFAA00);
                if (row.tooltip() != null) {
                    hoveredTooltip = Component.literal("§7" + row.tooltip());
                }
            }

            graphics.text(this.font, row.key(), winX + 12, y, 0xFFCCCCCC);
            graphics.text(this.font, row.value(), dividerX + 8, y, 0xFFFFFFFF);

            y += rowHeight;
        }

        graphics.fill(dividerX, tableTop, dividerX + 1, tableBottom, 0xFF444444);
        graphics.disableScissor();

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        if (hoveredTooltip != null) {
            graphics.setTooltipForNextFrame(this.font, hoveredTooltip, mouseX, mouseY);
        }
    }

    private boolean isSingleplayer() {
        Minecraft mc = Minecraft.getInstance();
        return mc.isLocalServer() || mc.getCurrentServer() == null;
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}