package com.glitchcat.poisondragons.effect;

import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.entity.BacteriaDragonEvents;
import com.glitchcat.poisondragons.entity.EntityBacteriaDragon;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

/**
 * Infecção, do dragão de bactéria: dano que pode matar (a cada 2 segundos, mais rápido nos níveis altos), cura pela metade
 * ({@code BacteriaDragonEvents}) e contágio: a cada 2 segundos passa para uma criatura a até 2,5 blocos que ainda não está
 * infectada, com metade do tempo que resta. Jogadores também enjoam: é a {@code CONFUSION} do próprio jogo (a tela que
 * ondula), renovada enquanto a infecção durar e sem ícone nem partículas próprias. Dragões de bactéria e quem veste o conjunto completo de escamas dele não pegam.
 */
public class InfectionEffect extends MobEffect {
    /** Rosa de cultura de bactéria. */
    public static final int COLOR = 0xE0408A;
    private static final DustParticleOptions SPORE = new DustParticleOptions(new Vector3f(0.95F, 0.36F, 0.62F), 0.9F);

    private static final int NAUSEA_TICKS = 140;

    public InfectionEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) {
            return;
        }
        int period = Math.max(10, 40 >> amplifier);
        if (entity.tickCount % period == 0) {
            entity.hurt(PDDamageTypes.source(entity.level(), PDDamageTypes.DRAGON_BACTERIA), 1.0F);
        }
        if (entity.tickCount % 20 == 0 && entity instanceof Player player) {
            nausea(player);
        }
        if (entity.tickCount % 40 == 20 && PDConfig.INFECTION_SPREADS.get()) {
            spread(entity, amplifier);
        }
    }

    /** O enjoo do jogo só ondula a tela com mais de 3 segundos restantes, e some sozinho pouco depois da cura. */
    private static void nausea(Player player) {
        if (!PDConfig.INFECTION_NAUSEA.get()) {
            return;
        }
        MobEffectInstance now = player.getEffect(MobEffects.CONFUSION);
        if (now == null || now.getDuration() < NAUSEA_TICKS - 30) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_TICKS, 0, true, false, false));
        }
    }

    /** Passa a infecção para uma criatura vizinha, com metade do tempo que resta (no mínimo 3 segundos). */
    private static void spread(LivingEntity carrier, int amplifier) {
        MobEffectInstance mine = carrier.getEffect(PDEffects.INFECTION.get());
        if (mine == null || mine.getDuration() < 40) {
            return;
        }
        for (LivingEntity near : carrier.level().getEntitiesOfClass(LivingEntity.class, carrier.getBoundingBox().inflate(2.5D))) {
            if (near != carrier && near.isAlive() && !immune(near) && !near.hasEffect(PDEffects.INFECTION.get())) {
                near.addEffect(new MobEffectInstance(PDEffects.INFECTION.get(), Math.max(60, mine.getDuration() / 2), 0), carrier);
                if (carrier.level() instanceof ServerLevel server) {
                    server.sendParticles(SPORE, near.getX(), near.getY() + near.getBbHeight() * 0.6D, near.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.01D);
                }
                return;
            }
        }
    }

    /** Quem não pega a infecção: dragões de bactéria e quem veste o conjunto completo de escamas deles. */
    public static boolean immune(LivingEntity entity) {
        return entity instanceof EntityBacteriaDragon || BacteriaDragonEvents.hasFullArmor(entity);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }
}
