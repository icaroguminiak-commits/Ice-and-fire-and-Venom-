package com.glitchcat.poisondragons.client.render.mutation;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.TabulaModel;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.bond.BondHolder;
import com.glitchcat.poisondragons.bond.DragonBond;
import com.glitchcat.poisondragons.bond.Gesture;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** O que o carinho põe na boca do dragão: a língua, ao lamber, e o presente, a caminho do dono. Vale para todos os dragões. */
public class AffectionLayer extends RenderLayer<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> {
    private static final ResourceLocation TONGUE = PoisonDragons.id("textures/entity/dragon_tongue.png");
    /** Quando a boca abre e o presente cai ({@code AffectionBrain}). */
    private static final float DROP = 24F;

    public AffectionLayer(RenderLayerParent<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> parent) {
        super(parent);
    }

    @Override
    public void render(@NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, @NotNull EntityDragonBase dragon, float limbSwing,
                       float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        DragonBond bond = ((BondHolder) dragon).poisondragons$bondIfPresent();
        DragonBond.Playing p = bond == null ? null : bond.playing;
        if (p == null || dragon.isInvisible() || !(this.getParentModel() instanceof TabulaModel model)) {
            return;
        }
        float t = ageInTicks - p.start;
        boolean gift = !p.item.isEmpty() && (p.gesture == Gesture.CARRY || p.gesture == Gesture.GIFT && t < DROP);
        float w = p.gesture == Gesture.LICK ? p.weight(ageInTicks) : 0F;
        if (!gift && w <= 0.05F) {
            return;
        }
        AdvancedModelBox jaw = model.getCube("Jaw");
        if (jaw == null) {
            return;
        }
        pose.pushPose();
        follow(jaw, pose);
        if (gift) {
            // preso pela ponta do focinho, de través, para aparecer de frente e de lado
            pose.translate(0F, -0.4F / 16F, -7.4F / 16F);
            float size = Mth.clamp(2.0F / Math.max(1F, dragon.getRenderSize()), 0.12F, 0.6F);
            pose.mulPose(Axis.YP.rotationDegrees(40F));
            pose.mulPose(Axis.ZP.rotationDegrees(180F));
            pose.scale(size, size, size);
            Minecraft.getInstance().getItemRenderer().renderStatic(p.item, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                    dragon.level(), dragon.getId());
        } else {
            tongue(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TONGUE)), light, color(dragon), t, w);
        }
        pose.popPose();
    }

    /** Leva a pilha até uma parte do modelo, na pose do quadro. */
    private static void follow(AdvancedModelBox box, PoseStack pose) {
        if (box.getParent() != null) {
            follow(box.getParent(), pose);
        }
        box.translateAndRotate(pose);
    }

    /** Duas partes: sai da boca e a ponta sobe a cada lambida. */
    private static void tongue(PoseStack pose, VertexConsumer vc, int light, int rgb, float t, float w) {
        float stroke = Mth.sin(t * 0.35F);
        float out = w * (0.55F + 0.45F * Mth.clamp(stroke + 0.6F, 0F, 1F));
        pose.scale(1F / 16F, 1F / 16F, 1F / 16F);
        pose.translate(0F, -0.55F, -1.4F);
        pose.mulPose(Axis.XP.rotation(-0.42F * w)); // desfaz a abertura da mandíbula: a língua vai para a frente, e não para o chão
        box(pose, vc, light, rgb, 1.5F, 0.35F, 4.4F);
        pose.translate(0F, 0F, -4.3F);
        pose.mulPose(Axis.XP.rotation(0.15F - 0.75F * stroke));
        pose.mulPose(Axis.YP.rotation(0.16F * Mth.sin(t * 0.5F)));
        box(pose, vc, light, rgb, 1.3F, 0.32F, 3.6F * out);
        pose.translate(0F, 0F, -3.5F * out);
        pose.mulPose(Axis.XP.rotation(-0.5F * stroke));
        box(pose, vc, light, rgb, 0.9F, 0.3F, 1.6F * out);
    }

    /** Caixa centrada em x e y que vai de z = 0 a z = -l. */
    private static void box(PoseStack pose, VertexConsumer vc, int light, int rgb, float w, float h, float l) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float x = w / 2F, y = h / 2F;
        quad(m, n, vc, light, rgb, 0, -1, 0, -x, -y, 0, x, -y, 0, x, -y, -l, -x, -y, -l);
        quad(m, n, vc, light, rgb, 0, 1, 0, -x, y, -l, x, y, -l, x, y, 0, -x, y, 0);
        quad(m, n, vc, light, rgb, -1, 0, 0, -x, -y, 0, -x, -y, -l, -x, y, -l, -x, y, 0);
        quad(m, n, vc, light, rgb, 1, 0, 0, x, -y, -l, x, -y, 0, x, y, 0, x, y, -l);
        quad(m, n, vc, light, rgb, 0, 0, -1, -x, -y, -l, x, -y, -l, x, y, -l, -x, y, -l);
    }

    private static void quad(Matrix4f m, Matrix3f n, VertexConsumer vc, int light, int rgb, float nx, float ny, float nz, float... p) {
        for (int i = 0; i < 4; i++) {
            vc.vertex(m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255)
                    .uv(i == 0 || i == 3 ? 0F : 1F, i < 2 ? 0F : 1F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        }
    }

    private static int color(EntityDragonBase dragon) {
        return switch (dragon.dragonType.getName()) {
            case "ice" -> 0x8FB4F0;
            case "lightning" -> 0xB87AE0;
            case "poison" -> 0x9A4FC0;
            case "sculk" -> 0x2FC4C0;
            case "water" -> 0x6FA0E8;
            case "bacteria" -> 0xFF8CCB;
            case "ghost" -> 0xA6F4FF;
            case "wind" -> 0xE79AB4;
            default -> 0xE8687C;
        };
    }
}
