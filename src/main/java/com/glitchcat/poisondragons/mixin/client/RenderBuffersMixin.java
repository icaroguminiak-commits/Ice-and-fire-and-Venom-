package com.glitchcat.poisondragons.mixin.client;

import com.glitchcat.poisondragons.client.gear.GearRenderTypes;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.SortedMap;

/** Lugar próprio, no fim da fila, para os reflexos: como o brilho de encantamento, eles só aparecem sobre o que já foi desenhado. */
@Mixin(RenderBuffers.class)
public abstract class RenderBuffersMixin {
    @Shadow
    @Final
    private SortedMap<RenderType, BufferBuilder> fixedBuffers;

    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void poisondragons$sheens(CallbackInfo ci) {
        GearRenderTypes.items().forEach(t -> this.fixedBuffers.put(t, new BufferBuilder(t.bufferSize())));
        GearRenderTypes.auras().forEach(t -> this.fixedBuffers.put(t, new BufferBuilder(t.bufferSize())));
        GearRenderTypes.armors().forEach(t -> this.fixedBuffers.put(t, new BufferBuilder(t.bufferSize())));
    }
}
