package com.glitchcat.poisondragons.client.particle;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
import com.glitchcat.poisondragons.transcend.AscendedLook;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

/** Partículas do dragão de bactéria. */
public final class BacteriaParticles {
    private BacteriaParticles() {
    }

    /** Do rosa-choque ao rosa pastel, com um brilho próprio. */
    private static final float[] HOT = {0.84F, 0.13F, 0.46F};
    private static final float[] PASTEL = {1.00F, 0.70F, 0.84F};
    /** Ectoplasma do dragão fantasma (tinta 2 a 4): azul fluorescente, verde-piscina e púrpura. */
    private static final float[][] SPECTRAL = {{0.25F, 0.68F, 1.00F}, {0.22F, 0.95F, 0.80F}, {0.64F, 0.34F, 1.00F}};

    /** Ar pressurizado do dragão dos ventos (tinta -2 a 0): branco, inox e azul-acinzentado. */
    private static final float[][] AIR = {{1.00F, 1.00F, 1.00F}, {0.82F, 0.87F, 0.92F}, {0.50F, 0.62F, 0.74F}};

    /** Sopro do dragão do End (tinta -5 a -3): rosa aceso, o roxo do Bafo de Dragão e o escuro do vazio. */
    private static final float[][] VOID = {{0.95F, 0.55F, 1.00F}, {0.74F, 0.12F, 0.86F}, {0.28F, 0.04F, 0.42F}};

    /** Formas transcendidas (tinta 5 em diante, três unidades por forma, na ordem de {@code Ascension}). */
    private static final float[][] ASCENDED = recolored(new float[][]{
            {1.00F, 0.86F, 0.38F}, {1.00F, 0.38F, 0.06F}, {0.36F, 0.09F, 0.05F},
            {0.95F, 1.00F, 1.00F}, {0.60F, 0.90F, 1.00F}, {0.24F, 0.50F, 0.78F},
            {0.98F, 0.98F, 1.00F}, {0.55F, 0.72F, 1.00F}, {0.32F, 0.27F, 0.56F},
            {0.74F, 0.72F, 0.38F}, {0.42F, 0.40F, 0.20F}, {0.20F, 0.14F, 0.13F},
            {0.50F, 1.00F, 0.66F}, {0.14F, 0.88F, 0.80F}, {0.05F, 0.04F, 0.07F},
            {0.34F, 0.92F, 1.00F}, {0.08F, 0.27F, 0.60F}, {0.03F, 0.06F, 0.17F},
            {0.06F, 0.04F, 0.07F}, {0.26F, 0.07F, 0.12F}, {0.91F, 0.87F, 0.82F},
            {1.00F, 0.97F, 0.95F}, {0.90F, 0.10F, 0.20F}, {0.12F, 0.02F, 0.05F},
            {1.00F, 1.00F, 1.00F}, {0.74F, 0.90F, 1.00F}, {0.52F, 0.63F, 0.74F},
            {0.80F, 0.84F, 0.94F}, {0.07F, 0.07F, 0.10F}, {0.02F, 0.02F, 0.03F}});

    /** As mesmas cores nas quatro colorações, na ordem de {@code AscendedLook}. */
    private static float[][] recolored(float[][] base) {
        float[][] out = new float[AscendedLook.count() * 3][];
        for (int i = 0; i < out.length; i++) {
            float[] c = base[i % base.length];
            int rgb = AscendedLook.byIndex(i / 3).map(ColorMath.rgbf(c[0], c[1], c[2]));
            out[i] = i < base.length ? c : new float[]{ColorMath.r(rgb) / 255F, ColorMath.g(rgb) / 255F, ColorMath.b(rgb) / 255F};
        }
        return out;
    }

