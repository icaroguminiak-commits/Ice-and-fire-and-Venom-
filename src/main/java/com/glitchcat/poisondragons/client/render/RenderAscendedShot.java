package com.glitchcat.poisondragons.client.render;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.transcend.AscendedLook;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.transcend.EntityAscendedShot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;


/**
 * O ataque carregado das formas transcendidas: um cubo cheio com a textura da forma e cascas translúcidas girando em volta,
 * no estilo do tiro de ectoplasma. A nuvem da tempestade é um monte de blocos achatados; a esfera de Ether, um cubo negro
 * que incha e murcha com aros se fechando; o redemoinho, aros que afunilam; o tornado, uma coluna de aros que abre para cima; e o Cero, um feixe quadrado.
 */
public class RenderAscendedShot extends EntityRenderer<EntityAscendedShot> {
    /** Por {@link AscendedLook#index()}, feitas na primeira vez que cada coloração aparece. */
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[AscendedLook.count()];
    private static final RenderType[] SOLID = new RenderType[TEXTURES.length], SHELL = new RenderType[TEXTURES.length];

    private static ResourceLocation texture(AscendedLook look) {
        int i = look.index();
        if (TEXTURES[i] == null) {
            TEXTURES[i] = RecoloredTexture.of(look, "textures/entity/ascended_shot/");
            SOLID[i] = RenderType.entityCutoutNoCull(TEXTURES[i]);
            SHELL[i] = RenderType.entityTranslucentEmissive(TEXTURES[i]);
        }
        return TEXTURES[i];
    }

    private static RenderType solid(EntityAscendedShot shot) {
        texture(shot.look());
        return SOLID[shot.look().index()];
    }

    private static RenderType shell(EntityAscendedShot shot) {
        texture(shot.look());
        return SHELL[shot.look().index()];
    }

