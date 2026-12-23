package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.api.event.DragonFireDamageWorldEvent;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import com.github.alexthe666.iceandfire.block.IDragonProof;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.effect.InfectionEffect;
import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

/**
 * O que o jato de corrupção do dragão de bactéria faz no mundo: dano {@code poisondragons:dragon_bacteria}, Infecção (que
 * passa de criatura para criatura) e, onde bate, a terra vira micélio, folhas apodrecem e plantas viram cogumelos. Poucos
 * blocos por tique, sorteados, para não pesar: respeita {@code IDragonProof}, {@code mobGriefing}, o griefing do dragão
 * e a opção {@code bacteriaBreathCorrupts}.
 */
public final class BacteriaBreathEffects {
    private BacteriaBreathEffects() {
    }

    /** Um tique do jato atingindo {@code impact} (servidor). Área e dano crescem com o estágio. */
    public static void breathImpact(Level level, Vec3 impact, EntityDragonBase dragon) {
        BlockPos center = BlockPos.containing(impact);
        if (level.isClientSide || MinecraftForge.EVENT_BUS.post(new DragonFireDamageWorldEvent(dragon, center.getX(), center.getY(), center.getZ()))) {
            return;
        }
        int stage = dragon.getDragonStage();
        double reach = stage <= 3 ? 2.5D : 1.0D + stage * 0.9D;
        hitArea(level, impact, dragon, reach, (float) (PDConfig.BACTERIA_BREATH_DAMAGE.get() * stage), stage);
        if (canCorrupt(level, dragon)) {
            corruptBlocks(level, dragon, center, Mth.ceil(reach * 0.6D), 1 + stage / 2);
        }
    }

    /** O ataque carregado: um jato reto até a primeira criatura ou bloco, com a espiral em volta, e um estouro no fim. */
    public static void charge(Level level, Vec3 from, Vec3 dir, EntityDragonBase dragon) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        int stage = dragon.getDragonStage();
        Vec3 far = from.add(dir.scale(16.0D + stage * 6.0D));
        Vec3 end = level.clip(new ClipContext(from, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon)).getLocation();
        LivingEntity first = null;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(1.0D))) {
            if (canHit(dragon, target) && target.getBoundingBox().inflate(0.5D).clip(from, end).isPresent()
                    && (first == null || target.distanceToSqr(from) < first.distanceToSqr(from))) {
                first = target;
            }
        }
        if (first != null) {
            end = first.getBoundingBox().getCenter();
        }
        double length = end.distanceTo(from);
        float radius = 0.3F + stage * 0.1F;
        for (double t = 1.0D; t < length; t += 1.0D) {
            Vec3 p = from.add(dir.scale(t));
            float phase = (float) t * 1.3F;
            // count 0: os três números viram a velocidade (vezes o último)
            server.sendParticles(CorruptionParticleOptions.core(0.5F, 0.2F + stage * 0.03F), p.x, p.y, p.z, 0, dir.x, dir.y, dir.z, 0.6D);
            // gira 1,3 x 0,4 por tique: a hélice fica parada no ar e as gotas correm por ela
            server.sendParticles(new CorruptionParticleOptions(phase, radius, 0.52F, 0.0F, 0.16F), p.x, p.y, p.z, 0, dir.x, dir.y, dir.z, 0.4D);
            server.sendParticles(new CorruptionParticleOptions(phase + Mth.PI, radius, 0.52F, 1.0F, 0.16F), p.x, p.y, p.z, 0, dir.x, dir.y, dir.z, 0.4D);
        }
        server.sendParticles(ParticleTypes.CRIMSON_SPORE, end.x, end.y, end.z, 20 + stage * 10, 0.8D, 0.8D, 0.8D, 0.2D);
        hitArea(level, end, dragon, 1.5D + stage * 0.7D, (float) (PDConfig.BACTERIA_BREATH_DAMAGE.get() * stage * 2.5D), stage + 1);
        if (canCorrupt(level, dragon)) {
            corruptBlocks(level, dragon, BlockPos.containing(end), 1 + stage / 2, 4 + stage * 2);
        }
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

    /**
     * Infecção por {@code ticks}. Se o alvo já está infectado, a infecção dura mais (até 30 s) e, passando de 15 s, piora
     * um nível (fere mais rápido), até o nível III.
     */
    public static void applyEffect(LivingEntity target, EntityDragonBase dragon, int ticks) {
        if (InfectionEffect.immune(target)) {
            return;
        }
        MobEffectInstance old = target.getEffect(PDEffects.INFECTION.get());
        int duration = old == null ? ticks : Math.min(600, old.getDuration() + ticks / 2);
        int amplifier = old == null ? 0 : Math.min(2, old.getAmplifier() + (duration > 300 ? 1 : 0));
        target.addEffect(new MobEffectInstance(PDEffects.INFECTION.get(), duration, amplifier), dragon);
    }

    public static DamageSource damage(Level level, EntityDragonBase dragon) {
        Player rider = dragon.getRidingPlayer();
        return PDDamageTypes.source(level, PDDamageTypes.DRAGON_BACTERIA, dragon, rider != null ? rider : dragon);
    }

    private static boolean canHit(EntityDragonBase dragon, LivingEntity target) {
        return !dragon.is(target) && !dragon.hasPassenger(target) && !DragonUtils.onSameTeam(dragon, target);
    }

    // ---- blocos

    private static boolean canCorrupt(Level level, EntityDragonBase dragon) {
        return PDConfig.BACTERIA_BREATH_CORRUPTS.get() && DragonUtils.canGrief(dragon) && ForgeEventFactory.getMobGriefingEvent(level, dragon);
    }

    /** Sorteia {@code tries} blocos no cubo de raio {@code radius} e corrompe os que puder. */
    private static void corruptBlocks(Level level, EntityDragonBase dragon, BlockPos center, int radius, int tries) {
        RandomSource r = dragon.getRandom();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < tries; i++) {
            at.setWithOffset(center, r.nextInt(radius * 2 + 1) - radius, r.nextInt(radius * 2 + 1) - radius, r.nextInt(radius * 2 + 1) - radius);
            BlockState state = level.getBlockState(at);
            if (state.isAir() || state.getBlock() instanceof IDragonProof || !DragonUtils.canDragonBreak(state, dragon)) {
                continue;
            }
            BlockState target = corruptTarget(state, r);
            if (target != null) {
                level.setBlockAndUpdate(at, target);
            }
        }
    }

    /**
     * Em que a corrupção transforma {@code state}: terra e grama viram micélio, folhas apodrecem (somem), flores baixas e
     * mato viram cogumelos, o resto das plantas morre. {@code null} = não muda.
     */
    @Nullable
    public static BlockState corruptTarget(BlockState state, RandomSource r) {
        if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL)
                || state.is(Blocks.ROOTED_DIRT) || state.is(Blocks.MOSS_BLOCK)) {
            return Blocks.MYCELIUM.defaultBlockState();
        }
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.TALL_FLOWERS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.LARGE_FERN)
                || state.is(BlockTags.CROPS)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (state.is(BlockTags.SMALL_FLOWERS) || state.is(Blocks.GRASS) || state.is(Blocks.FERN) || state.is(BlockTags.SAPLINGS)) {
            Block mushroom = r.nextBoolean() ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM;
            return mushroom.defaultBlockState();
        }
        return null;
    }
}
