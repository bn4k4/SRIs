package com.example.serverinfo.mixin;

import com.example.serverinfo.ModConfig;
import com.example.serverinfo.ServerInfoScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {

    protected PauseScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void addServerInfoButton(CallbackInfo ci) {
        if (ModConfig.INSTANCE.hidePauseButton) {
            return;
        }

        String text = ModConfig.INSTANCE.pauseButtonText;
        if (text == null || text.isBlank()) {
            text = "SRIs";
        }

        int btnWidth = Math.max(40, this.font.width(text) + 16);
        int btnHeight = 20;

        int x = switch (ModConfig.INSTANCE.pauseButtonPos) {
            case "top_left", "bottom_left" -> 8;
            default -> this.width - btnWidth - 8;
        };

        int y = switch (ModConfig.INSTANCE.pauseButtonPos) {
            case "bottom_left", "bottom_right" -> this.height - btnHeight - 8;
            default -> 8;
        };

        Button btn = Button.builder(Component.literal(text), button -> {
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(new ServerInfoScreen(this));
            }
        })
        .bounds(x, y, btnWidth, btnHeight)
        .build();

        btn.setAlpha(ModConfig.INSTANCE.pauseButtonAlpha);
        this.addRenderableWidget(btn);
    }
}
