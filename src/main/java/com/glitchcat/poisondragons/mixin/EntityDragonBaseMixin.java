package com.glitchcat.poisondragons.mixin;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.bond.BondEvents;
import com.glitchcat.poisondragons.bond.BondHolder;
import com.glitchcat.poisondragons.bond.DragonBond;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.DragonMorphology;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.transcend.AscensionState;
import com.glitchcat.poisondragons.transcend.Fear;
import com.glitchcat.poisondragons.transcend.Transcendence;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Em todos os dragões, nativos ou deste mod:
 * <ul>
 *     <li>cruzamento: o ovo criado por {@code DragonAIMate} recebe o genoma do filhote;</li>
 *     <li>amizade: guarda a {@link DragonBond}, conta as refeições, não deixa dormir quem está de guarda e, no cliente, põe
 *     na pose sentada quem está sentado por carinho.</li>
 * </ul>
 * Os nomes "isOrderedToSit"/"m_21827_" cobrem o ambiente de desenvolvimento e o jogo.
 */
@Mixin(value = EntityDragonBase.class, remap = false)
public abstract class EntityDragonBaseMixin extends TamableAnimal implements BondHolder, AscensionState.Holder {
    @Unique
    private DragonBond poisondragons$bond;
    @Unique
    private AscensionState poisondragons$ascension;

