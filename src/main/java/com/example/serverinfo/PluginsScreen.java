package com.example.serverinfo;

import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class PluginsScreen extends Screen {
    private final Screen parent;
    private List<PluginEntry> allPlugins = new ArrayList<>();
    private List<PluginEntry> filteredPlugins = new ArrayList<>();

    private EditBox searchBox;
    private Button copyButton;
    private int copyFeedbackTicks = 0;
    private int scrollOffset = 0;

    private static final int WIN_WIDTH = 340;
    private static final int WIN_HEIGHT = 200;

    public record PluginEntry(String name, boolean exact, String reason) {}

        private static final Set<String> IGNORED_PREFIXES = Set.of(
        "minecraft", "bukkit", "spigot", "paper", "purpur", "pufferfish", "folia", "velocity", "bungeecord", "fabric-command-api-v2"
    );


    private static final Map<String, String> COMMAND_SIGNATURES = new LinkedHashMap<>();
    static {
        COMMAND_SIGNATURES.put("essentials", "EssentialsX");
        COMMAND_SIGNATURES.put("ess", "EssentialsX");
        COMMAND_SIGNATURES.put("gm", "EssentialsX");
        COMMAND_SIGNATURES.put("gmc", "EssentialsX");
        COMMAND_SIGNATURES.put("gms", "EssentialsX");
        COMMAND_SIGNATURES.put("fly", "EssentialsX");
        COMMAND_SIGNATURES.put("god", "EssentialsX");
        COMMAND_SIGNATURES.put("tpa", "EssentialsX");
        COMMAND_SIGNATURES.put("tpahere", "EssentialsX");
        COMMAND_SIGNATURES.put("home", "EssentialsX");
        COMMAND_SIGNATURES.put("sethome", "EssentialsX");
        COMMAND_SIGNATURES.put("warp", "EssentialsX");
        COMMAND_SIGNATURES.put("spawn", "EssentialsX");
        COMMAND_SIGNATURES.put("vanish", "EssentialsX / SuperVanish");
        COMMAND_SIGNATURES.put("bal", "EssentialsX / Vault");
        COMMAND_SIGNATURES.put("balance", "EssentialsX / Vault");
        COMMAND_SIGNATURES.put("pay", "EssentialsX / Vault");
        COMMAND_SIGNATURES.put("eco", "EssentialsX / Vault");

        COMMAND_SIGNATURES.put("lp", "LuckPerms");
        COMMAND_SIGNATURES.put("luckperms", "LuckPerms");
        COMMAND_SIGNATURES.put("perm", "LuckPerms");
        COMMAND_SIGNATURES.put("perms", "LuckPerms");

        COMMAND_SIGNATURES.put("we", "WorldEdit");
        COMMAND_SIGNATURES.put("worldedit", "WorldEdit");
        COMMAND_SIGNATURES.put("fawe", "FastAsyncWorldEdit");
        COMMAND_SIGNATURES.put("wg", "WorldGuard");
        COMMAND_SIGNATURES.put("worldguard", "WorldGuard");
        COMMAND_SIGNATURES.put("rg", "WorldGuard");
        COMMAND_SIGNATURES.put("region", "WorldGuard");

        COMMAND_SIGNATURES.put("co", "CoreProtect");
        COMMAND_SIGNATURES.put("coreprotect", "CoreProtect");
        COMMAND_SIGNATURES.put("l", "AuthMe / LoginSecurity");
        COMMAND_SIGNATURES.put("login", "AuthMe / LoginSecurity");
        COMMAND_SIGNATURES.put("reg", "AuthMe / LoginSecurity");
        COMMAND_SIGNATURES.put("register", "AuthMe / LoginSecurity");
        COMMAND_SIGNATURES.put("authme", "AuthMe");

        COMMAND_SIGNATURES.put("mv", "Multiverse-Core");
        COMMAND_SIGNATURES.put("multiverse", "Multiverse-Core");
        COMMAND_SIGNATURES.put("npc", "Citizens");
        COMMAND_SIGNATURES.put("citizens", "Citizens");
        COMMAND_SIGNATURES.put("hd", "HolographicDisplays");
        COMMAND_SIGNATURES.put("dh", "DecentHolograms");
        COMMAND_SIGNATURES.put("cmi", "CMI");
        COMMAND_SIGNATURES.put("papi", "PlaceholderAPI");
        COMMAND_SIGNATURES.put("placeholderapi", "PlaceholderAPI");
        COMMAND_SIGNATURES.put("via", "ViaVersion");
        COMMAND_SIGNATURES.put("viaversion", "ViaVersion");
        COMMAND_SIGNATURES.put("skins", "SkinsRestorer");
        COMMAND_SIGNATURES.put("skin", "SkinsRestorer");
        COMMAND_SIGNATURES.put("skinsrestorer", "SkinsRestorer");
        COMMAND_SIGNATURES.put("tab", "TAB");
        COMMAND_SIGNATURES.put("rtp", "BetterRTP");
        COMMAND_SIGNATURES.put("betterrtp", "BetterRTP");
        COMMAND_SIGNATURES.put("ah", "AuctionHouse");
        COMMAND_SIGNATURES.put("auc", "AuctionHouse");
        COMMAND_SIGNATURES.put("shop", "ShopGUIPlus / EconomyShopGUI");
        COMMAND_SIGNATURES.put("kits", "EssentialsX / PlayerKits");
        COMMAND_SIGNATURES.put("kit", "EssentialsX / PlayerKits");
        COMMAND_SIGNATURES.put("clan", "SimpleClans / Clans");
        COMMAND_SIGNATURES.put("marry", "MarriageMaster");
        COMMAND_SIGNATURES.put("sit", "GSit");
        COMMAND_SIGNATURES.put("lay", "GSit");
        COMMAND_SIGNATURES.put("crawl", "GSit");

        // Античиты
        COMMAND_SIGNATURES.put("grim", "GrimAC");
        COMMAND_SIGNATURES.put("grimac", "GrimAC");
        COMMAND_SIGNATURES.put("vulcan", "Vulcan AntiCheat");
        COMMAND_SIGNATURES.put("matrix", "Matrix AntiCheat");
        COMMAND_SIGNATURES.put("spartan", "Spartan AntiCheat");
        COMMAND_SIGNATURES.put("aac", "AAC");
        COMMAND_SIGNATURES.put("ncp", "NoCheatPlus");
        COMMAND_SIGNATURES.put("intave", "Intave");
        COMMAND_SIGNATURES.put("polar", "Polar AntiCheat");
        COMMAND_SIGNATURES.put("verus", "Verus AntiCheat");

        // Приваты, кланы, РПГ и экономика
        COMMAND_SIGNATURES.put("towny", "Towny");
        COMMAND_SIGNATURES.put("t", "Towny");
        COMMAND_SIGNATURES.put("nation", "Towny");
        COMMAND_SIGNATURES.put("lands", "Lands");
        COMMAND_SIGNATURES.put("claim", "GriefPrevention / Lands");
        COMMAND_SIGNATURES.put("trust", "GriefPrevention");
        COMMAND_SIGNATURES.put("ps", "ProtectionStones");
        COMMAND_SIGNATURES.put("plot", "PlotSquared");
        COMMAND_SIGNATURES.put("p", "PlotSquared");
        COMMAND_SIGNATURES.put("mcmmo", "mcMMO");
        COMMAND_SIGNATURES.put("jobs", "Jobs Reborn");
        COMMAND_SIGNATURES.put("sf", "Slimefun4");
        COMMAND_SIGNATURES.put("slimefun", "Slimefun4");
        COMMAND_SIGNATURES.put("mm", "MythicMobs");
        COMMAND_SIGNATURES.put("mythicmobs", "MythicMobs");
        COMMAND_SIGNATURES.put("qs", "QuickShop");
        COMMAND_SIGNATURES.put("quickshop", "QuickShop");
        COMMAND_SIGNATURES.put("chestshop", "ChestShop");
        COMMAND_SIGNATURES.put("crate", "CrazyCrates / ExcellentCrates");
        COMMAND_SIGNATURES.put("crates", "CrazyCrates / ExcellentCrates");
        COMMAND_SIGNATURES.put("battlepass", "BattlePass");
        COMMAND_SIGNATURES.put("bp", "BattlePass");

        // Модерация, карты, чат и мини-игры
        COMMAND_SIGNATURES.put("ban", "LiteBans / EssentialsX");
        COMMAND_SIGNATURES.put("mute", "LiteBans / EssentialsX");
        COMMAND_SIGNATURES.put("warn", "LiteBans / AdvancedBan");
        COMMAND_SIGNATURES.put("history", "LiteBans");
        COMMAND_SIGNATURES.put("dynmap", "Dynmap");
        COMMAND_SIGNATURES.put("bluemap", "BlueMap");
        COMMAND_SIGNATURES.put("squaremap", "Squaremap");
        COMMAND_SIGNATURES.put("bw", "BedWars1058 / ScreamingBedWars");
        COMMAND_SIGNATURES.put("sw", "SkyWars");
        COMMAND_SIGNATURES.put("duel", "Duels");
        COMMAND_SIGNATURES.put("duels", "Duels");
        COMMAND_SIGNATURES.put("spark", "spark");
        COMMAND_SIGNATURES.put("discordsrv", "DiscordSRV");
        COMMAND_SIGNATURES.put("chatty", "Chatty");
        COMMAND_SIGNATURES.put("venturechat", "VentureChat");
        COMMAND_SIGNATURES.put("deluxemenus", "DeluxeMenus");
        COMMAND_SIGNATURES.put("dm", "DeluxeMenus");
    }

    private static final Map<String, String> CHANNEL_SIGNATURES = new LinkedHashMap<>();
    static {
        CHANNEL_SIGNATURES.put("worldedit", "WorldEdit");
        CHANNEL_SIGNATURES.put("fawe", "FastAsyncWorldEdit");
        CHANNEL_SIGNATURES.put("luckperms", "LuckPerms");
        CHANNEL_SIGNATURES.put("viaversion", "ViaVersion");
        CHANNEL_SIGNATURES.put("via", "ViaVersion");
        CHANNEL_SIGNATURES.put("geyser", "GeyserMC (Bedrock)");
        CHANNEL_SIGNATURES.put("floodgate", "Floodgate (Bedrock)");
        CHANNEL_SIGNATURES.put("voicechat", "Simple Voice Chat");
        CHANNEL_SIGNATURES.put("plasmovoice", "Plasmo Voice");
        CHANNEL_SIGNATURES.put("emotecraft", "Emotecraft");
        CHANNEL_SIGNATURES.put("xaerominimap", "Xaero's Minimap");
        CHANNEL_SIGNATURES.put("xaeroworldmap", "Xaero's World Map");
        CHANNEL_SIGNATURES.put("journeymap", "JourneyMap");
        CHANNEL_SIGNATURES.put("itemsadder", "ItemsAdder");
        CHANNEL_SIGNATURES.put("oraxen", "Oraxen");
        CHANNEL_SIGNATURES.put("nexo", "Nexo");
        CHANNEL_SIGNATURES.put("lunarclient", "Lunar Client API");
        CHANNEL_SIGNATURES.put("badlion", "Badlion Client API");
        CHANNEL_SIGNATURES.put("labymod", "LabyMod API");
        CHANNEL_SIGNATURES.put("authme", "AuthMe");
        CHANNEL_SIGNATURES.put("tab", "TAB");
        CHANNEL_SIGNATURES.put("cmi", "CMI");
        CHANNEL_SIGNATURES.put("essentials", "EssentialsX");
        CHANNEL_SIGNATURES.put("multiverse", "Multiverse-Core");
        CHANNEL_SIGNATURES.put("skinsrestorer", "SkinsRestorer");
        CHANNEL_SIGNATURES.put("grim", "GrimAC");
        CHANNEL_SIGNATURES.put("vulcan", "Vulcan AntiCheat");
        CHANNEL_SIGNATURES.put("matrix", "Matrix AntiCheat");

        CHANNEL_SIGNATURES.put("coreprotect", "CoreProtect");
        CHANNEL_SIGNATURES.put("dynmap", "Dynmap");
        CHANNEL_SIGNATURES.put("bluemap", "BlueMap");
        CHANNEL_SIGNATURES.put("squaremap", "Squaremap");
        CHANNEL_SIGNATURES.put("discordsrv", "DiscordSRV");
        CHANNEL_SIGNATURES.put("mythicmobs", "MythicMobs");
        CHANNEL_SIGNATURES.put("modelengine", "ModelEngine");
        CHANNEL_SIGNATURES.put("protocollib", "ProtocolLib");
        CHANNEL_SIGNATURES.put("packetevents", "PacketEvents");
        CHANNEL_SIGNATURES.put("geysermc", "GeyserMC (Bedrock)");
        CHANNEL_SIGNATURES.put("spark", "spark");
        CHANNEL_SIGNATURES.put("worldguard", "WorldGuard");
        CHANNEL_SIGNATURES.put("betterrtp", "BetterRTP");
        CHANNEL_SIGNATURES.put("auctionhouse", "AuctionHouse");
        CHANNEL_SIGNATURES.put("plotsquared", "PlotSquared");
        CHANNEL_SIGNATURES.put("griefprevention", "GriefPrevention");
        CHANNEL_SIGNATURES.put("mcmmo", "mcMMO");
        CHANNEL_SIGNATURES.put("jobs", "Jobs Reborn");
        CHANNEL_SIGNATURES.put("slimefun", "Slimefun4");
        CHANNEL_SIGNATURES.put("deluxemenus", "DeluxeMenus");
        CHANNEL_SIGNATURES.put("citizens", "Citizens");
        CHANNEL_SIGNATURES.put("decentholograms", "DecentHolograms");
        CHANNEL_SIGNATURES.put("placeholderapi", "PlaceholderAPI");
        CHANNEL_SIGNATURES.put("litebans", "LiteBans");

    }

    public PluginsScreen(Screen parent) {
        super(Component.literal("SRIs — Plugins"));
        this.parent = parent;
    }

    public static List<PluginEntry> detectServerPlugins() {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener connection = mc.getConnection();
        if (connection == null) {
            return List.of();
        }

        Map<String, Boolean> exactStatus = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, List<String>> reasonsMap = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        // 1. Сетевые каналы (Plugin Messaging Channels)
        for (String channel : ServerChannelTracker.getChannels()) {
            int colonIdx = channel.indexOf(':');
            if (colonIdx > 0) {
                String namespace = channel.substring(0, colonIdx).toLowerCase();
                if (!IGNORED_PREFIXES.contains(namespace)) {
                    String resolvedName = CHANNEL_SIGNATURES.getOrDefault(namespace, formatPluginName(namespace));
                    exactStatus.put(resolvedName, true);
                    reasonsMap.computeIfAbsent(resolvedName, k -> new ArrayList<>())
                        .add(LangManager.tr("Сетевой канал: ", "Channel: ") + channel);
                }
            }
        }

        // 2. Дерево команд (префиксы и сигнатуры)
        if (connection.getCommands() != null) {
            for (CommandNode<?> node : connection.getCommands().getRoot().getChildren()) {
                String cmdName = node.getName().toLowerCase();
                int colonIdx = cmdName.indexOf(':');

                if (colonIdx > 0) {
                    String prefix = cmdName.substring(0, colonIdx);
                    if (!IGNORED_PREFIXES.contains(prefix)) {
                        String resolvedName = CHANNEL_SIGNATURES.getOrDefault(prefix, formatPluginName(prefix));
                        exactStatus.put(resolvedName, true);
                        reasonsMap.computeIfAbsent(resolvedName, k -> new ArrayList<>())
                            .add(LangManager.tr("Префикс: ", "Prefix: ") + prefix + ":");
                    }
                } else {
                    String matchedPlugin = COMMAND_SIGNATURES.get(cmdName);
                    if (matchedPlugin != null && !exactStatus.getOrDefault(matchedPlugin, false)) {
                        exactStatus.put(matchedPlugin, false);
                        reasonsMap.computeIfAbsent(matchedPlugin, k -> new ArrayList<>())
                            .add(LangManager.tr("По команде: /", "By command: /") + cmdName);
                    }
                }
            }
        }

        List<PluginEntry> result = new ArrayList<>();
        for (String name : exactStatus.keySet()) {
            boolean isExact = exactStatus.get(name);
            List<String> list = reasonsMap.getOrDefault(name, List.of());
            String reason = list.stream().distinct().limit(3).collect(Collectors.joining(" | "));
            result.add(new PluginEntry(name, isExact, reason));
        }
                if ("alphabet".equals(ModConfig.INSTANCE.pluginSort)) {
            result.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        } else {
            result.sort((a, b) -> {
                if (a.exact() != b.exact()) {
                    return a.exact() ? -1 : 1;
                }
                return a.name().compareToIgnoreCase(b.name());
            });
        }
        return result;
    }

    private static String formatPluginName(String raw) {
        if (raw.isEmpty()) return raw;
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    @Override
    protected void init() {
        allPlugins = detectServerPlugins();
        filteredPlugins = new ArrayList<>(allPlugins);

        int winX = (this.width - WIN_WIDTH) / 2;
        int winY = (this.height - WIN_HEIGHT) / 2;

        searchBox = new EditBox(this.font, winX + 8, winY + 28, WIN_WIDTH - 16, 18, Component.literal(LangManager.tr("Поиск", "Search")));
        searchBox.setHint(Component.literal(LangManager.tr("Поиск плагина...", "Search plugin...")));
        searchBox.setResponder(this::onSearchChanged);
        this.addRenderableWidget(searchBox);

        copyButton = Button.builder(Component.literal(LangManager.tr("Копировать", "Copy")), button -> {
            copyPluginsToClipboard();
            copyButton.setMessage(Component.literal(LangManager.tr("§a✔ Скопировано!", "§a✔ Copied!")));
            copyFeedbackTicks = 40;
        })
        .bounds(winX + 10, winY + WIN_HEIGHT - 26, 155, 20)
        .build();
        this.addRenderableWidget(copyButton);

        this.addRenderableWidget(
            Button.builder(Component.literal(LangManager.tr("Назад", "Back")), button -> this.onClose())
                .bounds(winX + 175, winY + WIN_HEIGHT - 26, 155, 20)
                .build()
        );
    }

    @Override
    public void tick() {
        super.tick();
        if (copyFeedbackTicks > 0) {
            copyFeedbackTicks--;
            if (copyFeedbackTicks == 0 && copyButton != null) {
                copyButton.setMessage(Component.literal(LangManager.tr("Копировать", "Copy")));
            }
        }
    }

    private void onSearchChanged(String query) {
        String q = query.trim().toLowerCase();
        if (q.isEmpty()) {
            filteredPlugins = new ArrayList<>(allPlugins);
        } else {
            filteredPlugins = allPlugins.stream()
                .filter(p -> p.name().toLowerCase().contains(q) || p.reason().toLowerCase().contains(q))
                .collect(Collectors.toList());
        }
        scrollOffset = 0;
    }

    private void copyPluginsToClipboard() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== ").append(LangManager.tr("Найденные плагины", "Detected Plugins")).append(" (").append(filteredPlugins.size()).append(") ===\n");
        if (filteredPlugins.isEmpty()) {
            sb.append(LangManager.tr("Плагины скрыты или не обнаружены", "Plugins are hidden or not detected"));
        } else {
            for (PluginEntry p : filteredPlugins) {
                sb.append("- ").append(p.name())
                  .append(p.exact() ? LangManager.tr(" [Точно]", " [Exact]") : LangManager.tr(" [По команде]", " [By Cmd]"))
                  .append(" (").append(p.reason()).append(")\n");
            }
        }
        if (this.minecraft != null) {
            this.minecraft.keyboardHandler.setClipboard(sb.toString().trim());
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int rowHeight = ModConfig.INSTANCE.compactRows ? 13 : 16;
        int tableHeight = WIN_HEIGHT - 84;
        int maxScroll = Math.max(0, filteredPlugins.size() * rowHeight - tableHeight);

        scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - scrollY * rowHeight));
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int winX = (this.width - WIN_WIDTH) / 2;
        int winY = (this.height - WIN_HEIGHT) / 2;

        int accent = ModConfig.INSTANCE.getAccentColor();
        int winBg = ModConfig.INSTANCE.getWindowBgColor();
        int headerBg = ModConfig.INSTANCE.getHeaderBgColor();
        int rowHeight = ModConfig.INSTANCE.compactRows ? 13 : 16;

        graphics.fill(winX - 2, winY - 2, winX + WIN_WIDTH + 2, winY + WIN_HEIGHT + 2, ModConfig.INSTANCE.getBorderColor());
        graphics.fill(winX - 1, winY - 1, winX + WIN_WIDTH + 1, winY + WIN_HEIGHT + 1, 0xFF222222);
        graphics.fill(winX, winY, winX + WIN_WIDTH, winY + WIN_HEIGHT, winBg);
        graphics.fill(winX, winY, winX + WIN_WIDTH, winY + 24, headerBg);

        String headerTitle = LangManager.tr("Плагины сервера", "Server Plugins") + " (" + filteredPlugins.size() + ")";
        graphics.text(this.font, headerTitle, winX + 10, winY + 8, ModConfig.INSTANCE.getTitleColor());

        int tableTop = winY + 50;
        int tableBottom = winY + WIN_HEIGHT - 32;

        graphics.fill(winX + 6, tableTop - 1, winX + WIN_WIDTH - 6, tableBottom + 1, 0xFF3A3A3A);
        graphics.fill(winX + 7, tableTop, winX + WIN_WIDTH - 7, tableBottom, ModConfig.INSTANCE.getTableBgColor());

        Component hoveredTooltip = null;

        graphics.enableScissor(winX + 7, tableTop, winX + WIN_WIDTH - 7, tableBottom);

        if (filteredPlugins.isEmpty()) {
            String emptyMsg = allPlugins.isEmpty()
                ? LangManager.tr("Плагины скрыты или не обнаружены", "Plugins are hidden or not detected")
                : LangManager.tr("Ничего не найдено", "Nothing found");
            graphics.centeredText(
                this.font,
                Component.literal(emptyMsg),
                winX + WIN_WIDTH / 2,
                tableTop + 40,
                0xFFAAAAAA
            );
        } else {
            int y = tableTop + 4 - scrollOffset;
            for (int i = 0; i < filteredPlugins.size(); i++) {
                PluginEntry entry = filteredPlugins.get(i);

                if (i % 2 == 0) {
                    graphics.fill(winX + 8, y - 2, winX + WIN_WIDTH - 8, y + rowHeight - 4, 0x33FFFFFF);
                }

                String bullet = entry.exact() ? "§a• §f" : "§e• §f";
                graphics.text(this.font, bullet + entry.name(), winX + 14, y, 0xFFFFFFFF);

                String tag = entry.exact()
                    ? LangManager.tr("§a[Точно]", "§a[Exact]")
                    : LangManager.tr("§e[По команде]", "§e[By Cmd]");
                int tagWidth = this.font.width(tag);
                int tagX = winX + WIN_WIDTH - 14 - tagWidth;
                graphics.text(this.font, tag, tagX, y, 0xFFFFFFFF);

                if (mouseY >= tableTop && mouseY <= tableBottom
                        && mouseX >= tagX - 2 && mouseX <= tagX + tagWidth + 2
                        && mouseY >= y - 2 && mouseY <= y + rowHeight - 4) {
                    hoveredTooltip = Component.literal("§7" + entry.reason());
                }

                y += rowHeight;
            }
        }

        graphics.disableScissor();

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        if (hoveredTooltip != null) {
            graphics.setTooltipForNextFrame(this.font, hoveredTooltip, mouseX, mouseY);
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}
