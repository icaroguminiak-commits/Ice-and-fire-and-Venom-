package com.glitchcat.poisondragons.mixin;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.bond.BondHolder;
import com.glitchcat.poisondragons.bond.DragonBond;
import com.glitchcat.poisondragons.genetics.MorphologyEvents;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Voando sozinho, o dragão do Ice and Fire não olha o atributo de velocidade: sem isto, asas extras, Asas de Titã, categoria
 * e colar do vento só valeriam com alguém montado. Aqui o impulso de cada tique cresce na mesma proporção do atributo.
 */
@Mixin(targets = "com.github.alexthe666.iceandfire.entity.IafDragonFlightManager$FlightMoveHelper", remap = false)
public abstract class FlightMoveHelperMixin {
    @Shadow
    @Final
    private EntityDragonBase dragon;

    @ModifyArg(method = {"tick", "m_8126_"}, at = @At(value = "INVOKE",
            target = "Lcom/github/alexthe666/iceandfire/entity/EntityDragonBase;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"), index = 0, require = 0)
    private Vec3 poisondragons$fasterDev(Vec3 motion) {
        return poisondragons$faster(motion);
    }

    @ModifyArg(method = {"tick", "m_8126_"}, at = @At(value = "INVOKE",
            target = "Lcom/github/alexthe666/iceandfire/entity/EntityDragonBase;m_20256_(Lnet/minecraft/world/phys/Vec3;)V"), index = 0, require = 0)
    private Vec3 poisondragons$fasterFlight(Vec3 motion) {
        return poisondragons$faster(motion);
    }

    /** Com o dono na boca, quem dirige o voo é a mania ({@code bond.Haul}). */
    @Inject(method = {"tick", "m_8126_"}, at = @At("HEAD"), cancellable = true)
    private void poisondragons$hauling(CallbackInfo ci) {
        DragonBond bond = ((BondHolder) this.dragon).poisondragons$bondIfPresent();
        if (bond != null && bond.quirks().steering()) {
            ci.cancel();
        }
    }

    @Unique
    private Vec3 poisondragons$faster(Vec3 motion) {
        double boost = MorphologyEvents.flightBoost(this.dragon);
        if (boost <= 1.0D) {
            return motion;
        }
        Vec3 before = this.dragon.getDeltaMovement();
        return before.add(motion.subtract(before).scale(boost));
    }
}
