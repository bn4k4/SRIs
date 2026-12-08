package com.example.serverinfo.mixin;

import com.example.serverinfo.TpsTracker;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {

    @Inject(method = "handleLogin", at = @At("HEAD"))
    private void onLogin(ClientboundLoginPacket packet, CallbackInfo ci) {
        TpsTracker.reset();
        TpsTracker.setSecureChat(packet.enforcesSecureChat());
        TpsTracker.setFlatWorld(packet.commonPlayerSpawnInfo().isFlat());
        TpsTracker.setImmediateRespawn(!packet.showDeathScreen());
        TpsTracker.setServerViewDistance(packet.chunkRadius());
    }

    @Inject(method = "handleGameEvent", at = @At("HEAD"))
    private void onGameEvent(ClientboundGameEventPacket packet, CallbackInfo ci) {
        if (packet.getEvent() == ClientboundGameEventPacket.IMMEDIATE_RESPAWN) {
            TpsTracker.setImmediateRespawn(packet.getParam() == 1.0f);
        }
    }

    @Inject(method = "handleSetTime", at = @At("HEAD"))
    private void onSetTime(ClientboundSetTimePacket packet, CallbackInfo ci) {
        TpsTracker.onTimeUpdate(packet.gameTime());
    }

    @Inject(method = "handleEntityEvent", at = @At("HEAD"))
    private void onEntityEvent(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        byte eventId = packet.getEventId();
        if (eventId >= 24 && eventId <= 28) {
            TpsTracker.setPermissionLevel(eventId - 24);
        }
    }
}
