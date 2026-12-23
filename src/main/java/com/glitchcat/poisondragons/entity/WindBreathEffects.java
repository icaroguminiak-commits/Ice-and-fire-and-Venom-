package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.github.alexthe666.iceandfire.api.event.DragonFireDamageWorldEvent;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;

/**
 * O que o sopro e a carga do dragão dos ventos fazem no mundo. O sopro é ar pressurizado em vórtice:
 * <ul>
 *     <li>dano {@code poisondragons:dragon_wind} e Vendaval em quem é atingido;</li>
 *     <li>quem está perto do jato é puxado para o eixo, gira em volta dele e é carregado na direção do sopro, junto com os
 *     itens soltos;</li>
 *     <li>flechas e outros projéteis que entram nele são desviados.</li>
 * </ul>
 * A carga é uma bala de ar que abre um redemoinho no fim: suga tudo em volta e joga para cima. Não mexe em blocos.
 */
public final class WindBreathEffects {
    private WindBreathEffects() {
    }

    /** Um tique do jato atingindo {@code impact} (servidor). Área e dano crescem com o estágio. */
    public static void breathImpact(Level level, Vec3 impact, EntityDragonBase dragon) {
        BlockPos center = BlockPos.containing(impact);
        if (level.isClientSide || MinecraftForge.EVENT_BUS.post(new DragonFireDamageWorldEvent(dragon, center.getX(), center.getY(), center.getZ()))) {
            return;
        }
        int stage = dragon.getDragonStage();
        double reach = stage <= 3 ? 3.0D : 1.0D + stage * 1.1D;
        hitArea(level, impact, dragon, reach, (float) (PDConfig.WIND_BREATH_DAMAGE.get() * stage), stage);
        vortex(dragon, dragon.getHeadPosition(), impact, reach, 0.10D + 0.05D * stage);
    }

    /** Puxa para o eixo do sopro, gira em volta dele e carrega o que está a até {@code reach} de {@code impact}. */
    public static void vortex(EntityDragonBase dragon, Vec3 head, Vec3 impact, double reach, double strength) {
        double push = strength * PDConfig.WIND_BREATH_PUSH.get();
        Vec3 way = impact.subtract(head);
        Vec3 dir = way.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : way.normalize();
        for (Entity e : dragon.level().getEntities(dragon, AABB.ofSize(impact, reach * 2, reach * 2, reach * 2), e -> swept(dragon, e))) {
            Vec3 off = e.position().add(0.0D, e.getBbHeight() * 0.5D, 0.0D).subtract(impact);
            off = off.subtract(dir.scale(off.dot(dir)));
            Vec3 around = dir.cross(off);
            around = around.lengthSqr() < 1.0E-4D ? Vec3.ZERO : around.normalize();
            blow(e, dir.add(around.scale(0.7D)).subtract(off.scale(0.35D / reach)).add(0.0D, 0.15D, 0.0D), push);
        }
    }

    /** O ataque carregado: uma linha até a primeira criatura ou bloco e um estouro no fim. */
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
        for (double t = 1.0D; t < length; t += 1.5D) {
            Vec3 p = from.add(dir.scale(t));
            // contagem 0: a partícula sai com a velocidade dada; um anel de ar a cada passo
            for (int i = 0; i < 4; i++) {
                server.sendParticles(new CorruptionParticleOptions((float) (t * 0.9D + i * Math.PI / 2.0D), 0.5F + 0.08F * stage, 0.6F, -1.8F + 0.4F * i, 0.16F + 0.03F * stage),
                        p.x, p.y, p.z, 0, dir.x, dir.y, dir.z, 0.5D);
            }
        }
        double radius = 2.0D + stage * 0.9D;
        whirl(server, end, radius, stage);
        level.playSound(null, end.x, end.y, end.z, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 2.5F, 0.6F);
        double lift = PDConfig.WIND_BREATH_PUSH.get() * (0.45D + 0.13D * stage);
        for (Entity e : level.getEntities(dragon, AABB.ofSize(end, radius * 2, radius * 2, radius * 2), e -> swept(dragon, e))) {
            Vec3 in = end.subtract(e.position());
            Vec3 flat = new Vec3(in.x, 0.0D, in.z);
            Vec3 around = new Vec3(-flat.z, 0.0D, flat.x).normalize();
            blow(e, flat.scale(0.35D / radius).add(around.scale(0.35D)).add(0.0D, 1.0D, 0.0D), lift);
        }
        hitArea(level, end, dragon, radius, (float) (PDConfig.WIND_BREATH_DAMAGE.get() * stage * 2.5D), stage + 1);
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

    /** O redemoinho: três braços que sobem abrindo. */
    private static void whirl(ServerLevel level, Vec3 at, double radius, int stage) {
        int steps = 8 + stage * 2;
        for (int arm = 0; arm < 3; arm++) {
            for (int i = 0; i < steps; i++) {
                double t = i / (double) steps;
                level.sendParticles(new CorruptionParticleOptions((float) (arm * Math.PI * 2.0D / 3.0D + t * 7.0D), (float) (radius * (0.15D + 0.6D * t)), 0.5F,
                        -1.8F + 0.5F * arm, 0.2F + 0.04F * stage), at.x, at.y - 0.5D + t * radius * 1.3D, at.z, 0, 0.0D, 1.0D, 0.0D, 0.18D);
            }
        }
    }

    /** O que o vento carrega: criaturas que ele pode ferir, itens, experiência e projéteis dos outros. */
    public static boolean swept(EntityDragonBase dragon, Entity e) {
        if (e instanceof LivingEntity living) {
            return canHit(dragon, living) && !living.isSpectator() && dragon.hasLineOfSight(living);
        }
        return e instanceof ItemEntity || e instanceof ExperienceOrb || e instanceof Projectile p && p.getOwner() != dragon && p.getOwner() != dragon.getRidingPlayer();
    }

    /** Empurra em {@code way}, contando a resistência a repulsão. Jogadores só veem se o movimento for reenviado. */
    public static void blow(Entity e, Vec3 way, double strength) {
        double k = e instanceof LivingEntity living ? strength * (1.0D - living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) : strength;
        if (k > 0.0D) {
            e.push(way.x * k, way.y * k, way.z * k);
            e.hurtMarked = true;
        }
    }

    public static void applyEffect(LivingEntity target, EntityDragonBase dragon, int ticks) {
        target.addEffect(new MobEffectInstance(PDEffects.WINDSWEPT.get(), ticks, 0), dragon);
    }

    public static DamageSource damage(Level level, EntityDragonBase dragon) {
        Player rider = dragon.getRidingPlayer();
        return PDDamageTypes.source(level, PDDamageTypes.DRAGON_WIND, dragon, rider != null ? rider : dragon);
    }

    private static boolean canHit(EntityDragonBase dragon, LivingEntity target) {
        return !dragon.is(target) && !dragon.hasPassenger(target) && !DragonUtils.onSameTeam(dragon, target);
    }
}