    public RenderAscendedShot(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(@NotNull EntityAscendedShot shot, float yaw, float partialTicks, @NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light) {
        Ascension form = shot.form();
        float age = shot.tickCount + partialTicks;
        pose.pushPose();
        pose.translate(0F, shot.getBbHeight() / 2F, 0F);
        if (shot.isBeam()) {
            beam(shot, pose, buffers, age);
        } else if (form == Ascension.STORM) {
            cloud(shot, pose, buffers, age, shot.holding() ? Math.min(1F, 0.4F + shot.progress(partialTicks) * 8F) : 0.4F);
        } else if (form == Ascension.TORNADO && shot.holding()) {
            tornado(shot, pose, buffers, age, shot.progress(partialTicks));
        } else if (form == Ascension.VOID && shot.holding()) {
            pool(shot, pose, buffers, age, shot.progress(partialTicks), light);
        } else if (form != Ascension.PERMAFROST) { // os espinhos do Permafrost são blocos e partículas
            float in = shot.progress(partialTicks);
            float size = 0.55F * (1F + 0.06F * Mth.sin(age * 0.8F));
            if (form == Ascension.ETHER && in > 0F) {
                // a esfera negra engole até o fim e então some num ponto
                size *= in < 0.85F ? 1F + in * 2.6F : Mth.lerp((in - 0.85F) / 0.15F, 3.2F, 0.1F);
            } else if (form == Ascension.ABYSSAL && in > 0F) {
                size *= 1.4F;
            }
            cube(pose, buffers.getBuffer(solid(shot)), size, age * 9F, age * 6F, 1F, 1F, 1F, 1F, LightTexture.FULL_BRIGHT);
            VertexConsumer shell = buffers.getBuffer(shell(shot));
            int color = shot.look().color;
            float r = form == Ascension.VOID ? 0.08F : (color >> 16 & 255) / 255F, g = (color >> 8 & 255) / 255F, b = (color & 255) / 255F;
            cube(pose, shell, size * 1.3F, -age * 7F, age * 10F, r, g, b, 0.45F, LightTexture.FULL_BRIGHT);
            cube(pose, shell, size * 1.6F, age * 5F, -age * 8F, r, g, b, 0.25F, LightTexture.FULL_BRIGHT);
            float reach = (float) EntityAscendedShot.radius(form);
            if (in > 0F && form == Ascension.ETHER) {
                rings(pose, shell, reach * (1F - in) + size, age, r, g, b, 0.6F * Math.min(1F, in * 5F));
            } else if (in > 0F && form == Ascension.ABYSSAL) {
                funnel(pose, shell, reach, age, r, g, b, Math.min(1F, in * 8F) * Math.min(1F, (1F - in) * 6F));
            }
        }
        pose.popPose();
        super.render(shot, yaw, partialTicks, pose, buffers, light);
    }

    /** A poça de vazio: um disco negro de borda viva e os tentáculos que saem dela, subindo no começo e afundando no fim. */
    private static void pool(EntityAscendedShot shot, PoseStack pose, MultiBufferSource buffers, float age, float in, int light) {
        VertexConsumer vc = buffers.getBuffer(solid(shot));
        float show = Math.min(1F, in * 8F) * Math.min(1F, (1F - in) * 9F);
        float reach = (float) EntityAscendedShot.radius(Ascension.VOID);
        pose.translate(0F, -shot.getBbHeight() / 2F + 0.03F, 0F);
        PoseStack.Pose last = pose.last();
        int sides = 56;
        for (int i = 0; i < sides; i++) {
            float a0 = i * Mth.TWO_PI / sides, a1 = (i + 1) * Mth.TWO_PI / sides;
            float r0 = reach * show * (0.88F + 0.07F * Mth.sin(a0 * 5F + age * 0.09F) + 0.05F * Mth.sin(a0 * 9F - age * 0.13F));
            float r1 = reach * show * (0.88F + 0.07F * Mth.sin(a1 * 5F + age * 0.09F) + 0.05F * Mth.sin(a1 * 9F - age * 0.13F));
            vertex(last, vc, 0F, 0.02F, 0F, 0.5F, 0.5F, 0.35F, 0.35F, 0.4F, 1F, light);
            vertex(last, vc, 0F, 0.02F, 0F, 0.5F, 0.5F, 0.35F, 0.35F, 0.4F, 1F, light);
            vertex(last, vc, Mth.cos(a1) * r1, 0F, Mth.sin(a1) * r1, 1F, 0F, 0.35F, 0.35F, 0.4F, 1F, light);
            vertex(last, vc, Mth.cos(a0) * r0, 0F, Mth.sin(a0) * r0, 0F, 0F, 0.35F, 0.35F, 0.4F, 1F, light);
        }
        for (int k = 0; k < 14; k++) {
            float a = k * 2.399F, r = reach * (0.18F + 0.66F * Mth.sqrt((k + 0.5F) / 14F));
            // cada um sobe no seu tempo
            float rise = Mth.clamp(show * 1.6F - (k % 5) * 0.12F, 0F, 1F);
            if (rise <= 0F) {
                continue;
            }
            pose.pushPose();
            pose.translate(Mth.cos(a) * r, 0F, Mth.sin(a) * r);
            pose.mulPose(Axis.YP.rotationDegrees(k * 53F));
            VoidShapes.tendril(pose, vc, 9, 0.24F - 0.05F * (k % 3) / 2F, (0.52F + 0.09F * (k % 4)) * rise, age * 0.16F + k * 1.3F, 15F + 4F * (k % 3), false, light);
            pose.popPose();
        }
    }

    /** Nuvem de blocos achatados, como as do céu do jogo, em volta de um miolo claro. */
    private static void cloud(EntityAscendedShot shot, PoseStack pose, MultiBufferSource buffers, float age, float grow) {
        VertexConsumer vc = buffers.getBuffer(solid(shot));
        // clarão de vez em quando, por dentro
        boolean flash = (shot.tickCount / 2 * 7919 & 15) < 2;
        int light = flash ? LightTexture.FULL_BRIGHT : LightTexture.pack(6, 12);
        for (int i = 0; i < 9; i++) {
            float a = i * 2.4F + age * 0.02F * ((i & 1) == 0 ? 1F : -1F);
            float r = (i == 0 ? 0F : 0.7F + (i * 37 % 10) * 0.11F) * grow;
            float half = (0.95F - i * 0.05F) * grow;
            pose.pushPose();
            pose.translate(Mth.cos(a) * r * 1.5F, ((i * 53 % 7) - 3) * 0.09F * grow, Mth.sin(a) * r * 1.5F);
            pose.scale(1F, 0.5F, 1F);
            float tone = flash ? 1F : 0.62F + (i * 29 % 5) * 0.07F;
            box(pose, vc, half, tone, tone, Math.min(1F, tone * 1.08F), 1F, light);
            pose.popPose();
        }
    }

    /** Cero: miolo branco, casca vermelha e uma borda escura, afinando até sumir. */
    private static void beam(EntityAscendedShot shot, PoseStack pose, MultiBufferSource buffers, float age) {
        Vector3f reach = shot.beamReach();
        float length = reach.length();
        if (length < 0.1F) {
            return;
        }
        float t = age / EntityAscendedShot.BEAM_TICKS;
        float width = (t < 0.15F ? t / 0.15F : 1F - (t - 0.15F) / 0.85F) * (1F + 0.12F * Mth.sin(age * 2.6F));
        if (width <= 0F) {
            return;
        }
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(reach.x, reach.z)));
        pose.mulPose(Axis.XP.rotation((float) -Mth.atan2(reach.y, Mth.sqrt(reach.x * reach.x + reach.z * reach.z))));
        VertexConsumer solid = buffers.getBuffer(solid(shot));
        VertexConsumer shell = buffers.getBuffer(shell(shot));
        float scroll = -age * 0.4F;
        int red = shot.look().map(0xFF1F38), black = shot.look().map(0x29050F);
        prism(pose, solid, width * 0.42F, length, age * 0.5F, scroll, 1F, 0.96F, 0.96F, 1F);
        prism(pose, shell, width * 0.75F, length, -age * 0.35F, scroll * 1.4F, (red >> 16 & 255) / 255F, (red >> 8 & 255) / 255F, (red & 255) / 255F, 0.7F);
        prism(pose, shell, width * 1.05F, length, age * 0.25F, scroll * 0.7F, (black >> 16 & 255) / 255F, (black >> 8 & 255) / 255F, (black & 255) / 255F, 0.45F);
        // bola na boca
        cube(pose, shell, width * 1.25F, age * 20F, age * 14F, (red >> 16 & 255) / 255F, (red >> 8 & 255) / 255F, (red & 255) / 255F, 0.7F, LightTexture.FULL_BRIGHT);
    }

    /** Prisma quadrado ao longo de +Z. */
    private static void prism(PoseStack pose, VertexConsumer vc, float half, float length, float spin, float scroll, float r, float g, float b, float a) {
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotation(spin));
        float v1 = length * 0.5F;
        for (int f = 0; f < 4; f++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(f * 90F));
            PoseStack.Pose last = pose.last();
            vertex(last, vc, -half, half, 0F, 0F, scroll, r, g, b, a, LightTexture.FULL_BRIGHT);
            vertex(last, vc, half, half, 0F, 1F, scroll, r, g, b, a, LightTexture.FULL_BRIGHT);
            vertex(last, vc, half, half, length, 1F, scroll + v1, r, g, b, a, LightTexture.FULL_BRIGHT);
            vertex(last, vc, -half, half, length, 0F, scroll + v1, r, g, b, a, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void cube(PoseStack pose, VertexConsumer vc, float half, float spinY, float spinX, float r, float g, float b, float a, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(spinY));
        pose.mulPose(Axis.XP.rotationDegrees(45F + spinX));
        box(pose, vc, half, r, g, b, a, light);
        pose.popPose();
    }

    private static void box(PoseStack pose, VertexConsumer vc, float half, float r, float g, float b, float a, int light) {
        for (int f = 0; f < 6; f++) {
            pose.pushPose();
            pose.mulPose(f < 4 ? Axis.YP.rotationDegrees(f * 90F) : Axis.XP.rotationDegrees(f == 4 ? 90F : -90F));
            pose.translate(0F, 0F, half);
            quad(pose, vc, half, half, r, g, b, a, light);
            pose.popPose();
        }
    }

    /** Três aros inclinados. */
    private static void rings(PoseStack pose, VertexConsumer vc, float radius, float age, float r, float g, float b, float alpha) {
        for (int k = 0; k < 3; k++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(k * 60F + age * 6F));
            pose.mulPose(Axis.XP.rotationDegrees(35F + k * 55F));
            ring(pose, vc, radius, 0.09F, r, g, b, alpha);
            pose.popPose();
        }
    }

    /** O tornado: aros translúcidos que abrem para cima, cada um num compasso, com a coluna entortando devagar. */
    private static void tornado(EntityAscendedShot shot, PoseStack pose, MultiBufferSource buffers, float age, float in) {
        VertexConsumer vc = buffers.getBuffer(shell(shot));
        float show = Math.min(1F, in * 9F) * Math.min(1F, (1F - in) * 9F);
        int rows = 13;
        float reach = (float) EntityAscendedShot.radius(Ascension.TORNADO) * 0.62F;
        float base = -shot.getBbHeight() / 2F;
        for (int k = 0; k < rows; k++) {
            float up = (k + 0.5F) / rows;
            float bend = up * 0.9F;
            pose.pushPose();
            pose.translate(Mth.sin(age * 0.07F + up * 3.2F) * bend, base + up * (float) EntityAscendedShot.FUNNEL * show, Mth.cos(age * 0.06F + up * 2.7F) * bend);
            pose.mulPose(Axis.ZP.rotationDegrees(6F * Mth.sin(age * 0.09F + k)));
            pose.mulPose(Axis.YP.rotationDegrees(age * (30F - 18F * up) + k * 53F));
            float tone = 0.78F + 0.22F * (k % 3) / 2F;
            float radius = (0.45F + reach * (float) Math.pow(up, 1.4D)) * show;
            float tall = 0.42F + 0.3F * up;
            ring(pose, vc, radius, tall, tone * 0.94F, tone * 0.98F, tone, 0.42F * show);
            ring(pose, vc, radius * 0.72F, tall * 0.7F, 1F, 1F, 1F, 0.3F * show);
            pose.popPose();
        }
    }

    /** Aros deitados, menores embaixo, girando mais depressa quanto menores. */
    private static void funnel(PoseStack pose, VertexConsumer vc, float reach, float age, float r, float g, float b, float alpha) {
        for (int k = 0; k < 6; k++) {
            float t = (k + 1) / 6F;
            float slide = (age * 0.04F + t) % 1F;
            pose.pushPose();
            pose.translate(0F, -1.6F + slide * 3.2F, 0F);
            pose.mulPose(Axis.YP.rotationDegrees(age * (22F - 14F * slide) + k * 40F));
            ring(pose, vc, reach * (0.15F + 0.75F * slide), 0.16F + 0.14F * slide, r, g, b, alpha * 0.55F * (1F - slide * 0.6F));
            pose.popPose();
        }
    }

    private static void ring(PoseStack pose, VertexConsumer vc, float radius, float thick, float r, float g, float b, float alpha) {
        int sides = 14;
        float half = radius * (float) Math.tan(Math.PI / sides);
        for (int i = 0; i < sides; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 360F / sides));
            pose.translate(0F, 0F, radius);
            quad(pose, vc, half, thick, r, g, b, alpha, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }

    private static void quad(PoseStack pose, VertexConsumer vc, float x, float y, float r, float g, float b, float a, int light) {
        PoseStack.Pose last = pose.last();
        vertex(last, vc, -x, -y, 0F, 0F, 1F, r, g, b, a, light);
        vertex(last, vc, x, -y, 0F, 1F, 1F, r, g, b, a, light);
        vertex(last, vc, x, y, 0F, 1F, 0F, r, g, b, a, light);
        vertex(last, vc, -x, y, 0F, 0F, 0F, r, g, b, a, light);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float z, float u, float v, float r, float g, float b, float a, int light) {
        vc.vertex(pose.pose(), x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(pose.normal(), 0F, 1F, 0F).endVertex();
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull EntityAscendedShot shot) {
        return texture(shot.look());
    }
}
