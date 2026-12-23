package com.glitchcat.poisondragons.client.gear;

import com.glitchcat.poisondragons.PoisonDragons;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * SÓ CLIENTE. O rastro de um golpe: uma fita em arco na frente de quem golpeou, que corre de um lado ao outro e some em meio
 * segundo. A forma vem do elemento: a água ondula, o raio quebra em ângulos, o vento risca várias linhas finas.
 */
public class SwordSlash extends Particle {
    private static final int SEGMENTS = 20;
    private static final int BANDS = 5;
    private static final float HALF = 1.45F;

    private final LivingEntity owner;
    private final GearLook look;
    private final Vec3 forward, side, normal;
    private final boolean flip;
    private final float alphaScale, seed;
    private final TextureAtlasSprite sprite;

    private SwordSlash(ClientLevel level, LivingEntity owner, GearLook look, boolean flip, boolean firstPerson, TextureAtlasSprite sprite) {
        super(level, owner.getX(), owner.getY(), owner.getZ());
        this.owner = owner;
        this.look = look;
        this.flip = flip;
        this.sprite = sprite;
        this.alphaScale = firstPerson ? 0.75F : 1.0F;
        this.seed = this.random.nextFloat() * 100F;
        this.lifetime = 7;
        this.hasPhysics = false;
        this.setSize(5.0F, 5.0F);
        float pitch = owner.getXRot() * 0.8F, yaw = owner.getYRot();
        Vec3 f = Vec3.directionFromRotation(pitch, yaw), up = Vec3.directionFromRotation(pitch - 90F, yaw), right = f.cross(up);
        float tilt = (flip ? -1F : 1F) * (0.38F + this.random.nextFloat() * 0.25F);
        this.forward = f;
        this.side = right.scale(Mth.cos(tilt)).add(up.scale(Mth.sin(tilt)));
        this.normal = up.scale(Mth.cos(tilt)).subtract(right.scale(Mth.sin(tilt)));
        this.follow();
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
    }

