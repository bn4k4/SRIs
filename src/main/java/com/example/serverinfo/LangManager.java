package com.example.serverinfo;

import net.minecraft.client.Minecraft;

public class LangManager {
    public static boolean isRussian() {
        String lang = ModConfig.INSTANCE.language;
        if ("ru".equals(lang)) return true;
        if ("en".equals(lang)) return false;
        // Режим "auto" — смотрим язык клиента Minecraft
        String mcLang = Minecraft.getInstance().options.languageCode;
        return mcLang != null && mcLang.toLowerCase().startsWith("ru");
    }

    public static String tr(String ru, String en) {
        return isRussian() ? ru : en;
    }
}