    /** As cores entre as quais a tinta cai e onde, entre elas ({@code out[0]}). */
    private static float[][] between(float tint, float jitter, float[] out) {
        if (tint >= 5.0F) {
            int form = Math.min(ASCENDED.length / 3 - 1, (int) ((tint - 5.0F) / 3.0F));
            float t = Mth.clamp(tint - 5.0F - form * 3.0F + jitter, 0.0F, 1.999F);
            out[0] = t - (int) t;
            return new float[][]{ASCENDED[form * 3 + (int) t], ASCENDED[form * 3 + (int) t + 1]};
        }
        if (tint >= 2.0F) {
            float t = Mth.clamp(tint - 2.0F + jitter, 0.0F, 1.999F);
            out[0] = t - (int) t;
            return new float[][]{SPECTRAL[(int) t], SPECTRAL[(int) t + 1]};
        }
        if (tint < -2.5F) {
            float t = Mth.clamp(tint - CorruptionParticleOptions.VOID + jitter, 0.0F, 1.999F);
            out[0] = t - (int) t;
            return new float[][]{VOID[(int) t], VOID[(int) t + 1]};
        }
        if (tint < 0.0F) {
            float t = Mth.clamp(tint + 2.0F + jitter, 0.0F, 1.999F);
            out[0] = t - (int) t;
            return new float[][]{AIR[(int) t], AIR[(int) t + 1]};
        }
        out[0] = Mth.clamp(tint + jitter, 0.0F, 1.0F);
        return new float[][]{HOT, PASTEL};
    }

    /**
     * Gota do jato de corrupção. As do núcleo voam no eixo, esticadas na direção do movimento; as dos fios giram em volta
     * do eixo enquanto ele avança, e dois fios defasados de meia volta desenham a espiral dupla rosa em volta do
     * jato. O raio abre um pouco com o tempo, como uma nuvem que se espalha.
     */
    public static final class Corruption extends TextureSheetParticle {
        private double ax;
        private double ay;
        private double az;
        private double dx;
        private double dy;
        private double dz;
        private final Vector3f u = new Vector3f();
        private final Vector3f v = new Vector3f();
        private final boolean core;
        private float phase;
        private final float spin;
        private float radius;
        private final float grow;
        private final float startAlpha;
        private final boolean ascended;
        /** Luz própria; podridão e óleo não têm. */
        private final int glow;
        /** Luz do lugar, lida uma vez por tique (e não por quadro). */
        private int light;
        private static final Vector3f AXIS = new Vector3f(), SIDE = new Vector3f();

        Corruption(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, CorruptionParticleOptions o, SpriteSet sprites) {
            super(level, x, y, z);
            this.ax = x;
            this.ay = y;
            this.az = z;
            this.dx = vx;
            this.dy = vy;
            this.dz = vz;
            this.core = o.radius() < 0.01F;
            Vector3f dir = new Vector3f((float) vx, (float) vy, (float) vz);
            if (dir.lengthSquared() < 1.0E-8F) {
                dir.set(0F, 1F, 0F);
            }
            dir.normalize();
            Vector3f ref = Math.abs(dir.y) < 0.9F ? new Vector3f(0F, 1F, 0F) : new Vector3f(1F, 0F, 0F);
            dir.cross(ref, this.u).normalize();
            dir.cross(this.u, this.v).normalize();
            this.phase = o.phase();
            this.spin = o.spin();
            this.radius = o.radius();
            this.grow = o.radius() * 0.05F;
            this.hasPhysics = false;
            this.gravity = 0.0F;
            this.friction = o.radius() < 0.01F ? 0.94F : 0.99F; // os fios quase não freiam, para a hélice não desmanchar
            this.xd = 0.0D;
            this.yd = 0.0D;
            this.zd = 0.0D;
            this.lifetime = (this.core ? 7 : 10) + this.random.nextInt(5);
            this.quadSize = o.size() * (0.8F + this.random.nextFloat() * 0.4F);
            float[] mix = new float[1];
            float[][] pair = between(o.tint(), (this.random.nextFloat() - 0.5F) * 0.2F, mix);
            float[] from = pair[0];
            float[] to = pair[1];
            float t = mix[0];
            float shade = 0.85F + this.random.nextFloat() * 0.25F;
            this.setColor(Math.min(1.0F, Mth.lerp(t, from[0], to[0]) * shade), Math.min(1.0F, Mth.lerp(t, from[1], to[1]) * shade),
                    Math.min(1.0F, Mth.lerp(t, from[2], to[2]) * shade));
            // as formas transcendidas sopram mais denso e com luz própria
            this.ascended = o.tint() >= 5.0F;
            int form = (int) ((o.tint() - 5.0F) / 3.0F) % Ascension.values().length;
            this.glow = o.tint() < -2.5F ? 13 : o.tint() < 0.0F ? 0 : !this.ascended ? 11 : form == 3 || form == 6 ? 4 : form == 8 ? 6 : form == 9 ? 8 : 15; // Decadência e Phyrexian, na ordem de Ascension
            this.startAlpha = this.ascended ? 1.0F : this.core ? 0.9F : 0.8F;
            this.alpha = this.startAlpha;
            this.pickSprite(sprites);
            this.place();
            this.light = this.glowingLight();
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
        }

