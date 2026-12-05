package me.jellysquid.mods.sodium.mixin.core.world.chunk;

import com.mojang.blaze3d.systems.RenderSystem;
import me.jellysquid.mods.sodium.client.world.SectionSharing;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientboundLevelChunkPacketData.class)
public class ChunkPacketDataSharingMixin {
    @Unique
    private static SectionSharing.Capture embeddium$lastCapture;

    @Unique
    private SectionSharing.Capture embeddium$capture;

    @Inject(method = "extractChunkData", at = @At("HEAD"))
    private static void embeddium$beginCapture(FriendlyByteBuf buffer, LevelChunk chunk, CallbackInfo ci) {
        embeddium$lastCapture = null;
        SectionSharing.endCapture();
        if (!SectionSharing.enabled || !(chunk.getLevel() instanceof ServerLevel level)) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (server.isDedicatedServer() || server.isPublished() || !server.isSameThread() || buffer.writerIndex() != 0) {
            return;
        }
        SectionSharing.beginCapture(chunk.getSections().length);
    }

    @Inject(method = "extractChunkData", at = @At("TAIL"))
    private static void embeddium$endCapture(FriendlyByteBuf buffer, LevelChunk chunk, CallbackInfo ci) {
        if (SectionSharing.capturing()) {
            embeddium$lastCapture = SectionSharing.endCapture();
        }
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/chunk/LevelChunk;)V", at = @At("TAIL"))
    private void embeddium$keepCapture(LevelChunk chunk, CallbackInfo ci) {
        this.embeddium$capture = embeddium$lastCapture;
        embeddium$lastCapture = null;
    }

    @Inject(method = "getReadBuffer", at = @At("RETURN"))
    private void embeddium$offerCapture(CallbackInfoReturnable<FriendlyByteBuf> cir) {
        if (this.embeddium$capture != null && RenderSystem.isOnRenderThread()) {
            SectionSharing.offer(cir.getReturnValue(), this.embeddium$capture);
        }
    }
}
