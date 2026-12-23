package com.glitchcat.poisondragons.bond;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.EnderManAngerEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** Os efeitos dos {@link BondPerk bônus de amizade}. Tudo no servidor. */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class BondPerkEvents {
    public static final float CRIT_CHANCE = 0.10F;
    public static final float CRIT_DAMAGE = 1.5F;
    public static final float ICE_REDUCTION = 0.95F;
    public static final float DARK_DAMAGE = 1.10F;
    public static final float VENOM_DAMAGE = 1.05F;
    public static final float VENOM_CHANCE = 0.10F;
    public static final float LIFE_STEAL = 0.025F;
    public static final float REGENERATION = 1.05F;
    public static final float DODGE_CHANCE = 0.05F;
    public static final float SOFT_LANDING = 0.5F;
    public static final double SPEED = 0.05;
    private static final UUID SPEED_ID = UUID.fromString("6b1f1c55-4d0a-4f33-9a52-61f0c1d0a010");

    private BondPerkEvents() {
    }

    /** Raio: 5% mais rápido. Posto e tirado aqui, uma vez por segundo. */
    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (e.tickCount % 20 != 0 || !(e instanceof ServerPlayer)) {
            return;
        }
        updateSpeed(e);
    }

    static void updateSpeed(LivingEntity e) {
        AttributeInstance speed = e.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        boolean on = BondPerk.LIGHTNING.activeFor(e);
        if (on && speed.getModifier(SPEED_ID) == null) {
            speed.addTransientModifier(new AttributeModifier(SPEED_ID, "pd_friendship_speed", SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL));
        } else if (!on && speed.getModifier(SPEED_ID) != null) {
            speed.removeModifier(SPEED_ID);
        }
    }

    /** Fantasma: de vez em quando, o golpe passa direto. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity e = event.getEntity();
        if (event.getSource().getEntity() == null || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || !BondPerk.GHOST.activeFor(e) || e.getRandom().nextFloat() >= DODGE_CHANCE) {
            return;
        }
        event.setCanceled(true);
        puff(e, ParticleTypes.SOUL, 8);
        e.level().playSound(null, e.blockPosition(), SoundEvents.PHANTOM_FLAP, e.getSoundSource(), 0.8F, 1.6F);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim) {
            if (BondPerk.FIRE.activeFor(attacker) && attacker.getRandom().nextFloat() < CRIT_CHANCE) {
                event.setAmount(event.getAmount() * CRIT_DAMAGE);
                puff(victim, ParticleTypes.CRIT, 14);
                victim.level().playSound(null, victim.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, attacker.getSoundSource(), 1.0F, 1.0F);
            }
            if (BondPerk.SCULK.activeFor(attacker) && attacker.level().getMaxLocalRawBrightness(attacker.blockPosition()) < 8) {
                event.setAmount(event.getAmount() * DARK_DAMAGE);
            }
            if (BondPerk.POISON.activeFor(attacker) && !event.getSource().is(PDDamageTypes.DRAGON_VENOM)
                    && (victim.hasEffect(PDEffects.DRAGON_VENOM.get()) || victim.hasEffect(MobEffects.POISON))) {
                event.setAmount(event.getAmount() * VENOM_DAMAGE);
            }
        }
        if (event.getSource().is(DamageTypeTags.IS_FALL) && BondPerk.WIND.activeFor(victim)) {
            event.setAmount(event.getAmount() * SOFT_LANDING);
        }
        if (BondPerk.ICE.activeFor(victim) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setAmount(event.getAmount() * ICE_REDUCTION);
        }
    }

    /** Depois da armadura: o dano que entrou de verdade. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim || event.getAmount() <= 0F) {
            return;
        }
        if (BondPerk.BACTERIA.activeFor(attacker)) {
            attacker.heal(event.getAmount() * LIFE_STEAL);
        }
        // o dano da própria peçonha não renova a peçonha
        if (BondPerk.POISON.activeFor(attacker) && !event.getSource().is(PDDamageTypes.DRAGON_VENOM)
                && attacker.getRandom().nextFloat() < VENOM_CHANCE) {
            victim.addEffect(new MobEffectInstance(PDEffects.DRAGON_VENOM.get(), 80, 0), attacker);
        }
    }

    /** End: olhar para um enderman não o irrita. */
    @SubscribeEvent
    public static void onStare(EnderManAngerEvent event) {
        if (BondPerk.END.activeFor(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPearl(EntityTeleportEvent.EnderPearl event) {
        if (BondPerk.END.activeFor(event.getPlayer())) {
            event.setAttackDamage(0.0F);
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (BondPerk.WATER.activeFor(event.getEntity())) {
            event.setAmount(event.getAmount() * REGENERATION);
        }
    }

    private static void puff(LivingEntity e, ParticleOptions particle, int count) {
        if (e.level() instanceof ServerLevel level) {
            level.sendParticles(particle, e.getX(), e.getY(0.6), e.getZ(), count, e.getBbWidth() * 0.4, e.getBbHeight() * 0.25, e.getBbWidth() * 0.4, 0.05);
        }
    }
}
