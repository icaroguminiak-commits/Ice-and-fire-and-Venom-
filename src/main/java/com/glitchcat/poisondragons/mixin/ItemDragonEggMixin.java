package com.glitchcat.poisondragons.mixin;

import com.github.alexthe666.iceandfire.item.ItemDragonEgg;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Colocar um ovo nativo que carrega genoma (NBT) passa o genoma para a entidade do ovo. */
@Mixin(value = ItemDragonEgg.class, remap = false)
public abstract class ItemDragonEggMixin {
    @Unique
    private static final ThreadLocal<ItemStack> POISONDRAGONS_STACK = new ThreadLocal<>();

    @Inject(method = {"useOn", "m_6225_"}, at = @At("HEAD"))
    private void poisondragons$rememberStack(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        POISONDRAGONS_STACK.set(context.getItemInHand());
    }

    @ModifyArg(method = {"useOn", "m_6225_"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", remap = true))
    private Entity poisondragons$placeEgg(Entity egg) {
        ItemStack stack = POISONDRAGONS_STACK.get();
        if (stack != null) {
            GeneticsHooks.copyGenomeFromStack(stack, egg);
        }
        return egg;
    }

    @Inject(method = {"useOn", "m_6225_"}, at = @At("RETURN"))
    private void poisondragons$forgetStack(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        POISONDRAGONS_STACK.remove();
    }
}
