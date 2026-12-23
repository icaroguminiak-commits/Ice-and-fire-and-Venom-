package com.glitchcat.poisondragons.client.gear;

import com.glitchcat.poisondragons.client.PDClientConfig;
import com.glitchcat.poisondragons.client.compat.ShaderCompat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * SÓ CLIENTE. As espadas elementais vivas na mão e no inventário: a espada se mexe no jeito do elemento dela e, em volta da
 * lâmina, corre a aura dele (chamas, raios, um fio de água, tentáculos do vazio...). Vale para as de osso, de aço dracônico e
 * da Liga, deste mod e do Ice and Fire. As folhas de quadros são feitas por {@code tools/auras.py}.
 */
public final class SwordAura {
    /** Quadros por folha, tempo de cada um e o quanto a folha passa da borda do item, em itens. */
    private static final int FRAMES = 16;
    private static final long FRAME_MILLIS = 70L;
    private static final float MARGIN = 4F / 32F;
    /** A lâmina tem um pixel de espessura; a aura fica logo à frente dela. */
    private static final float FRONT = 0.5F + 0.55F / 16F;
    private static final Vector3f AT = new Vector3f(), FACE = new Vector3f();

    private SwordAura() {
    }

    @Nullable
    private static GearLook look(ItemStack stack, ItemDisplayContext context) {
        boolean shown = context == ItemDisplayContext.GUI || context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        return shown && stack.getItem() instanceof SwordItem && PDClientConfig.SWORD_AURA.get() ? GearLook.of(stack.getItem()) : null;
    }

    /** Antes de desenhar: o movimento da espada. O {@code pose} já está no espaço do modelo (0 a 1). */
    public static void move(ItemStack stack, ItemDisplayContext context, PoseStack pose) {
        GearLook look = look(stack, context);
        if (look == null) {
            return;
        }
        float t = (Util.getMillis() % 600_000L) / 1000F;
        float lift = 0F, side = 0F, roll = 0F, grow = 0F;
        switch (look.element) {
            case FIRE -> {
                lift = 0.012F * Mth.sin(t * 9F) + 0.008F * Mth.sin(t * 23F);
                roll = 1.2F * Mth.sin(t * 7F);
                grow = 0.015F * Mth.sin(t * 11F);
            }
            case ICE -> {
                lift = 0.02F * Mth.sin(t * 1.3F);
                roll = 1.5F * Mth.sin(t * 0.9F);
            }
            case LIGHTNING -> {
                // parada, e de repente um tremor
                float burst = Math.max(0F, Mth.sin(t * 2.1F) * Mth.sin(t * 3.7F) - 0.35F) * 1.5F;
                lift = 0.03F * burst * Mth.sin(t * 71F);
                side = 0.03F * burst * Mth.sin(t * 83F);
                roll = 3F * burst * Mth.sin(t * 61F);
            }
            case POISON -> {
                roll = 2.6F * Mth.sin(t * 1.7F);
                grow = 0.012F * Mth.sin(t * 3.4F);
            }
            case SCULK -> grow = 0.07F * beat(t / 1.12F);
            case WATER -> {
                lift = 0.022F * Mth.sin(t * 2.2F);
                side = 0.018F * Mth.cos(t * 2.2F);
                roll = 3F * Mth.sin(t * 1.6F);
            }
            case BACTERIA -> {
                grow = 0.03F * Mth.sin(t * 3.1F) + 0.015F * Mth.sin(t * 7.3F);
                roll = 1.2F * Mth.sin(t * 2.3F);
            }
            case GHOST -> {
                lift = 0.045F * Mth.sin(t * 1.5F);
                side = 0.012F * Mth.sin(t * 0.8F);
                roll = 2.2F * Mth.sin(t * 1.1F);
            }
            case WIND -> {
                lift = 0.03F * Mth.sin(t * 2.6F);
                roll = 4.2F * Mth.sin(t * 2F) * (0.6F + 0.4F * Mth.sin(t * 0.7F));
            }
            case END -> {
                lift = 0.035F * Mth.sin(t * 1.8F);
                roll = 3F * Mth.sin(t * 0.9F);
                grow = 0.02F * Mth.sin(t * 1.8F + 1F);
            }
        }
        boolean slot = context == ItemDisplayContext.GUI;
        // na mão, ela gira presa pelo cabo e bem menos: não pode atrapalhar a mira
        float k = slot ? 1F : context.firstPerson() ? 0.4F : 0.6F, x = slot ? 0.5F : 0.2F;
        pose.translate(side * k, lift * k, 0F);
        pose.translate(x, x, 0.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(roll * k));
        float s = 1F + grow * k;
        pose.scale(s, s, s);
        pose.translate(-x, -x, -0.5F);
    }

    /** Duas batidas e uma pausa. */
    private static float beat(float t) {
        float f = t - Mth.floor(t), a = (f - 0.12F) * 11F, b = (f - 0.40F) * 11F;
        return (float) (Math.exp(-a * a) + 0.7D * Math.exp(-b * b));
    }

    /** Por cima da espada já desenhada, no mesmo espaço dela. */
    public static void draw(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers) {
        GearLook look = look(stack, context);
        if (look == null || ShaderCompat.shadowPass()) {
            return;
        }
        PoseStack.Pose p = pose.last();
        // uma folha só, do lado de quem vê: duas somariam em volta da lâmina
        float z = FRONT;
        if (context != ItemDisplayContext.GUI) {
            p.pose().transformPosition(0.5F, 0.5F, 0.5F, AT);
            p.pose().transformDirection(0F, 0F, 1F, FACE);
            if (FACE.dot(AT) > 0F) {
                z = 1F - FRONT;
            }
        }
        int frame = (int) (Util.getMillis() / FRAME_MILLIS % FRAMES);
        float v0 = frame / (float) FRAMES, v1 = (frame + 1) / (float) FRAMES;
        VertexConsumer vc = buffers.getBuffer(GearRenderTypes.aura(look, ShaderCompat.shadersOn()));
        float a = -MARGIN, b = 1F + MARGIN, side = z > 0.5F ? 1F : -1F;
        vertex(vc, p, a, a, z, 0F, v1, side);
        vertex(vc, p, b, a, z, 1F, v1, side);
        vertex(vc, p, b, b, z, 1F, v0, side);
        vertex(vc, p, a, b, z, 0F, v0, side);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose p, float x, float y, float z, float u, float v, float side) {
        vc.vertex(p.pose(), x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(p.normal(), 0F, 0F, side).endVertex();
    }
}
