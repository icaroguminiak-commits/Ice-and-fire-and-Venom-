package com.glitchcat.poisondragons.client.render;

import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.PlayerModel;
import com.mojang.authlib.GameProfile;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.transcend.EntityVoidShade;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/**
 * A sombra. A de um jogador é uma cópia dele feita de escuridão: o mesmo corpo, com a skin que ele usava, tão escurecida que
 * só se distinguem os contornos dela, desfazendo-se em fiapos nos pés e nos ombros. As outras são um vulto negro de dois
 * chifres curvos, olhos brancos acesos e, no lugar das pernas, tentáculos que afinam.
 */
public class RenderVoidShade extends EntityRenderer<EntityVoidShade> {
    private static final ResourceLocation TEXTURE = PoisonDragons.id("textures/entity/ascended_shot/void.png");
    private static final RenderType BODY = RenderType.entityCutoutNoCull(TEXTURE);
    private static final ResourceLocation WHITE = new ResourceLocation("textures/misc/white.png");
    private static final RenderType GLOW = RenderType.entityTranslucentEmissive(WHITE);

    private final PlayerModel<EntityVoidShade> wide, slim;

    public RenderVoidShade(EntityRendererProvider.Context context) {
        super(context);
        this.wide = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false);
        this.slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    /** O jogador que morreu, em sombra. */
    private void copy(EntityVoidShade shade, GameProfile who, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        ShadeSkin skin = ShadeSkin.of(shade, who);
        PlayerModel<EntityVoidShade> model = skin.slim ? this.slim : this.wide;
        float age = shade.tickCount + partialTicks, t = age + shade.getId() * 7F;
        float in = Mth.clamp(age / 24F, 0F, 1F);
        in = in * in * (3F - 2F * in);
        model.setAllVisible(true);
        model.hat.visible = shade.shows(PlayerModelPart.HAT);
        model.jacket.visible = shade.shows(PlayerModelPart.JACKET);
        model.leftSleeve.visible = shade.shows(PlayerModelPart.LEFT_SLEEVE);
        model.rightSleeve.visible = shade.shows(PlayerModelPart.RIGHT_SLEEVE);
        model.leftPants.visible = shade.shows(PlayerModelPart.LEFT_PANTS_LEG);
        model.rightPants.visible = shade.shows(PlayerModelPart.RIGHT_PANTS_LEG);
        model.young = model.crouching = model.riding = false;
        model.attackTime = 0F;
        model.setupAnim(shade, 0F, 0F, t, 0F, 0F);
        // flutua: braços à frente quando avança, pernas soltas para trás, cabeça caída
        float rush = Mth.clamp((float) shade.getDeltaMovement().length() * 6F, 0F, 1F);
        float sway = Mth.sin(t * 0.08F);
        model.head.xRot = 0.22F - 0.3F * rush + 0.05F * sway;
        model.head.zRot = 0.06F * Mth.sin(t * 0.05F);
        model.rightArm.xRot = -0.12F - 1.25F * rush + 0.08F * sway;
        model.leftArm.xRot = -0.12F - 1.05F * rush - 0.08F * sway;
        model.rightArm.zRot = 0.14F + 0.05F * sway;
        model.leftArm.zRot = -0.14F + 0.05F * sway;
        model.rightLeg.xRot = 0.12F + 0.5F * rush + 0.1F * sway;
        model.leftLeg.xRot = 0.2F + 0.65F * rush - 0.1F * sway;
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);

        pose.pushPose();
        float s = shade.size() * 1.6F / 1.8F * 0.9375F;
        pose.translate(0F, (0.24F + 0.06F * Mth.sin(t * 0.09F)) * in, 0F);
        pose.scale(s, s * (0.25F + 0.75F * in), s);
        pose.mulPose(Axis.YP.rotationDegrees(180F - Mth.rotLerp(partialTicks, shade.yRotO, shade.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(-14F * rush));
        // os fiapos: subindo dos ombros e das costas, e descendo dos pés
        VertexConsumer wisps = buffers.getBuffer(BODY);
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6F + 0.4F;
            pose.pushPose();
            pose.translate(Mth.cos(a) * 0.3F, 1.36F - (k % 2) * 0.16F, 0.05F + Mth.sin(a) * 0.09F);
            VoidShapes.tendril(pose, wisps, 5, 0.036F, 0.12F, t * 0.12F + k * 1.7F, 15F, false, light);
            pose.popPose();
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 2; k++) {
                pose.pushPose();
                pose.translate(side * 0.13F + (k - 0.5F) * 0.09F, 0.06F, 0.06F + 0.3F * rush);
                VoidShapes.tendril(pose, wisps, 5, 0.055F, 0.1F, t * 0.14F + k * 2.1F + side, 14F, true, light);
                pose.popPose();
            }
        }
        pose.scale(-1F, -1F, 1F);
        pose.translate(0F, -1.501F, 0F);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(skin.shadow())), light, OverlayTexture.NO_OVERLAY,
                1F, 1F, 1F, 0.94F);
        pose.popPose();
        super.render(shade, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public void render(@NotNull EntityVoidShade shade, float yaw, float partialTicks, @NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light) {
        GameProfile who = shade.likeness();
        if (who != null) {
            this.copy(shade, who, yaw, partialTicks, pose, buffers, light);
            return;
        }
        float age = shade.tickCount + partialTicks + shade.getId() * 7F;
        float in = Mth.clamp((shade.tickCount + partialTicks) / 12F, 0F, 1F);
        float s = shade.size() * (0.4F + 0.6F * in);
        VertexConsumer vc = buffers.getBuffer(BODY);
        pose.pushPose();
        pose.scale(s, s, s);
        pose.translate(0F, 0.95F + 0.07F * Mth.sin(age * 0.09F), 0F);
        pose.mulPose(Axis.YP.rotationDegrees(180F - Mth.rotLerp(partialTicks, shade.yRotO, shade.getYRot())));
        // tronco que afina para baixo e se desfaz em cinco tentáculos
        VoidShapes.limb(pose, vc, 0.27F, 0.17F, -0.5F, light);
        for (int k = 0; k < 5; k++) {
            float a = k * Mth.TWO_PI / 5F;
            pose.pushPose();
            pose.translate(Mth.cos(a) * 0.12F, -0.42F, Mth.sin(a) * 0.12F);
            VoidShapes.tendril(pose, vc, 5, 0.085F, 0.17F, age * 0.13F + k * 1.4F, 13F, true, light);
            pose.popPose();
        }
        // cabeça e os dois chifres, abrindo e fechando em cima
        pose.translate(0F, 0.24F, 0F);
        VoidShapes.block(pose, vc, 0.25F, 0.25F, 0.23F, 0F, light);
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 0.15F, 0.2F, 0F);
            pose.mulPose(Axis.ZP.rotationDegrees(-side * 34F));
            float w = 0.085F;
            for (int k = 0; k < 4; k++) {
                VoidShapes.limb(pose, vc, w, w * 0.72F, 0.16F, light);
                w *= 0.72F;
                pose.translate(0F, 0.15F, 0F);
                pose.mulPose(Axis.ZP.rotationDegrees(side * 21F));
            }
            pose.popPose();
        }
        VertexConsumer eyes = buffers.getBuffer(GLOW);
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 0.115F, 0.0F, -0.235F);
            VoidShapes.block(pose, eyes, 0.052F, 0.085F, 0.012F, 1F, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        pose.popPose();
        super.render(shade, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull EntityVoidShade shade) {
        return TEXTURE;
    }
}
