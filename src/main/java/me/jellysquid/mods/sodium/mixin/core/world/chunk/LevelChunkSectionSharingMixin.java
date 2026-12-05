package me.jellysquid.mods.sodium.mixin.core.world.chunk;

import me.jellysquid.mods.sodium.client.world.SectionSharing;
import me.jellysquid.mods.sodium.client.world.SharedStates;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelChunkSection.class)
public class LevelChunkSectionSharingMixin {
    @Inject(method = "read", at = @At("HEAD"))
    private void embeddium$pickSharedStates(FriendlyByteBuf buffer, CallbackInfo ci) {
        SectionSharing.nextSection(buffer);
    }

    @Redirect(method = "write", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/PalettedContainer;write(Lnet/minecraft/network/FriendlyByteBuf;)V"))
    private void embeddium$captureStates(PalettedContainer<BlockState> states, FriendlyByteBuf buffer) {
        if (!SectionSharing.capturing()) {
            states.write(buffer);
            return;
        }
        Object data = ((SharedStates) states).embeddium$share();
        int start = buffer.writerIndex();
        states.write(buffer);
        SectionSharing.captured(data, start, buffer.writerIndex() - start);
    }
}
