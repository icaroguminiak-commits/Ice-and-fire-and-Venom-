package com.glitchcat.poisondragons.mixin;

import com.github.alexthe666.iceandfire.entity.DragonType;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.glitchcat.poisondragons.entity.EntityPoisonDragonEgg;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import com.glitchcat.poisondragons.genetics.GenomeCarrier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ovos nativos do Ice and Fire com genoma (filhotes de cruzamento):
 * <ul>
 *     <li>ao chocar, o dragão recebe o genoma do ovo;</li>
 *     <li>ovo de gelo que vira bloco "ovo no gelo" passa o genoma para o block entity;</li>
 *     <li>ovo quebrado devolve o item COM o genoma no NBT.</li>
 * </ul>
 * Os nomes "hurt"/"m_6469_" cobrem o ambiente de desenvolvimento (nomes oficiais) e o jogo (nomes SRG).
 */
@Mixin(value = EntityDragonEgg.class, remap = false)
public abstract class EntityDragonEggMixin {

    @Shadow
    private ItemStack getItem() {
        throw new AssertionError();
    }

    @ModifyArg(method = "updateEggCondition", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", remap = true))
    private Entity poisondragons$hatch(Entity spawned) {
        if (spawned instanceof EntityDragonBase dragon) {
            GeneticsHooks.onEggHatched((Entity) (Object) this, dragon);
        }
        return spawned;
    }

    @Inject(method = "updateEggCondition", at = @At("TAIL"))
    private void poisondragons$freezeIntoIce(CallbackInfo ci) {
        EntityDragonEgg self = (EntityDragonEgg) (Object) this;
        if (self.isRemoved() && !self.level().isClientSide) {
            BlockEntity be = self.level().getBlockEntity(self.blockPosition());
            if (be instanceof GenomeCarrier carrier) {
                DragonGenetics.get(self).ifPresent(g -> carrier.poisondragons$setGenome(g.copy()));
            }
        }
    }

    @Inject(method = {"hurt", "m_6469_"}, at = @At("HEAD"), cancellable = true)
    private void poisondragons$dropWithGenome(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        EntityDragonEgg self = (EntityDragonEgg) (Object) this;
        if (self instanceof EntityPoisonDragonEgg || DragonGenetics.get(self).isEmpty()) {
            return; // sem genoma: comportamento original do Ice and Fire
        }
        if (source.is(DamageTypeTags.IS_FIRE) && self.getEggType().dragonType == DragonType.FIRE) {
            cir.setReturnValue(false);
            return;
        }
        if (!self.level().isClientSide && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !self.isRemoved()) {
            ItemStack stack = getItem();
            GeneticsHooks.copyGenomeToStack(self, stack);
            self.spawnAtLocation(stack);
        }
        self.remove(Entity.RemovalReason.KILLED);
        cir.setReturnValue(true);
    }
}
