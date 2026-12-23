package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.api.event.DragonFireDamageWorldEvent;
import com.github.alexthe666.iceandfire.block.IDragonProof;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * O que o sopro e a explosão sônica do dragão de sculk fazem no mundo:
 * <ul>
 *     <li>dano {@code poisondragons:dragon_sonic}, que ignora armadura e escudo, e Escuridão;</li>
 *     <li>espalha sculk pelos blocos que o próprio jogo deixa o sculk tomar ({@code #minecraft:sculk_replaceable}),
 *     respeitando {@link IDragonProof}, {@code mobGriefing} e a configuração de griefing dos dragões;</li>
 *     <li>a explosão sônica atravessa paredes em linha reta, como a do Warden, e empurra quem acerta.</li>
 * </ul>
 */
public final class SonicBreathEffects {
    private SonicBreathEffects() {
    }

    /** Alcance da explosão sônica (blocos). */
    public static int boomRange(int stage) {
        return 16 + stage * 6;
    }

    /** Um tique do jato sônico atingindo {@code impact} (servidor). Área e dano crescem com o estágio. */
    public static void breathImpact(Level level, Vec3 impact, EntityDragonBase dragon) {
        BlockPos center = BlockPos.containing(impact);
        if (level.isClientSide || MinecraftForge.EVENT_BUS.post(new DragonFireDamageWorldEvent(dragon, center.getX(), center.getY(), center.getZ()))) {
            return;
        }
        int stage = dragon.getDragonStage();
        int radius = stage <= 3 ? 1 : stage - 2;
        if (canSpread(level, dragon)) {
            spreadSculk(level, dragon, center, radius);
        }
        double reach = stage <= 3 ? 3.5D : 2.5D + (radius + 0.5D) * 1.2D;
        DamageSource source = sonicDamage(level, dragon, dragon);
        float damage = (float) (PDConfig.SONIC_BREATH_DAMAGE.get() * stage);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(reach))) {
            if (canHit(dragon, target) && dragon.hasLineOfSight(target)) {
                target.hurt(source, damage);
                darken(target, dragon, stage);
            }
        }
    }

    /**
     * Explosão sônica: uma linha reta a partir da boca que ignora blocos. Cada criatura é atingida uma vez, com mais força
     * que um tique do jato.
     */
    public static void sonicBoom(Level level, Vec3 from, Vec3 dir, EntityDragonBase dragon) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        int stage = dragon.getDragonStage();
        int range = boomRange(stage);
        double width = 0.8D + stage * 0.35D;
        Vec3 to = from.add(dir.scale(range));
        for (int i = 1; i < range; i += stage >= 4 ? 2 : 1) {
            Vec3 p = from.add(dir.scale(i));
            server.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        server.sendParticles(PDParticles.SCULK_MOTE.get(), to.x, to.y, to.z, 20, width, width, width, 0.08D);
        DamageSource source = sonicDamage(level, dragon, dragon);
        float damage = (float) (PDConfig.SONIC_BOOM_DAMAGE.get() * stage);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(width + 1.0D))) {
            if (!canHit(dragon, target) || target.getBoundingBox().inflate(width).clip(from, to).isEmpty()
                    && !target.getBoundingBox().inflate(width).contains(from)) {
                continue;
            }
            if (target.hurt(source, damage)) {
                double resist = 1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                target.push(dir.x * 2.5D * resist, (0.35D + Math.max(0.0D, dir.y) * 0.5D) * resist, dir.z * 2.5D * resist);
                target.hurtMarked = true;
            }
            darken(target, dragon, stage + 1);
        }
        if (canSpread(level, dragon)) {
            // a onda deixa um rastro de sculk onde toca a superfície
            for (int t = 4; t < range; t += 4) {
                spreadSculk(level, dragon, BlockPos.containing(from.add(dir.scale(t))), 1);
            }
        }
    }

    private static boolean canHit(EntityDragonBase dragon, LivingEntity target) {
        return !dragon.is(target) && !dragon.hasPassenger(target) && !DragonUtils.onSameTeam(dragon, target);
    }

    private static void darken(LivingEntity target, EntityDragonBase dragon, int stage) {
        int duration = PDConfig.DARKNESS_DURATION_PER_STAGE.get() * stage;
        if (duration > 0) {
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, duration, 0), dragon);
        }
    }

    public static DamageSource sonicDamage(Level level, Entity direct, EntityDragonBase dragon) {
        Player rider = dragon.getRidingPlayer();
        return PDDamageTypes.source(level, PDDamageTypes.DRAGON_SONIC, direct, rider != null ? rider : dragon);
    }

    private static boolean canSpread(Level level, EntityDragonBase dragon) {
        return PDConfig.BREATH_SPREADS_SCULK.get() && DragonUtils.canGrief(dragon) && ForgeEventFactory.getMobGriefingEvent(level, dragon);
    }

    /** Troca blocos expostos por sculk dentro do raio: só a casca, para não encher o chão de sculk por dentro. */
    private static void spreadSculk(Level level, EntityDragonBase dragon, BlockPos center, int radius) {
        RandomSource random = dragon.getRandom();
        double max = (radius + 0.5D) * (radius + 0.5D);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (center.distSqr(pos) > max || random.nextInt(3) != 0) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.SCULK_REPLACEABLE) && !(state.getBlock() instanceof IDragonProof) && DragonUtils.canDragonBreak(state, dragon)
                    && isExposed(level, pos)) {
                level.setBlockAndUpdate(pos, Blocks.SCULK.defaultBlockState());
            }
        }
    }

    private static boolean isExposed(Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (!level.getBlockState(next).isSolidRender(level, next)) {
                return true;
            }
        }
        return false;
    }
}