    static void spawn(LivingEntity owner, GearLook look, boolean flip) {
        Minecraft mc = Minecraft.getInstance();
        if (!(owner.level() instanceof ClientLevel level) || !(mc.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES) instanceof TextureAtlas atlas)) {
            return;
        }
        boolean first = owner == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        SwordSlash slash = new SwordSlash(level, owner, look, flip, first, atlas.getSprite(PoisonDragons.id("slash")));
        mc.particleEngine.add(slash);
        slash.sparks(first ? 3 : 5);
    }

    private void follow() {
        this.setPos(this.owner.getX(), this.owner.getY() + this.owner.getEyeHeight() * (this.owner.isShiftKeyDown() ? 0.7D : 0.75D), this.owner.getZ());
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime || this.owner.isRemoved()) {
            this.remove();
            return;
        }
        this.follow();
        if (this.age < 4) {
            this.sparks(2);
        }
    }

    private void sparks(int count) {
        float head = this.angle(this.age / (float) this.lifetime * 1.5F);
        for (int i = 0; i < count; i++) {
            float a = head - (this.flip ? -1F : 1F) * this.random.nextFloat() * 0.8F, r = 1.7F + this.random.nextFloat() * 0.5F;
            Vec3 at = this.point(a, r);
            Vec3 v = this.side.scale((this.flip ? -1D : 1D) * 0.05D).add(this.forward.scale(0.03D));
            this.level.addParticle(SwordEffects.spark(this.look, this.random), this.x + at.x, this.y + at.y, this.z + at.z, v.x, v.y, v.z);
        }
    }

    /** Ângulo do arco em {@code t} de 0 a 1, no sentido do golpe. */
    private float angle(float t) {
        float a = Mth.lerp(Mth.clamp(t, 0F, 1F), -HALF, HALF);
        return this.flip ? -a : a;
    }

    private Vec3 point(float angle, float radius) {
        return this.forward.scale(Mth.cos(angle) * radius).add(this.side.scale(Mth.sin(angle) * radius));
    }

    @Override
    public void render(@NotNull VertexConsumer vc, @NotNull Camera camera, float partialTicks) {
        float p = Math.min(1F, (this.age + partialTicks) / this.lifetime);
        // a ponta corre na frente; a cauda sai depois e a alcança
        float head = 1F - (1F - Math.min(1F, p * 1.9F)) * (1F - Math.min(1F, p * 1.9F)), tail = Mth.clamp((p - 0.3F) / 0.7F, 0F, 1F);
        if (head - tail < 0.02F) {
            return;
        }
        Vec3 c = camera.getPosition();
        float ox = (float) (Mth.lerp(partialTicks, this.xo, this.x) - c.x), oy = (float) (Mth.lerp(partialTicks, this.yo, this.y) - c.y),
                oz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - c.z);
        GearLook.Element e = this.look.element;
        int body = this.look.body(), edge = this.look.edge();
        float fade = this.alphaScale * (1F - p * p * p);
        for (int k = 0; k < e.copies; k++) {
            float gap = e.copies == 1 ? 0F : (k - (e.copies - 1) / 2F) * (e.copies > 3 ? 0.24F : 0.3F);
            float thick = 0.62F / (e.copies == 1 ? 1F : e.copies * 0.62F), dim = e == GearLook.Element.GHOST ? 1F - 0.3F * k : 1F;
            Vec3 lastOut = null, lastIn = null;
            float lastU = 0F;
            for (int i = 0; i <= SEGMENTS; i++) {
                float u = i / (float) SEGMENTS, t = Mth.lerp(u, tail, head);
                float a = this.angle(t);
                float off = gap + e.wave * Mth.sin(t * e.waves * Mth.TWO_PI + this.seed + p * 5F)
                        + e.jag * ((i % 2 == 0 ? 0.5F : -0.5F) * (0.5F + 0.5F * hash(i + k * 31)));
                // fina nas duas pontas
                float w = thick * Mth.sqrt(Mth.sin(Mth.PI * (0.06F + 0.9F * u)));
                float r = 2.05F + off * 0.5F;
                Vec3 out = this.point(a, r).add(this.normal.scale(off)), in = this.point(a, r - w).add(this.normal.scale(off * 0.8F - w * 0.55F));
                if (lastOut != null) {
                    this.quad(vc, ox, oy, oz, lastOut, out, in, lastIn, lastU, u, body, edge, fade * dim);
                }
                lastOut = out;
                lastIn = in;
                lastU = u;
            }
        }
    }

    private float hash(int i) {
        float s = Mth.sin(i * 12.9898F + this.seed) * 43758.547F;
        return s - Mth.floor(s);
    }

    /**
     * Os dois lados da fita, da cor clara de fora para a do corpo. Cada face tem uma cor só e o degradê vem em faixas: alguns
     * shaders pintam o triângulo inteiro com a cor de um vértice, e um degradê de verdade viraria um serrilhado de triângulos.
     */
    private void quad(VertexConsumer vc, float ox, float oy, float oz, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float u1, int body, int edge, float alpha) {
        float s0 = this.sprite.getU(u0 * 16F), s1 = this.sprite.getU(u1 * 16F), al = alpha * (0.35F + 0.325F * (u0 + u1));
        for (int band = 0; band < BANDS; band++) {
            float t0 = band / (float) BANDS, t1 = (band + 1F) / BANDS, mix = band / (BANDS - 1F);
            Vec3[] p = {a.lerp(d, t0), b.lerp(c, t0), b.lerp(c, t1), a.lerp(d, t1)};
            float v0 = this.sprite.getV(t0 * 16D), v1 = this.sprite.getV(t1 * 16D);
            float r = Mth.lerp(mix, edge >> 16 & 255, body >> 16 & 255) / 255F, g = Mth.lerp(mix, edge >> 8 & 255, body >> 8 & 255) / 255F,
                    bl = Mth.lerp(mix, edge & 255, body & 255) / 255F;
            for (int k = 0; k < 8; k++) {
                // os dois lados com a mesma diagonal: com shaders aparecem juntos
                int i = k < 4 ? k : 10 - k & 3;
                vc.vertex(ox + (float) p[i].x, oy + (float) p[i].y, oz + (float) p[i].z).uv(i == 0 || i == 3 ? s0 : s1, i < 2 ? v0 : v1)
                        .color(r, g, bl, al).uv2(LightTexture.FULL_BRIGHT).endVertex();
            }
        }
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
