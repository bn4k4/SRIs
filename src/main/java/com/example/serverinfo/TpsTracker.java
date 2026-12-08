package com.example.serverinfo;

import java.util.ArrayDeque;
import java.util.Deque;

public class TpsTracker {
    private static final Deque<Float> SAMPLES = new ArrayDeque<>();
    private static long lastGameTime = -1;
    private static long lastRealTimeMs = -1;

    private static String resourcePackStatus = "Нет";
    private static boolean secureChat = false;
    private static int permissionLevel = 0;
    private static boolean flatWorld = false;
    private static boolean immediateRespawn = false;

    public static void onTimeUpdate(long gameTime) {
        long now = System.currentTimeMillis();
        if (lastGameTime != -1 && lastRealTimeMs != -1) {
            long deltaTicks = gameTime - lastGameTime;
            long deltaMs = now - lastRealTimeMs;
            if (deltaTicks > 0 && deltaMs > 100) {
                float tps = Math.min(20.0f, (deltaTicks * 1000.0f) / deltaMs);
                synchronized (SAMPLES) {
                    if (SAMPLES.size() >= 10) {
                        SAMPLES.pollFirst();
                    }
                    SAMPLES.addLast(tps);
                }
            }
        }
        lastGameTime = gameTime;
        lastRealTimeMs = now;
    }

    public static float getTps() {
        synchronized (SAMPLES) {
            if (SAMPLES.isEmpty()) return 20.0f;
            float sum = 0;
            for (float s : SAMPLES) sum += s;
            return sum / SAMPLES.size();
        }
    }

    public static boolean hasSamples() {
        synchronized (SAMPLES) {
            return !SAMPLES.isEmpty();
        }
    }

    public static void setResourcePackStatus(boolean required) {
        resourcePackStatus = required ? "Обязательный" : "По желанию";
    }

    public static String getResourcePackStatus(boolean technical) {
        if (technical) {
            return switch (resourcePackStatus) {
                case "Обязательный" -> "required";
                case "По желанию" -> "optional";
                default -> "none";
            };
        }
        return resourcePackStatus;
    }

    public static void setSecureChat(boolean enforced) {
        secureChat = enforced;
    }

    public static boolean isSecureChat() {
        return secureChat;
    }

    public static void setPermissionLevel(int level) {
        permissionLevel = level;
    }

    public static int getPermissionLevel() {
        return permissionLevel;
    }

    public static void setFlatWorld(boolean flat) {
        flatWorld = flat;
    }

    public static boolean isFlatWorld() {
        return flatWorld;
    }

    public static void setImmediateRespawn(boolean immediate) {
        immediateRespawn = immediate;
    }

    public static boolean isImmediateRespawn() {
        return immediateRespawn;
    }

    public static void reset() {
        synchronized (SAMPLES) {
            SAMPLES.clear();
            serverViewDistance = 0;
            serverResourcePackState = 0;
        }
        lastGameTime = -1;
        lastRealTimeMs = -1;
        resourcePackStatus = "Нет";
        secureChat = false;
        permissionLevel = 0;
        flatWorld = false;
        immediateRespawn = false;
    }

    private static int serverViewDistance = 0;

    public static void setServerViewDistance(int dist) {
        serverViewDistance = dist;
    }

    public static int getServerViewDistance() {
        return serverViewDistance;
    }

    private static int serverResourcePackState = 0; // 0 = нет, 1 = опциональный, 2 = обязательный

    public static void setServerResourcePack(boolean required) {
        serverResourcePackState = required ? 2 : 1;
    }

    public static int getServerResourcePackState() {
        return serverResourcePackState;
    }

}
