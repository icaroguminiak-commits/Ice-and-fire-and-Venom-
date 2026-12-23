package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.github.alexthe666.iceandfire.api.event.DragonFireDamageWorldEvent;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;

/**
 * O sopro do Ender Dragon: o jato roxo fere atravessando a armadura e deixa no chão as mesmas nuvens do dele
 * ({@link EndBreathCloud}); a carga é a mesma bola ({@link EndFireball}). Não mexe em blocos.
 */
public final class EndBreathEffects {
    private static final int MAX_CLOUDS = 4;

    private EndBreathEffects() {
    }

    /** Um tique do jato atingindo {@code impact} (servidor). Área e dano crescem com o estágio. */
    public static void breathImpact(Level level, Vec3 impact, EntityDragonBase dragon) {
        BlockPos center = BlockPos.containing(impact);
        if (level.isClientSide || MinecraftForge.EVENT_BUS.post(new DragonFireDamageWorldEvent(dragon, center.getX(), center.getY(), center.getZ()))) {
            return;
        }
        int stage = dragon.getDragonStage();
        hitArea(level, impact, dragon, stage <= 3 ? 3.0D : 1.0D + stage * 1.0D, (float) (PDConfig.END_BREATH_DAMAGE.get() * stage), stage);
        if (dragon.tickCount % 10 == 0) {
            cloud(level, impact, dragon, 1.2F + stage * 0.4F, 60 + stage * 16);
        }
    }

    /** O ataque carregado: a bola do Ender Dragon. */
    public static void charge(Level level, Vec3 from, Vec3 dir, EntityDragonBase dragon) {
        if (!level.isClientSide) {
            level.addFreshEntity(new EndFireball(level, dragon, from.add(dir), dir));
        }
    }

    /** A bola estourou: dano em volta e uma nuvem grande, com o som e as partículas da do Ender Dragon. */
    static void burst(Level level, Vec3 at, EntityDragonBase dragon) {
        int stage = dragon.getDragonStage();
        level.levelEvent(LevelEvent.PARTICLES_DRAGON_FIREBALL_SPLASH, BlockPos.containing(at), 1);
        hitArea(level, at, dragon, 1.5D + stage * 0.7D, (float) (PDConfig.END_BREATH_DAMAGE.get() * stage * 2.5D), stage + 1);
        cloud(level, at, dragon, 2.0F + stage * 0.5F, 120 + stage * 20);
    }

    /**
     * Deixa uma nuvem no chão embaixo de {@code at}. Como um adulto sopra por muitos segundos, as nuvens guardam distância e
     * são poucas por região.
     */
    @Nullable
    public static EndBreathCloud cloud(Level level, Vec3 at, EntityDragonBase dragon, float radius, int duration) {
        if (!PDConfig.END_BREATH_CLOUDS.get()) {
            return null;
        }
        Vec3 ground = level.clip(new ClipContext(at.add(0.0D, 0.5D, 0.0D), at.add(0.0D, -6.0D, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon)).getLocation();
        int near = 0;
        for (AreaEffectCloud other : level.getEntitiesOfClass(AreaEffectCloud.class, AABB.ofSize(ground, 24.0D, 12.0D, 24.0D), c -> c instanceof EndBreathCloud)) {
            if (other.distanceToSqr(ground) < 4.0D || ++near >= MAX_CLOUDS) {
                return null;
            }
        }
        EndBreathCloud cloud = new EndBreathCloud(level, ground, dragon, radius, duration, (float) (PDConfig.END_BREATH_DAMAGE.get() * (1.0D + dragon.getDragonStage() * 0.4D)));
        level.addFreshEntity(cloud);
        return cloud;
    }

    private static void hitArea(Level level, Vec3 center, EntityDragonBase dragon, double reach, float damage, int stage) {
        DamageSource source = damage(level, dragon);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, reach * 2, reach * 2, reach * 2))) {
            if (canHit(dragon, target) && dragon.hasLineOfSight(target)) {
                target.hurt(source, damage);
                applyEffect(target, dragon, 40 * stage);
            }
        }
    }

    public static void applyEffect(LivingEntity target, EntityDragonBase dragon, int ticks) {
        target.addEffect(new MobEffectInstance(PDEffects.VOID_TOUCH.get(), ticks, 0), dragon);
    }

    public static DamageSource damage(Level level, EntityDragonBase dragon) {
        Player rider = dragon.getRidingPlayer();
        return PDDamageTypes.source(level, PDDamageTypes.DRAGON_END, dragon, rider != null ? rider : dragon);
    }

    static boolean canHit(EntityDragonBase dragon, LivingEntity target) {
        return !dragon.is(target) && !dragon.hasPassenger(target) && !DragonUtils.onSameTeam(dragon, target);
    }
}
