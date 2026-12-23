package com.glitchcat.poisondragons.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

/** Partículas do dragão de água. */
public final class WaterParticles {
    private WaterParticles() {
    }

    /**
     * Gota do jato pressurizado: voa reta e rápida, esticada na direção do movimento (um risco d'água, não uma bolinha),
     * bate nos blocos e, quando perde a força, cai.
     */
    public static final class Jet extends TextureSheetParticle {
        private final float width;

        Jet(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
            super(level, x, y, z, vx, vy, vz);
            this.xd = vx;
            this.yd = vy;
            this.zd = vz;
            this.friction = 0.9F;
            this.gravity = 0.35F;
            this.hasPhysics = true;
            this.lifetime = 7 + random.nextInt(6);
            this.width = 0.07F + random.nextFloat() * 0.07F;
            this.quadSize = this.width;
            float shade = random.nextFloat() * 0.25F;
            this.setColor(0.72F + shade, 0.92F + shade * 0.3F, 1.0F);
            this.alpha = 0.85F;
            this.pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            this.alpha = 0.85F * (1.0F - (float) this.age / this.lifetime * 0.6F);
        }

        @Override
        public void render(@NotNull VertexConsumer vc, @NotNull Camera camera, float partialTicks) {
            Vec3 cam = camera.getPosition();
            float cx = (float) (Mth.lerp(partialTicks, this.xo, this.x) - cam.x);
            float cy = (float) (Mth.lerp(partialTicks, this.yo, this.y) - cam.y);
            float cz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - cam.z);
            Vector3f axis = new Vector3f((float) this.xd, (float) this.yd, (float) this.zd);
            float speed = axis.length();
            if (speed < 1.0E-4F) {
                axis.set(0F, 1F, 0F);
            } else {
                axis.div(speed);
            }
            // de frente para a câmera, girando em volta do eixo do movimento
            Vector3f side = new Vector3f(axis).cross(cx, cy, cz);
            if (side.lengthSquared() < 1.0E-6F) {
                side.set(1F, 0F, 0F);
            }
            side.normalize(this.width);
            float half = this.width + Math.min(0.9F, speed * 0.55F);
            axis.mul(half);
            int light = this.getLightColor(partialTicks);
            vertex(vc, cx - axis.x - side.x, cy - axis.y - side.y, cz - axis.z - side.z, this.getU1(), this.getV1(), light);
            vertex(vc, cx + axis.x - side.x, cy + axis.y - side.y, cz + axis.z - side.z, this.getU1(), this.getV0(), light);
            vertex(vc, cx + axis.x + side.x, cy + axis.y + side.y, cz + axis.z + side.z, this.getU0(), this.getV0(), light);
            vertex(vc, cx - axis.x + side.x, cy - axis.y + side.y, cz - axis.z + side.z, this.getU0(), this.getV1(), light);
        }

        private void vertex(VertexConsumer vc, float x, float y, float z, float u, float v, int light) {
            vc.vertex(x, y, z).uv(u, v).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
        }

        @Override
        public @NotNull ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
            @Override
            public Particle createParticle(@NotNull SimpleParticleType type, @NotNull ClientLevel level, double x, double y, double z,
                                           double vx, double vy, double vz) {
                return new Jet(level, x, y, z, vx, vy, vz, sprites);
            }
        }
    }
}
