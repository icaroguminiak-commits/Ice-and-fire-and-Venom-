package com.glitchcat.poisondragons.transcend;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Os poderes que não são sopro. Cada forma se recupera no lugar dela (Magma na lava, Permafrost no frio, Tempestade na
 * trovoada, Decadência perto de quem apodrece, Abissal na água, Phyrexian ao completar uma criatura, Ether perto de quem
 * está corrompido, Hollow sempre), e as duas que não ligam para o espaço saltam até o alvo.
 */
final class AscendedPowers {
    /** Descanso entre dois saltos (ticks). */
    private static final int BLINK_REST = 160;

    private AscendedPowers() {
    }

    /** Uma vez por segundo, no servidor. */
    static void tick(Ascension form, EntityDragonBase dragon) {
        if (dragon.getHealth() < dragon.getMaxHealth()) {
            float heal = recovery(form, dragon);
            if (heal > 0.0F) {
                dragon.heal(dragon.getMaxHealth() * heal);
            }
        }
        if ((form == Ascension.ETHER || form == Ascension.HOLLOW) && dragon.getPassengers().isEmpty() && !dragon.isOrderedToSit()) {
            LivingEntity target = dragon.getTarget();
            if (target != null && target.isAlive() && dragon.tickCount >= AscensionState.of(dragon).nextBlink) {
                double d = dragon.distanceToSqr(target);
                if (d > 14.0D * 14.0D && d < 56.0D * 56.0D && dragon.getRandom().nextInt(3) == 0) {
                    blink(form, dragon, target.position(), 8.0D, 12.0D);
                }
            }
        }
    }

    /** Fração da vida máxima que a forma recupera neste segundo. */
    static float recovery(Ascension form, EntityDragonBase dragon) {
        BlockPos at = dragon.blockPosition();
        return switch (form) {
            case MAGMA -> dragon.isInLava() ? 0.02F : dragon.isOnFire() ? 0.005F : 0.0F;
            case PERMAFROST -> dragon.level().getBiome(at).value().coldEnoughToSnow(at) ? 0.01F : 0.0F;
            case STORM -> dragon.level().isThundering() && dragon.level().canSeeSky(at) ? 0.02F : 0.0F;
            case ABYSSAL -> dragon.isInWaterOrRain() ? 0.01F : 0.0F;
            case DECAY -> feed(dragon, PDEffects.DECAY.get());
            case ETHER -> feed(dragon, PDEffects.ETHER_CORRUPTION.get());
            case HOLLOW -> 0.01F;
            // no ar, ou no alto das montanhas
            case TORNADO -> dragon.isFlying() || dragon.isHovering() || at.getY() > 160 ? 0.01F : 0.0F;
            // no escuro, ou onde não há sol
            case VOID -> dragon.level().getMaxLocalRawBrightness(at) <= 4 || dragon.level().dimension() == net.minecraft.world.level.Level.END ? 0.012F : 0.0F;
            case PHYREXIAN -> 0.0F;
        };
    }

    private static float feed(EntityDragonBase dragon, net.minecraft.world.effect.MobEffect effect) {
        AABB area = dragon.getBoundingBox().inflate(16.0D);
        int n = dragon.level().getEntitiesOfClass(LivingEntity.class, area, e -> e != dragon && e.hasEffect(effect)).size();
        return Math.min(4, n) * 0.005F;
    }

