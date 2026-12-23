package com.glitchcat.poisondragons.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

/** Partículas do dragão de sculk: o anel de som do sopro e a fagulha ciano. */
public final class SculkParticles {
    private SculkParticles() {
    }

    /**
     * Anel de som: um disco perpendicular ao sopro, e não virado para a câmera, que cresce e some enquanto anda. Vários em
     * sequência formam o túnel de ondas.
     */
    public static final class Wave extends TextureSheetParticle {
        private final Vector3f right;
        private final Vector3f up;
        private final float startSize;

        Wave(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            super(level, x, y, z, vx, vy, vz);
            this.xd = vx;
            this.yd = vy;
            this.zd = vz;
            this.hasPhysics = false;
            this.friction = 1.0F;
            this.gravity = 0.0F;
            this.lifetime = 12;
            this.startSize = 0.35F;
            this.quadSize = startSize;
            this.alpha = 0.0F;
            float shade = random.nextFloat() * 0.25F;
            this.setColor(0.10F + shade, 0.78F + shade * 0.6F, 0.85F + shade * 0.5F);
            Vector3f dir = new Vector3f((float) vx, (float) vy, (float) vz);
            if (dir.lengthSquared() < 1.0E-6F) {
                dir.set(0, 1, 0);
            }
            dir.normalize();
            Vector3f ref = Math.abs(dir.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
            this.right = new Vector3f(dir).cross(ref).normalize();
            this.up = new Vector3f(this.right).cross(dir).normalize();
        }

        @Override
        public float getQuadSize(float partialTicks) {
            float life = Mth.clamp((this.age + partialTicks) / this.lifetime, 0.0F, 1.0F);
            return this.startSize + life * 1.7F;
        }

        @Override
        public void render(@NotNull VertexConsumer vc, @NotNull Camera camera, float partialTicks) {
            float life = Mth.clamp((this.age + partialTicks) / this.lifetime, 0.0F, 1.0F);
            float a = Mth.sin(life * Mth.PI) * 0.75F;
            Vec3 cam = camera.getPosition();
            float cx = (float) (Mth.lerp(partialTicks, this.xo, this.x) - cam.x);
            float cy = (float) (Mth.lerp(partialTicks, this.yo, this.y) - cam.y);
            float cz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - cam.z);
            float s = this.getQuadSize(partialTicks);
            // as duas faces: o anel é visto tanto de quem sopra quanto de quem é atingido
            corner(vc, cx, cy, cz, -s, -s, this.getU1(), this.getV1(), a);
            corner(vc, cx, cy, cz, -s, s, this.getU1(), this.getV0(), a);
            corner(vc, cx, cy, cz, s, s, this.getU0(), this.getV0(), a);
            corner(vc, cx, cy, cz, s, -s, this.getU0(), this.getV1(), a);
            corner(vc, cx, cy, cz, s, -s, this.getU0(), this.getV1(), a);
            corner(vc, cx, cy, cz, s, s, this.getU0(), this.getV0(), a);
            corner(vc, cx, cy, cz, -s, s, this.getU1(), this.getV0(), a);
            corner(vc, cx, cy, cz, -s, -s, this.getU1(), this.getV1(), a);
        }

        private void corner(VertexConsumer vc, float cx, float cy, float cz, float r, float u, float tu, float tv, float a) {
            vc.vertex(cx + this.right.x * r + this.up.x * u, cy + this.right.y * r + this.up.y * u, cz + this.right.z * r + this.up.z * u)
                    .uv(tu, tv).color(this.rCol, this.gCol, this.bCol, a).uv2(LightTexture.FULL_BRIGHT).endVertex();
        }

        @Override
        public @NotNull ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
            @Override
            public Particle createParticle(@NotNull SimpleParticleType type, @NotNull ClientLevel level, double x, double y, double z,
                                           double vx, double vy, double vz) {
                Wave wave = new Wave(level, x, y, z, vx, vy, vz);
                wave.pickSprite(sprites);
                return wave;
            }
        }
    }

    /** Fagulha de sculk: sobe devagar, pisca em ciano e apaga. */
    public static final class Mote extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final float startSize;

        Mote(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
            super(level, x, y, z, vx, vy, vz);
            this.sprites = sprites;
            this.xd = vx + (random.nextDouble() - 0.5D) * 0.015D;
            this.yd = vy + 0.004D;
            this.zd = vz + (random.nextDouble() - 0.5D) * 0.015D;
            this.friction = 0.93F;
            this.lifetime = 18 + random.nextInt(16);
            this.startSize = 0.07F + random.nextFloat() * 0.09F;
            this.quadSize = startSize;
            this.hasPhysics = false;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            if (!this.removed) {
                this.setSpriteFromAge(sprites);
                float life = (float) this.age / this.lifetime;
                this.quadSize = startSize * (1.0F - life * life * 0.7F);
            }
        }

        @Override
        public int getLightColor(float partialTicks) {
            return LightTexture.FULL_BRIGHT;
        }

        @Override
        public @NotNull ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }

        public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
            @Override
            public Particle createParticle(@NotNull SimpleParticleType type, @NotNull ClientLevel level, double x, double y, double z,
                                           double vx, double vy, double vz) {
                return new Mote(level, x, y, z, vx, vy, vz, sprites);
            }
        }
    }
}
