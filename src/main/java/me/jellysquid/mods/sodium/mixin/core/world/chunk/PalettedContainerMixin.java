package me.jellysquid.mods.sodium.mixin.core.world.chunk;

import me.jellysquid.mods.sodium.client.world.PaletteStorageExtended;
import me.jellysquid.mods.sodium.client.world.ReadableContainerExtended;
import me.jellysquid.mods.sodium.client.world.SectionSharing;
import me.jellysquid.mods.sodium.client.world.SectionSnapshots;
import me.jellysquid.mods.sodium.client.world.SharedStates;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.IdMap;
import net.minecraft.util.BitStorage;
import net.minecraft.world.level.chunk.Palette;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainer.Data;
import net.minecraft.world.level.chunk.PalettedContainer.Strategy;
import net.minecraft.world.level.chunk.PalettedContainerRO;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Objects;

@Mixin(PalettedContainer.class)
public abstract class PalettedContainerMixin<T> implements ReadableContainerExtended<T>, SharedStates {

    @Shadow
    private volatile PalettedContainer.Data<T> data;

    @Shadow
    @Final
    private PalettedContainer.Strategy strategy;

    @Shadow
    @Final
    private IdMap<T> registry;

    @Shadow
    public abstract PalettedContainer<T> copy();

    @Shadow
    protected abstract PalettedContainer.Data<T> createOrReuseData(PalettedContainer.Data<T> data, int bits);

    @Unique
    private boolean embeddium$shared;

    @Unique
    private boolean embeddium$foreign;

    @Invoker("<init>")
    static <T> PalettedContainer<T> embeddium$create(IdMap<T> registry, PalettedContainer.Strategy strategy, PalettedContainer.Data<T> data) {
        throw new AssertionError();
    }

    @Unique
    private void embeddium$unshare() {
        if (this.embeddium$shared) {
            this.embeddium$shared = false;
            PalettedContainer.Data<T> old = this.data;
            if (this.embeddium$foreign) {
                this.embeddium$foreign = false;
                PalettedContainer.Data<T> fresh = this.createOrReuseData(null, old.storage().getBits());
                fresh.copyFrom(old.palette(), old.storage());
                this.data = fresh;
            } else {
                this.data = old.copy();
            }
        }
    }

    @Override
    public Object embeddium$share() {
        this.embeddium$shared = true;
        return this.data;
    }

    @Inject(method = "read(Lnet/minecraft/network/FriendlyByteBuf;)V", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings("unchecked")
    private void embeddium$adoptSharedStates(FriendlyByteBuf buffer, CallbackInfo ci) {
        if (this.strategy != PalettedContainer.Strategy.SECTION_STATES) {
            return;
        }
        Object peeked = SectionSharing.peek();
        if (peeked == null) {
            return;
        }
        PalettedContainer.Data<T> data = (PalettedContainer.Data<T>) peeked;
        if (SectionSharing.take(buffer, data.storage().getBits()) != peeked) {
            return;
        }
        this.data = data;
        this.embeddium$shared = true;
        this.embeddium$foreign = true;
        ci.cancel();
    }

    @Inject(method = "copy()Lnet/minecraft/world/level/chunk/PalettedContainer;", at = @At("HEAD"), cancellable = true)
    private void embeddium$copyForeign(CallbackInfoReturnable<PalettedContainer<T>> cir) {
        if (!this.embeddium$foreign) {
            return;
        }
        this.embeddium$shared = true;
        PalettedContainer<T> copy = embeddium$create(this.registry, this.strategy, this.data);
        PalettedContainerMixin<T> mixin = (PalettedContainerMixin<T>) (Object) copy;
        mixin.embeddium$shared = true;
        mixin.embeddium$foreign = true;
        cir.setReturnValue(copy);
    }

    @Inject(method = "getAndSet(ILjava/lang/Object;)Ljava/lang/Object;", at = @At("HEAD"))
    private void embeddium$unshareBeforeGetAndSet(int index, T value, CallbackInfoReturnable<T> cir) {
        this.embeddium$unshare();
    }

    @Inject(method = "set(ILjava/lang/Object;)V", at = @At("HEAD"))
    private void embeddium$unshareBeforeSet(int index, T value, CallbackInfo ci) {
        this.embeddium$unshare();
    }

    @Inject(method = "onResize(ILjava/lang/Object;)I", at = @At("HEAD"))
    private void embeddium$unshareBeforeResize(int bits, T value, CallbackInfoReturnable<Integer> cir) {
        this.embeddium$unshare();
    }

    @ModifyArg(method = "read(Lnet/minecraft/network/FriendlyByteBuf;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/PalettedContainer;createOrReuseData(Lnet/minecraft/world/level/chunk/PalettedContainer$Data;I)Lnet/minecraft/world/level/chunk/PalettedContainer$Data;"), index = 0)
    private PalettedContainer.Data<T> embeddium$freshDataOnRead(PalettedContainer.Data<T> old) {
        this.embeddium$shared = false;
        this.embeddium$foreign = false;
        return null;
    }

    @Override
    public void sodium$unpack(T[] values) {
        var indexer = Objects.requireNonNull(this.strategy);

        if (values.length != indexer.size()) {
            throw new IllegalArgumentException("Array is wrong size");
        }

        var data = Objects.requireNonNull(this.data, "PalettedContainer must have data");

        var storage = (PaletteStorageExtended) data.storage();
        storage.sodium$unpack(values, data.palette());
    }

    @Override
    public void sodium$unpack(T[] values, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        var indexer = Objects.requireNonNull(this.strategy);

        if (values.length != indexer.size()) {
            throw new IllegalArgumentException("Array is wrong size");
        }

        var data = Objects.requireNonNull(this.data, "PalettedContainer must have data");

        var storage = data.storage();
        var palette = data.palette();

        for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int x = minX; x <= maxX; x++) {
                    int localBlockIndex = indexer.getIndex(x, y, z);

                    int paletteIndex = storage.get(localBlockIndex);
                    var paletteValue =  palette.valueFor(paletteIndex);

                    values[localBlockIndex] = Objects.requireNonNull(paletteValue, "Palette does not contain entry for value in storage");
                }
            }
        }
    }

    @Override
    public PalettedContainerRO<T> sodium$copy() {
        if (!SectionSnapshots.enabled) {
            return this.copy();
        }
        this.embeddium$shared = true;
        PalettedContainer<T> snapshot = embeddium$create(this.registry, this.strategy, this.data);
        ((PalettedContainerMixin<T>) (Object) snapshot).embeddium$shared = true;
        ((PalettedContainerMixin<T>) (Object) snapshot).embeddium$foreign = this.embeddium$foreign;
        return snapshot;
    }
}