    /**
     * Some daqui e aparece a uma distância entre {@code min} e {@code max} de {@code near}, onde o corpo inteiro couber.
     *
     * @return se havia lugar
     */
    static boolean blink(Ascension form, EntityDragonBase dragon, Vec3 near, double min, double max) {
        if (!(dragon.level() instanceof ServerLevel level) || dragon.isPassenger()) {
            return false;
        }
        RandomSource r = dragon.getRandom();
        boolean air = dragon.isFlying() || dragon.isHovering();
        for (int i = 0; i < 12; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double d = min + r.nextDouble() * (max - min) + dragon.getBbWidth() / 2.0D;
            Vec3 to = new Vec3(near.x + Math.cos(a) * d, near.y + (air ? 4.0D : i % 4), near.z + Math.sin(a) * d);
            AABB box = dragon.getBoundingBox().move(to.subtract(dragon.position()));
            if (!level.hasChunkAt(BlockPos.containing(to)) || !level.getWorldBorder().isWithinBounds(box) || !level.noCollision(dragon, box)) {
                continue;
            }
            Vec3 from = dragon.getBoundingBox().getCenter();
            smear(form, level, dragon, from);
            dragon.teleportTo(to.x, to.y, to.z);
            smear(form, level, dragon, dragon.getBoundingBox().getCenter());
            level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.0F, form == Ascension.ETHER ? 0.5F : 1.4F);
            level.playSound(null, to.x, to.y, to.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.0F, form == Ascension.ETHER ? 0.5F : 1.4F);
            AscensionState.of(dragon).nextBlink = dragon.tickCount + BLINK_REST;
            return true;
        }
        return false;
    }

    /** Quanto tempo a sombra dura e quanto ela descansa. */
    static final int SHADE_TICKS = 12, SHADE_REST = 120;

    /**
     * O Dragão do Vazio vira sombra ao ser atacado: por um instante nada o acerta, e quem está encostado nele se fere. Solto,
     * ainda desliza para o lado; montado, sentado ou dormindo, só se desfaz e volta.
     *
     * @return se este ataque deve passar direto
     */
    static boolean shade(EntityDragonBase dragon, net.minecraft.world.entity.Entity by) {
        AscensionState state = AscensionState.of(dragon);
        if (dragon.tickCount < state.shadeUntil) {
            return true;
        }
        if (dragon.tickCount < state.nextShade || !(dragon.level() instanceof ServerLevel level) || dragon.isNoAi()) {
            return false;
        }
        state.shadeUntil = dragon.tickCount + SHADE_TICKS;
        state.nextShade = dragon.tickCount + SHADE_REST;
        Vec3 mid = dragon.getBoundingBox().getCenter();
        AscendedParticles.shades(AscendedLook.of(Ascension.VOID, AscendedBreath.look(dragon)), level, mid, 60, dragon.getBbWidth());
        level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 2.5F, 0.6F);
        AscendedBreath.hitArea(Ascension.VOID, dragon, mid, dragon.getBbWidth() * 0.5D + 2.5D, 0.6F, 1, 120, false);
        if (dragon.getPassengers().isEmpty() && !dragon.isOrderedToSit() && !dragon.isSleeping()) {
            Vec3 way = by.position().subtract(dragon.position()).multiply(1.0D, 0.0D, 1.0D);
            if (way.lengthSqr() > 0.01D) {
                way = way.normalize();
                double side = dragon.getRandom().nextBoolean() ? 1.0D : -1.0D;
                dragon.setDeltaMovement(dragon.getDeltaMovement().add(-way.z * side * 1.1D - way.x * 0.4D, 0.1D, way.x * side * 1.1D - way.z * 0.4D));
                dragon.hasImpulse = true;
            }
        }
        return true;
    }

    private static void smear(Ascension form, ServerLevel level, EntityDragonBase dragon, Vec3 at) {
        RandomSource r = dragon.getRandom();
        AscendedLook look = AscendedLook.of(form, AscendedBreath.look(dragon));
        for (int i = 0; i < 40; i++) {
            level.sendParticles(CorruptionParticleOptions.core(look.tint(r.nextFloat() * 2.0F), 0.3F),
                    at.x + r.nextGaussian() * dragon.getBbWidth() * 0.4D, at.y + r.nextGaussian() * dragon.getBbHeight() * 0.3D,
                    at.z + r.nextGaussian() * dragon.getBbWidth() * 0.4D, 0, 0.0D, form == Ascension.ETHER ? -1.0D : 1.0D, 0.0D, 0.3D);
        }
    }
}
