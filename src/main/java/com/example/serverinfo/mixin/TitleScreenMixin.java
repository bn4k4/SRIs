package com.example.serverinfo.mixin;

import com.example.serverinfo.ChangelogScreen;
import com.example.serverinfo.LangManager;
import com.example.serverinfo.ModConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {

    @Unique
    private static final Identifier PAPER_ICON = Identifier.withDefaultNamespace("textures/item/paper.png");

    @Unique
    private Button srisChangelogBtn;

    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void addSrisChangelogButton(CallbackInfo ci) {
        if (ModConfig.INSTANCE.hideMainMenuButton) {
            srisChangelogBtn = null;
            return;
        }

        srisChangelogBtn = Button.builder(Component.empty(), button -> {
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(new ChangelogScreen(this));
            }
        })
        .bounds(this.width - 28, 8, 20, 20)
        .tooltip(Tooltip.create(Component.literal(LangManager.tr("SRIs — Список изменений", "SRIs — Changelog"))))
        .build();

        this.addRenderableWidget(srisChangelogBtn);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void renderSrisChangelogIcon(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (srisChangelogBtn != null && srisChangelogBtn.visible) {
            graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                PAPER_ICON,
                srisChangelogBtn.getX() + 2,
                srisChangelogBtn.getY() + 2,
                0.0f, 0.0f,
                16, 16,
                16, 16
            );
        }
    }
}
