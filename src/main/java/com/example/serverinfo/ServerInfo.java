package com.example.serverinfo;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;

public class ServerInfo implements ModInitializer {
    private static boolean wasKeyDown = false;
    private static boolean wasPluginsKeyDown = false;

    @Override
    public void onInitialize() {
        ModConfig.load();

        // Сброс замеров TPS и каналов при входе/выходе с сервера
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            TpsTracker.reset();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            TpsTracker.reset();
        });

        // Клиентские команды /sris, /sris settings, /sris changelog
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(
                ClientCommands.literal("sris")
                    .executes(context -> {
                        Minecraft mc = Minecraft.getInstance();
                        mc.execute(() -> mc.gui.setScreen(new ServerInfoScreen(null)));
                        return 1;
                    })
                    .then(ClientCommands.literal("settings")
                        .executes(context -> {
                            Minecraft mc = Minecraft.getInstance();
                            mc.execute(() -> mc.gui.setScreen(new SettingsScreen(null)));
                            return 1;
                        })
                    )
                    .then(ClientCommands.literal("changelog")
                        .executes(context -> {
                            Minecraft mc = Minecraft.getInstance();
                            mc.execute(() -> mc.gui.setScreen(new ChangelogScreen(null)));
                            return 1;
                        })
                    )
            );
        });

        // Открытие по горячим клавишам
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.gui.screen() != null) {
                wasKeyDown = false;
                wasPluginsKeyDown = false;
                return;
            }

            int key = ModConfig.INSTANCE.openKeyCode;
            if (key == InputConstants.UNKNOWN.getValue()) {
                wasKeyDown = false;
            } else {
                boolean isDown = InputConstants.isKeyDown(key);
                if (isDown && !wasKeyDown) {
                    client.gui.setScreen(new ServerInfoScreen(null));
                }
                wasKeyDown = isDown;
            }

            int pKey = ModConfig.INSTANCE.pluginsKeyCode;
            if (pKey == InputConstants.UNKNOWN.getValue()) {
                wasPluginsKeyDown = false;
            } else {
                boolean isPDown = InputConstants.isKeyDown(pKey);
                if (isPDown && !wasPluginsKeyDown) {
                    boolean singleplayer = client.isLocalServer() || client.getCurrentServer() == null;
                    if (!singleplayer) {
                        client.gui.setScreen(new PluginsScreen(null));
                    }
                }
                wasPluginsKeyDown = isPDown;
            }
        });
    }
}