    protected EntityDragonBaseMixin(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    public AscensionState poisondragons$ascension() {
        if (this.poisondragons$ascension == null) {
            this.poisondragons$ascension = new AscensionState();
        }
        return this.poisondragons$ascension;
    }

    /** "Dragão de Magma" em vez de "Dragão de Fogo" para quem transcendeu e não tem nome, e a categoria genética depois. */
    @Override
    protected @NotNull Component getTypeName() {
        Ascension form = Transcendence.form((EntityDragonBase) (Object) this);
        Component name = form == null ? super.getTypeName() : form.displayName();
        DragonGenome genome = DragonGenetics.genomeOf((EntityDragonBase) (Object) this);
        return genome == null ? name : genome.rank().named(name);
    }

    /** De onde o Ice and Fire tira a escala do desenho, a caixa de colisão, as partes do corpo e o lugar do cavaleiro. */
    @Inject(method = "getRenderSize", at = @At("RETURN"), cancellable = true)
    private void poisondragons$ascendedSize(CallbackInfoReturnable<Float> cir) {
        float factor = Transcendence.sizeFactor((EntityDragonBase) (Object) this);
        if (factor != 1.0F) {
            cir.setReturnValue(cir.getReturnValueF() * factor);
        }
    }

    @Override
    public DragonBond poisondragons$bond() {
        if (this.poisondragons$bond == null) {
            this.poisondragons$bond = new DragonBond((EntityDragonBase) (Object) this);
        }
        return this.poisondragons$bond;
    }

    @Override
    public DragonBond poisondragons$bondIfPresent() {
        return this.poisondragons$bond;
    }

    /**
     * Voando montado, o Ice and Fire tira da velocidade também o multiplicador dela: com +75%, o dragão voaria mais que o
     * dobro. O multiplicador usa a velocidade sem o bônus.
     */
    @ModifyArg(method = {"travel", "m_7023_"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;map(DDDDD)D"), index = 0, require = 0)
    private double poisondragons$steadyFlightDev(double speed) {
        return poisondragons$steady(speed);
    }

    @ModifyArg(method = {"travel", "m_7023_"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;m_144914_(DDDDD)D"), index = 0, require = 0)
    private double poisondragons$steadyFlight(double speed) {
        return poisondragons$steady(speed);
    }

    @Unique
    private double poisondragons$steady(double speed) {
        EntityDragonBase self = (EntityDragonBase) (Object) this;
        if (Transcendence.isStageSeven(self)) {
            speed /= 1.0D + PDConfig.STAGE_SEVEN_BONUS.get();
        }
        DragonGenome genome = DragonGenetics.genomeOf(self);
        if (genome != null && PDConfig.MORPHOLOGY_AFFECTS_STATS.get()) {
            speed /= 1.0D + genome.rank().stats;
            if (genome.morphology().titanWings()) {
                speed /= 1.0D + DragonMorphology.TITAN_FLIGHT;
            }
        }
        return speed;
    }

    @Inject(method = "createEgg", at = @At("RETURN"))
    private void poisondragons$createEgg(EntityDragonBase mate, CallbackInfoReturnable<EntityDragonEgg> cir) {
        GeneticsHooks.onEggCreated((EntityDragonBase) (Object) this, mate, cir.getReturnValue());
    }

    @Inject(method = "eatFoodBonus", at = @At("HEAD"))
    private void poisondragons$fed(ItemStack stack, CallbackInfo ci) {
        BondEvents.onFed((EntityDragonBase) (Object) this);
    }

    @Inject(method = "isTimeToWake", at = @At("HEAD"), cancellable = true)
    private void poisondragons$onGuard(CallbackInfoReturnable<Boolean> cir) {
        if (this.poisondragons$bond != null && this.poisondragons$bond.keepsAwake()
                || this.poisondragons$ascension != null && Fear.isAfraid((EntityDragonBase) (Object) this)) {
            cir.setReturnValue(true);
        } else if (this.poisondragons$bond != null && this.poisondragons$bond.quirks().napping() && ((EntityDragonBase) (Object) this).getCommand() != 2) {
            cir.setReturnValue(false); // cochilo de dia
        }
    }

    @Inject(method = {"isSleeping", "m_5803_"}, at = @At("HEAD"), cancellable = true)
    private void poisondragons$asleepAroundOwner(CallbackInfoReturnable<Boolean> cir) {
        if (this.poisondragons$bond != null && ((EntityDragonBase) (Object) this).level().isClientSide && this.poisondragons$bond.lyingPose()) {
            cir.setReturnValue(true);
        }
    }

    /** O dono carregado pela gola não pilota: sem isto, iria para a sela. */
    @Inject(method = {"getControllingPassenger", "m_6688_"}, at = @At("HEAD"), cancellable = true)
    private void poisondragons$cargo(CallbackInfoReturnable<LivingEntity> cir) {
        if (this.poisondragons$bond != null && this.poisondragons$bond.hauling()) {
            cir.setReturnValue(null);
        }
    }

    /** Nem é presa: nada de sacudir e morder. */
    @Inject(method = "updatePreyInMouth", at = @At("HEAD"), cancellable = true)
    private void poisondragons$gentle(Entity prey, CallbackInfo ci) {
        if (this.poisondragons$bond != null && this.poisondragons$bond.hauling()) {
            Vec3 at = this.poisondragons$bond.grip(prey);
            prey.setPos(at.x, at.y, at.z);
            ci.cancel();
        }
    }

    @Inject(method = {"getDismountLocationForPassenger", "m_7688_"}, at = @At("HEAD"), cancellable = true)
    private void poisondragons$letGo(LivingEntity passenger, CallbackInfoReturnable<Vec3> cir) {
        if (this.poisondragons$bond != null && this.poisondragons$bond.hauling()) {
            cir.setReturnValue(passenger.position());
        }
    }

    /** O Ice and Fire ruge ao acaso: no meio de um carinho, ou de guarda na cama do dono, não. */
    @Inject(method = "roar", at = @At("HEAD"), cancellable = true)
    private void poisondragons$quietWhileAffectionate(CallbackInfo ci) {
        if (this.poisondragons$bond != null && (this.poisondragons$bond.brain().busy() || this.poisondragons$bond.quirks().carrying())) {
            ci.cancel();
        }
    }

    /** Também sorteia, a cada tique, se levanta voo: com um carinho em curso, fica no chão (menos para fugir da lava). */
    @Inject(method = "isAllowedToTriggerFlight", at = @At("RETURN"), cancellable = true)
    private void poisondragons$groundedWhileAffectionate(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && this.poisondragons$bond != null && this.poisondragons$bond.brain().busy()
                && !((EntityDragonBase) (Object) this).isInLava()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = {"isOrderedToSit", "m_21827_"}, at = @At("RETURN"), cancellable = true)
    private void poisondragons$seatedByAffection(CallbackInfoReturnable<Boolean> cir) {
        if (this.poisondragons$bond != null && !cir.getReturnValueZ() && ((EntityDragonBase) (Object) this).level().isClientSide
                && this.poisondragons$bond.seatedPose()) {
            cir.setReturnValue(true);
        }
    }
}
