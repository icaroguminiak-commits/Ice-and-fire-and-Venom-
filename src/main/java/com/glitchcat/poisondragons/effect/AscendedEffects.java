package com.glitchcat.poisondragons.effect;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/** Os efeitos das formas transcendidas. Todos se acumulam em níveis: cada acerto do sopro soma um. */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class AscendedEffects {
    private static final AttributeModifier.Operation TOTAL = AttributeModifier.Operation.MULTIPLY_TOTAL;

    private AscendedEffects() {
    }

    private static void hurt(LivingEntity entity, net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> type, float amount) {
        // o efeito não rouba a invulnerabilidade de um golpe, nem espera por ela
        int before = entity.invulnerableTime;
        entity.invulnerableTime = 0;
        DamageSource source = PDDamageTypes.source(entity.level(), type);
        entity.hurt(source, amount);
        entity.invulnerableTime = before;
    }

    private static void spray(LivingEntity entity, ParticleOptions particle, int count) {
        if (entity.level() instanceof ServerLevel server) {
            server.sendParticles(particle, entity.getX(), entity.getY() + entity.getBbHeight() * 0.55D, entity.getZ(), count,
                    entity.getBbWidth() * 0.35D, entity.getBbHeight() * 0.25D, entity.getBbWidth() * 0.35D, 0.01D);
        }
    }

    /** Derretido: a armadura amolece 8% por nível e a pele queima a cada segundo; água ou chuva apaga. */
    public static class Molten extends MobEffect {
        public Molten() {
            super(MobEffectCategory.HARMFUL, 0xFF6A14);
            this.addAttributeModifier(Attributes.ARMOR, "c1a0be1e-0001-4a11-9c01-5a7e00000001", -0.08D, TOTAL);
            this.addAttributeModifier(Attributes.ARMOR_TOUGHNESS, "c1a0be1e-0001-4a11-9c01-5a7e00000002", -0.08D, TOTAL);
        }

        @Override
        public void applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.level().isClientSide) {
                return;
            }
            if (entity.isInWaterRainOrBubble()) {
                entity.removeEffect(this);
                return;
            }
            if (!entity.fireImmune()) {
                hurt(entity, net.minecraft.world.damagesource.DamageTypes.ON_FIRE, 1.0F + amplifier * 0.5F);
            }
            spray(entity, ParticleTypes.LAVA, 1);
        }

        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            return duration % 20 == 0;
        }
    }

    /** Apodrecimento: −7% da vida máxima por nível, e uma ferida que não para. Mortos-vivos só perdem a vida máxima. */
    public static class Decay extends MobEffect {
        private static final DustParticleOptions ROT = new DustParticleOptions(new Vector3f(0.38F, 0.36F, 0.18F), 1.1F);

        public Decay() {
            super(MobEffectCategory.HARMFUL, 0x6E6A3A);
            this.addAttributeModifier(Attributes.MAX_HEALTH, "c1a0be1e-0002-4a11-9c01-5a7e00000001", -0.07D, TOTAL);
            this.addAttributeModifier(Attributes.ATTACK_DAMAGE, "c1a0be1e-0002-4a11-9c01-5a7e00000002", -0.05D, TOTAL);
        }

        @Override
        public void applyEffectTick(LivingEntity entity, int amplifier) {
            if (!entity.level().isClientSide) {
                if (entity.getMobType() != MobType.UNDEAD) {
                    hurt(entity, PDDamageTypes.DRAGON_VENOM, 1.0F);
                }
                if (entity.getHealth() > entity.getMaxHealth()) {
                    entity.setHealth(entity.getMaxHealth());
                }
                spray(entity, ROT, 3);
            }
        }

        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            return duration % Math.max(10, 30 - amplifier * 5) == 0;
        }
    }

    /**
     * Corrupção Etérea, em cinco níveis, como uma contaminação: a cada 2 segundos fere de meio a dois corações por nível
     * (um dado de quatro lados para cada nível, pela metade), sem ligar para armadura, e ninguém é imune. Quando acaba, não
     * some: desce um nível. Quem morre com três níveis ou mais deixa um cristal de Ether.
     */
    public static class EtherCorruption extends MobEffect {
        private static final DustParticleOptions STATIC = new DustParticleOptions(new Vector3f(0.36F, 1.0F, 0.69F), 0.9F);

        public EtherCorruption() {
            super(MobEffectCategory.HARMFUL, 0x4CF0A8);
        }

        @Override
        public void applyEffectTick(LivingEntity entity, int amplifier) {
            if (!entity.level().isClientSide) {
                float damage = 0.0F;
                for (int i = 0; i <= amplifier; i++) {
                    damage += 0.5F * (1 + entity.getRandom().nextInt(4));
                }
                hurt(entity, PDDamageTypes.DRAGON_SONIC, damage);
                spray(entity, STATIC, 3 + amplifier * 2);
            }
        }

        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            return duration % 40 == 0;
        }
    }

    /** Pressão Abissal: 9% mais lento por nível, e o ar acaba mesmo fora da água; sem ar, esmaga. */
    public static class AbyssalPressure extends MobEffect {
        public AbyssalPressure() {
            super(MobEffectCategory.HARMFUL, 0x1B4F9C);
            this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "c1a0be1e-0004-4a11-9c01-5a7e00000001", -0.09D, TOTAL);
            this.addAttributeModifier(Attributes.ATTACK_SPEED, "c1a0be1e-0004-4a11-9c01-5a7e00000002", -0.06D, TOTAL);
        }

        @Override
        public void applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.level().isClientSide || entity.canBreatheUnderwater() || entity.hasEffect(net.minecraft.world.effect.MobEffects.WATER_BREATHING)) {
                return;
            }
            // fora da água o jogo devolve 4 de ar por tique
            int air = entity.getAirSupply() - 4 - 2 * (amplifier + 1);
            if (air <= -20) {
                air = 0;
                hurt(entity, net.minecraft.world.damagesource.DamageTypes.DROWN, 2.0F + amplifier);
                spray(entity, ParticleTypes.BUBBLE_POP, 6);
            }
            entity.setAirSupply(air);
        }

        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            return true;
        }
    }

    /**
     * Phyresis: marcadores de óleo, de I a X. Cada um enfraquece 4%; no décimo a criatura é completada
     * ({@code AscendedBreath#infect}).
     */
    public static class Phyresis extends MobEffect {
        public Phyresis() {
            super(MobEffectCategory.HARMFUL, 0x2A2330);
            this.addAttributeModifier(Attributes.ATTACK_DAMAGE, "c1a0be1e-0005-4a11-9c01-5a7e00000001", -0.04D, TOTAL);
            this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "c1a0be1e-0005-4a11-9c01-5a7e00000002", -0.02D, TOTAL);
        }

        @Override
        public void applyEffectTick(LivingEntity entity, int amplifier) {
            if (!entity.level().isClientSide) {
                spray(entity, ParticleTypes.SQUID_INK, 1 + amplifier / 3);
            }
        }

        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            return duration % 15 == 0;
        }
    }

    /**
     * Esvaziado: cada nível tira 7% do ataque e 6% da velocidade. No quinto não sobra vontade: a criatura esquece quem estava
     * atacando e fica parada (chefes não). Quem morre assim pelo Dragão do Vazio deixa uma sombra.
     */
    public static class Hollowed extends MobEffect {
        private static final DustParticleOptions INK = new DustParticleOptions(new Vector3f(0.03F, 0.03F, 0.05F), 1.3F);

        public Hollowed() {
            super(MobEffectCategory.HARMFUL, 0x14141C);
            this.addAttributeModifier(Attributes.ATTACK_DAMAGE, "c1a0be1e-0006-4a11-9c01-5a7e00000001", -0.07D, TOTAL);
            this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "c1a0be1e-0006-4a11-9c01-5a7e00000002", -0.06D, TOTAL);
        }

        @Override
        public void applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.level().isClientSide) {
                return;
            }
            spray(entity, INK, 2 + amplifier);
            if (amplifier >= 4 && entity instanceof net.minecraft.world.entity.Mob mob && !mob.getType().is(net.minecraftforge.common.Tags.EntityTypes.BOSSES)) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
        }

        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            return duration % 10 == 0;
        }
    }

    // ------------------------------------------------------------------------------------------------ eventos

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHollowedDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide || !dead.hasEffect(PDEffects.HOLLOWED.get()) || dead instanceof com.glitchcat.poisondragons.transcend.EntityVoidShade) {
            return;
        }
        DamageSource by = event.getSource();
        com.github.alexthe666.iceandfire.entity.EntityDragonBase dragon = by.getDirectEntity() instanceof com.github.alexthe666.iceandfire.entity.EntityDragonBase d ? d
                : by.getEntity() instanceof com.github.alexthe666.iceandfire.entity.EntityDragonBase d ? d : null;
        if (dragon != null && com.glitchcat.poisondragons.transcend.Transcendence.form(dragon) == com.glitchcat.poisondragons.transcend.Ascension.VOID) {
            com.glitchcat.poisondragons.transcend.EntityVoidShade.rise(dragon, dead.position(), dead.getBbHeight() / 1.6F);
        }
    }

    @SubscribeEvent
    public static void onExpired(MobEffectEvent.Expired event) {
        MobEffectInstance gone = event.getEffectInstance();
        LivingEntity entity = event.getEntity();
        if (gone != null && !entity.level().isClientSide && gone.getAmplifier() > 0 && gone.getEffect() == PDEffects.ETHER_CORRUPTION.get()) {
            MobEffectInstance next = new MobEffectInstance(PDEffects.ETHER_CORRUPTION.get(), 100, gone.getAmplifier() - 1);
            // o jogo ainda vai tirar o que acabou: o seguinte entra depois, no mesmo tique
            entity.level().getServer().tell(new net.minecraft.server.TickTask(0, () -> {
                if (entity.isAlive() && !entity.hasEffect(PDEffects.ETHER_CORRUPTION.get())) {
                    entity.addEffect(next);
                }
            }));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        MobEffectInstance corruption = entity.level().isClientSide ? null : entity.getEffect(PDEffects.ETHER_CORRUPTION.get());
        if (corruption == null || corruption.getAmplifier() < 2 || !ForgeEventFactory.getMobGriefingEvent(entity.level(), entity)) {
            return;
        }
        BlockPos at = entity.blockPosition();
        BlockState crystal = PDBlocks.ETHER_CRYSTAL.get().defaultBlockState();
        if (entity.level().getBlockState(at).isAir() && crystal.canSurvive(entity.level(), at)) {
            entity.level().setBlockAndUpdate(at, crystal);
        }
    }
}
