package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.api.event.DragonFireDamageWorldEvent;
import com.github.alexthe666.iceandfire.block.IDragonProof;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import com.github.alexthe666.iceandfire.misc.IafSoundRegistry;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

/**
 * O que os tiros de ectoplasma do dragão fantasma fazem no mundo: primeiro a implosão, que arrasta criaturas e itens para
 * o centro, e depois a explosão, com dano {@code poisondragons:dragon_ghost} (mais forte perto do centro), empurrão para
 * fora e Assombração. Só a carga quebra blocos, respeitando {@link IDragonProof}, {@code mobGriefing} e a configuração.
 */
public final class GhostBreathEffects {
    private GhostBreathEffects() {
    }

    /** Alcance da explosão (blocos). */
    public static double radius(int stage, boolean heavy) {
        return heavy ? 2.8D + stage * 0.8D : 2.0D + stage * 0.45D;
    }

    /** O ataque carregado: um tiro maior. */
    public static void charge(Level level, Vec3 from, Vec3 dir, EntityDragonBase dragon) {
        if (!level.isClientSide) {
            EntityEctoplasmShot.shoot(dragon, from, dir, true);
        }
    }

    static void implosionSound(Level level, Vec3 at, boolean heavy) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.HOSTILE, heavy ? 2.5F : 1.2F, heavy ? 0.5F : 0.9F);
    }

    /** Um tique da implosão: tudo em volta é arrastado para o centro (itens também), sem ferir. */
    public static void pull(Level level, Vec3 center, @Nullable EntityDragonBase dragon, double radius, boolean heavy) {
        double reach = radius * 1.35D;
        for (Entity e : level.getEntities(dragon, AABB.ofSize(center, reach * 2, reach * 2, reach * 2),
                e -> e instanceof ItemEntity || e instanceof LivingEntity && dragon != null && canHit(dragon, e))) {
            Vec3 way = center.subtract(e.getBoundingBox().getCenter());
            double dist = way.length();
            if (dist > reach || dist < 0.4D) {
                continue;
            }
            double resist = e instanceof LivingEntity living ? living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 0.0D;
            double force = (heavy ? 0.34D : 0.24D) * (1.0D - 0.5D * dist / reach) * (1.0D - Mth.clamp(resist, 0.0D, 1.0D));
            // não passa do centro num tique só
            e.setDeltaMovement(e.getDeltaMovement().scale(0.65D).add(way.scale(Math.min(force, dist * 0.5D) / dist)));
            e.hurtMarked = true;
            e.fallDistance = 0.0F;
        }
    }

    /** A explosão, depois da implosão. */
    public static void burst(Level level, Vec3 center, EntityDragonBase dragon, int stage, boolean heavy) {
        BlockPos at = BlockPos.containing(center);
        if (level.isClientSide || MinecraftForge.EVENT_BUS.post(new DragonFireDamageWorldEvent(dragon, at.getX(), at.getY(), at.getZ()))) {
            return;
        }
        double radius = radius(stage, heavy);
        float damage = (float) (PDConfig.GHOST_BREATH_DAMAGE.get() * stage * (heavy ? 2.6D : 1.3D));
        DamageSource source = damage(level, dragon);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, radius * 2, radius * 2, radius * 2))) {
            Vec3 way = target.getBoundingBox().getCenter().subtract(center);
            double dist = Math.max(0.0D, way.length() - target.getBbWidth() / 2.0D);
            if (dist > radius || !canHit(dragon, target) || !reaches(level, center, target)) {
                continue;
            }
            double near = 1.0D - dist / radius;
            target.hurt(source, damage * (float) (0.5D + 0.5D * near));
            applyEffect(target, dragon, 40 * (stage + (heavy ? 1 : 0)));
            double resist = 1.0D - Mth.clamp(target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0D, 1.0D);
            Vec3 push = way.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 1.0D, 0.0D) : way.normalize();
            double force = (heavy ? 1.3D : 0.7D) * (0.4D + 0.6D * near) * resist;
            target.setDeltaMovement(target.getDeltaMovement().scale(0.3D).add(push.x * force, 0.18D * force + Math.max(0.0D, push.y) * force * 0.7D, push.z * force));
            target.hurtMarked = true;
        }
        if (heavy && canGrief(level, dragon)) {
            crater(level, dragon, center, 1.4D + stage * 0.45D);
        }
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, heavy ? 3.0F : 1.3F, heavy ? 0.75F : 1.35F);
        level.playSound(null, center.x, center.y, center.z, IafSoundRegistry.GHOST_ATTACK, SoundSource.HOSTILE, heavy ? 2.0F : 0.9F, 0.8F);
    }

    /** A explosão não atravessa paredes: precisa haver linha até o meio ou até os olhos do alvo. */
    private static boolean reaches(Level level, Vec3 center, LivingEntity target) {
        for (Vec3 point : new Vec3[]{target.getBoundingBox().getCenter(), target.getEyePosition()}) {
            if (level.clip(new ClipContext(center, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target)).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    private static boolean canGrief(Level level, EntityDragonBase dragon) {
        return PDConfig.GHOST_CHARGE_BREAKS.get() && DragonUtils.canGrief(dragon) && ForgeEventFactory.getMobGriefingEvent(level, dragon);
    }

    /** Uma cratera pequena, de borda irregular; um em cada quatro blocos cai como item. */
    private static void crater(Level level, EntityDragonBase dragon, Vec3 center, double radius) {
        BlockPos mid = BlockPos.containing(center);
        int r = Mth.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(mid.offset(-r, -r, -r), mid.offset(r, r, r))) {
            double dist = Math.sqrt(center.distanceToSqr(Vec3.atCenterOf(pos)));
            if (dist > radius - dragon.getRandom().nextDouble() * 0.8D) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty() || state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0.0F
                    || state.getBlock() instanceof IDragonProof || !DragonUtils.canDragonBreak(state, dragon)) {
                continue;
            }
            if (dragon.getRandom().nextInt(4) == 0) {
                Block.dropResources(state, level, pos.immutable());
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    public static void applyEffect(LivingEntity target, EntityDragonBase dragon, int ticks) {
        target.addEffect(new MobEffectInstance(PDEffects.HAUNTING.get(), ticks, 0), dragon);
    }

    public static DamageSource damage(Level level, EntityDragonBase dragon) {
        Player rider = dragon.getRidingPlayer();
        return PDDamageTypes.source(level, PDDamageTypes.DRAGON_GHOST, dragon, rider != null ? rider : dragon);
    }

    static boolean canHit(EntityDragonBase dragon, Entity target) {
        return !dragon.is(target) && !dragon.hasPassenger(target) && !DragonUtils.onSameTeam(dragon, target);
    }
}