        private void place() {
            float c = Mth.cos(this.phase) * this.radius;
            float s = Mth.sin(this.phase) * this.radius;
            this.setPos(this.ax + c * this.u.x + s * this.v.x, this.ay + c * this.u.y + s * this.v.y, this.az + c * this.u.z + s * this.v.z);
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            this.ax += this.dx;
            this.ay += this.dy;
            this.az += this.dz;
            this.dx *= this.friction;
            this.dy *= this.friction;
            this.dz *= this.friction;
            this.phase += this.spin;
            this.radius += this.grow;
            this.place();
            if ((this.age & 1) == 0) {
                this.light = this.glowingLight();
            }
            float life = (float) this.age / this.lifetime;
            this.alpha = this.startAlpha * (1.0F - life * life * (this.ascended ? life : 1.0F));
        }

        @Override
        public void render(@NotNull VertexConsumer vc, @NotNull Camera camera, float partialTicks) {
            if (!this.core) {
                super.render(vc, camera, partialTicks);
                return;
            }
            // núcleo: um risco na direção do eixo, de frente para a câmera
            Vec3 cam = camera.getPosition();
            float cx = (float) (Mth.lerp(partialTicks, this.xo, this.x) - cam.x);
            float cy = (float) (Mth.lerp(partialTicks, this.yo, this.y) - cam.y);
            float cz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - cam.z);
            Vector3f axis = AXIS.set((float) this.dx, (float) this.dy, (float) this.dz);
            float speed = axis.length();
            if (speed < 1.0E-4F) {
                axis.set(0F, 1F, 0F);
            } else {
                axis.div(speed);
            }
            Vector3f side = SIDE.set(axis).cross(cx, cy, cz);
            if (side.lengthSquared() < 1.0E-6F) {
                side.set(1F, 0F, 0F);
            }
            float width = this.getQuadSize(partialTicks);
            side.normalize(width);
            axis.mul(width + Math.min(1.2F, speed * 0.7F));
            int light = this.getLightColor(partialTicks);
            vertex(vc, cx - axis.x - side.x, cy - axis.y - side.y, cz - axis.z - side.z, this.getU1(), this.getV1(), light);
            vertex(vc, cx + axis.x - side.x, cy + axis.y - side.y, cz + axis.z - side.z, this.getU1(), this.getV0(), light);
            vertex(vc, cx + axis.x + side.x, cy + axis.y + side.y, cz + axis.z + side.z, this.getU0(), this.getV0(), light);
            vertex(vc, cx - axis.x + side.x, cy - axis.y + side.y, cz - axis.z + side.z, this.getU0(), this.getV1(), light);
        }

        private void vertex(VertexConsumer vc, float x, float y, float z, float u, float v, int light) {
            vc.vertex(x, y, z).uv(u, v).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
        }

        /** Brilha um pouco no escuro: a corrupção tem luz própria, mas não tanto quanto fogo. */
        @Override
        protected int getLightColor(float partialTicks) {
            return this.light;
        }

        private int glowingLight() {
            int base = super.getLightColor(0F);
            int block = Math.max(base & 0xFFFF, this.glow << 4);
            int sky = base >>> 16;
            if (this.glow < 8 && sky < 240) {
                // o ar não brilha, e a gota que entra no chão não pode ficar preta: vale o céu de logo acima
                sky = Math.max(sky, this.level.getBrightness(LightLayer.SKY, BlockPos.containing(this.x, this.y + 1.5D, this.z)) << 4);
            }
            return sky << 16 | block;
        }

        @Override
        public @NotNull ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        public record Provider(SpriteSet sprites) implements ParticleProvider<CorruptionParticleOptions> {
            @Override
            public Particle createParticle(@NotNull CorruptionParticleOptions o, @NotNull ClientLevel level, double x, double y, double z,
                                           double vx, double vy, double vz) {
                return new Corruption(level, x, y, z, vx, vy, vz, o, sprites);
            }
        }
    }
}
