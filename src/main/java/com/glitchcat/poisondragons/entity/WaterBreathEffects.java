package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDParticles;
import com.github.alexthe666.iceandfire.api.event.DragonFireDamageWorldEvent;
import com.github.alexthe666.iceandfire.block.IDragonProof;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * O que o jato e a carga do dragão de água fazem no mundo. O jato é água pressurizada:
 * <ul>
 *     <li>dano {@code poisondragons:dragon_water} e Encharcado em quem é atingido;</li>
 *     <li>empurra na direção do jato, como uma mangueira de incêndio, mais forte quanto maior o dragão;</li>
 *     <li>apaga fogo, fogueiras e velas (sempre) e endurece lava: fonte vira obsidiana e corrente vira pedregulho
 *     (respeita {@link IDragonProof}, {@code mobGriefing}, a configuração de griefing dos dragões e
 *     {@code waterBreathQuenchesLava}).</li>
 * </ul>
 * A carga é um disparo de alta pressão: um risco reto até a primeira criatura ou bloco, que estoura jogando tudo em volta
 * para longe.
 */
public final class WaterBreathEffects {
    private WaterBreathEffects() {
    }

    /** Um tique do jato atingindo {@code impact} (servidor). Área, dano e empurrão crescem com o estágio. */
    public static void breathImpact(Level level, Vec3 impact, EntityDragonBase dragon) {
        BlockPos center = BlockPos.containing(impact);
        if (level.isClientSide || MinecraftForge.EVENT_BUS.post(new DragonFireDamageWorldEvent(dragon, center.getX(), center.getY(), center.getZ()))) {
            return;
        }
        int stage = dragon.getDragonStage();
        double reach = stage <= 3 ? 2.5D : 1.0D + stage * 0.9D;
        Vec3 dir = impact.subtract(dragon.getHeadPosition());
        dir = dir.lengthSqr() < 1.0E-6D ? Vec3.ZERO : dir.normalize();
        float damage = (float) (PDConfig.WATER_BREATH_DAMAGE.get() * stage);
        DamageSource source = damage(level, dragon);
        double push = PDConfig.WATER_BREATH_PUSH.get() * (0.10D + 0.05D * stage);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(impact, reach * 2, reach * 2, reach * 2))) {
            if (canHit(dragon, target) && dragon.hasLineOfSight(target)) {
                target.hurt(source, damage);
                applyEffect(target, dragon, 40 * stage);
                shove(target, dir.x, 0.15D, dir.z, push);
            }
        }
        if (dragon.tickCount % 4 == 0) {
            douse(level, dragon, center, Math.min(2, 1 + stage / 3));
        }
    }

    /** O ataque carregado: um risco de água até a primeira criatura ou bloco e um estouro que joga tudo para longe. */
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
        for (double t = 1.0D; t < length; t += 0.8D) {
            Vec3 p = from.add(dir.scale(t));
            // contagem 0: a partícula sai com a velocidade dada, na direção do disparo
            server.sendParticles(PDParticles.WATER_JET.get(), p.x, p.y, p.z, 0, dir.x, dir.y, dir.z, 1.2D);
        }
        server.sendParticles(ParticleTypes.SPLASH, end.x, end.y, end.z, 30 + stage * 12, 1.0D, 0.8D, 1.0D, 0.3D);
        server.sendParticles(ParticleTypes.BUBBLE_POP, end.x, end.y, end.z, 12 + stage * 4, 0.8D, 0.6D, 0.8D, 0.1D);
        level.playSound(null, end.x, end.y, end.z, SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 2.0F, 0.6F);

        double radius = 1.5D + stage * 0.7D;
        float damage = (float) (PDConfig.WATER_BREATH_DAMAGE.get() * stage * 2.5D);
        DamageSource source = damage(level, dragon);
        double push = PDConfig.WATER_BREATH_PUSH.get() * (0.6D + 0.25D * stage);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(end, radius * 2, radius * 2, radius * 2))) {
            if (canHit(dragon, target) && dragon.hasLineOfSight(target)) {
                target.hurt(source, damage);
                applyEffect(target, dragon, 40 * (stage + 1));
                Vec3 away = target.position().subtract(end);
                Vec3 flat = new Vec3(away.x, 0.0D, away.z);
                if (flat.lengthSqr() < 1.0E-4D) {
                    flat = new Vec3(dir.x, 0.0D, dir.z);
                }
                double falloff = Math.max(0.3D, 1.0D - away.length() / (radius + 1.0D));
                flat = flat.lengthSqr() < 1.0E-6D ? Vec3.ZERO : flat.normalize();
                shove(target, flat.x, 0.45D, flat.z, push * falloff);
            }
        }
        douse(level, dragon, BlockPos.containing(end), Math.min(3, 1 + stage / 2));
    }

    /**
     * Empurra na direção (x, z), com um pouco para cima; a resistência a repulsão conta. Jogadores só veem o empurrão se o
     * movimento for reenviado, por isso o {@code hurtMarked}.
     */
    static void shove(LivingEntity target, double x, double up, double z, double strength) {
        double k = strength * (1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        if (k <= 0.0D) {
            return;
        }
        target.push(x * k, up * k, z * k);
        target.hurtMarked = true;
    }

    /** Apaga fogo e endurece lava num cubo de raio {@code radius}. */
    public static void douse(Level level, EntityDragonBase dragon, BlockPos center, int radius) {
        boolean lava = PDConfig.WATER_BREATH_QUENCHES_LAVA.get() && DragonUtils.canGrief(dragon) && ForgeEventFactory.getMobGriefingEvent(level, dragon);
        boolean hissed = false;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            if (state.getBlock() instanceof BaseFireBlock) {
                level.removeBlock(pos, false);
                hissed = true;
            } else if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) {
                CampfireBlock.dowse(dragon, level, pos, state);
                level.setBlock(pos, state.setValue(CampfireBlock.LIT, false), 11);
                hissed = true;
            } else if (state.getBlock() instanceof AbstractCandleBlock && state.hasProperty(BlockStateProperties.LIT)
                    && state.getValue(BlockStateProperties.LIT)) {
                AbstractCandleBlock.extinguish(null, state, level, pos);
            } else if (lava && !(state.getBlock() instanceof IDragonProof)) {
                FluidState fluid = state.getFluidState();
                if (fluid.is(FluidTags.LAVA)) {
                    level.setBlockAndUpdate(pos, fluid.isSource() ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
                    level.levelEvent(1501, pos, 0); // chiado e fumaça, como água caindo na lava
                }
            }
        }
        if (hissed) {
            level.playSound(null, center, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 1.6F);
        }
    }

    public static void applyEffect(LivingEntity target, EntityDragonBase dragon, int ticks) {
        target.addEffect(new MobEffectInstance(PDEffects.SOAKED.get(), ticks, 0), dragon);
    }

    public static DamageSource damage(Level level, EntityDragonBase dragon) {
        Player rider = dragon.getRidingPlayer();
        return PDDamageTypes.source(level, PDDamageTypes.DRAGON_WATER, dragon, rider != null ? rider : dragon);
    }

    private static boolean canHit(EntityDragonBase dragon, LivingEntity target) {
        return !dragon.is(target) && !dragon.hasPassenger(target) && !DragonUtils.onSameTeam(dragon, target);
    }
}
