package com.glitchcat.poisondragons.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/** Partículas do veneno: o gás do sopro e a gota de peçonha. */
public final class PoisonParticles {
    private PoisonParticles() {
    }

    /** Baforada de gás tóxico: cresce, sobe devagar, percorre as 8 imagens e some. Tom entre verde-claro e amarelo. */
    public static final class Gas extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final float startSize;

        Gas(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
            super(level, x, y, z, vx, vy, vz);
            this.sprites = sprites;
            this.xd = vx + (random.nextDouble() - 0.5D) * 0.02D;
            this.yd = vy + 0.004D;
            this.zd = vz + (random.nextDouble() - 0.5D) * 0.02D;
            this.lifetime = 28 + random.nextInt(18);
            this.startSize = 0.22F + random.nextFloat() * 0.28F;
            this.quadSize = startSize;
            this.friction = 0.92F;
            float t = random.nextFloat();
            this.rCol = Mth.lerp(t, 0.72F, 1.0F);
            this.gCol = Mth.lerp(t, 0.98F, 0.92F);
            this.bCol = Mth.lerp(t, 0.55F, 0.45F);
            this.alpha = 0.85F;
            this.roll = random.nextFloat() * Mth.TWO_PI;
            this.oRoll = roll;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            if (!this.removed) {
                this.setSpriteFromAge(sprites);
                float life = (float) this.age / this.lifetime;
                this.quadSize = startSize * (1.0F + life * 1.6F);
                this.alpha = 0.85F * (1.0F - life * life);
                this.oRoll = this.roll;
                this.roll += 0.02F;
            }
        }

        @Override
        public @NotNull ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
            @Override
            public Particle createParticle(@NotNull SimpleParticleType type, @NotNull ClientLevel level, double x, double y, double z,
                                           double vx, double vy, double vz) {
                return new Gas(level, x, y, z, vx, vy, vz, sprites);
            }
        }
    }

    /** Gota de peçonha: cai com gravidade e some ao tocar o chão. */
    public static final class Drip extends TextureSheetParticle {
        Drip(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            super(level, x, y, z, vx, vy, vz);
            this.xd = vx * 0.3D;
            this.yd = Math.min(vy, 0.0D);
            this.zd = vz * 0.3D;
            this.gravity = 0.6F;
            this.lifetime = 30 + random.nextInt(20);
            this.quadSize = 0.06F + random.nextFloat() * 0.05F;
            this.hasPhysics = true;
        }

        @Override
        public void tick() {
            super.tick();
            if (this.onGround) {
                this.remove();
            }
        }

        @Override
        public @NotNull ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }

        public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
            @Override
            public Particle createParticle(@NotNull SimpleParticleType type, @NotNull ClientLevel level, double x, double y, double z,
                                           double vx, double vy, double vz) {
                Drip drip = new Drip(level, x, y, z, vx, vy, vz);
                drip.pickSprite(sprites);
                return drip;
            }
        }
    }
}
