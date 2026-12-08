package com.example.serverinfo;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.resources.Identifier;
import java.util.HashSet;
import java.util.Set;

public class ServerChannelTracker {
    public static void init() {

    }

    public static Set<String> getChannels() {
        Set<String> result = new HashSet<>();
        for (Identifier id : ClientPlayNetworking.getSendable()) {
            result.add(id.toString());
        }
        return result;
    }
}
