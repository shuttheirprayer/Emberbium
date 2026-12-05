package me.jellysquid.mods.sodium.mixin.core.world.chunk;

import me.jellysquid.mods.sodium.client.world.SectionSharing;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

@Mixin(LevelChunk.class)
public class LevelChunkSharingMixin {
    @Inject(method = "replaceWithPacketData", at = @At("HEAD"))
    private void embeddium$beginSharedRead(FriendlyByteBuf buffer, CompoundTag heightmaps, Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> output, CallbackInfo ci) {
        SectionSharing.begin(buffer);
    }

    @Inject(method = "replaceWithPacketData", at = @At("RETURN"))
    private void embeddium$endSharedRead(FriendlyByteBuf buffer, CompoundTag heightmaps, Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> output, CallbackInfo ci) {
        SectionSharing.end();
    }
}
