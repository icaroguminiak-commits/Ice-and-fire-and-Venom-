package com.glitchcat.poisondragons.client.render;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.TabulaModel;
import com.github.alexthe666.iceandfire.client.render.entity.layer.LayerDragonBanner;
import com.github.alexthe666.iceandfire.client.render.entity.layer.LayerDragonRider;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.enums.EnumDragonTextures;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.render.mutation.AffectionLayer;
import com.glitchcat.poisondragons.client.render.mutation.MutationLayer;
import com.glitchcat.poisondragons.client.render.mutation.MutationRig;
import com.glitchcat.poisondragons.client.texture.ProceduralDragonTextures;
import com.glitchcat.poisondragons.item.ItemElementDragonArmor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import com.glitchcat.poisondragons.entity.EntityGhostDragon;
import com.glitchcat.poisondragons.entity.ModDragon;

/**
 * Renderizador dos dragões deste mod: modelo e animações de um dragão do Ice and Fire ({@link GeneticDragonModel}),
 * textura procedural gerada pelo genoma ({@link ProceduralDragonTextures}), mutações e brilhos ({@link MutationLayer}),
 * cavaleiro, estandarte e armaduras.
 */
public class RenderGeneticDragon extends MobRenderer<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> {
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Cabeça, pescoço, corpo e cauda da armadura de aço dracônico de veneno. */

    private final ResourceLocation fallback;
    private final ResourceLocation[] skeletons = new ResourceLocation[5];

    @SuppressWarnings({"unchecked", "rawtypes"})
    public RenderGeneticDragon(EntityRendererProvider.Context context, GeneticDragonModel model) {
        super(context, (AdvancedEntityModel) model.create(), 0.15F);
        ModDragon kind = model.dragon();
        this.fallback = switch (kind.base) {
            case FIRE -> EnumDragonTextures.VARIANT1.FIRESTAGE3TEXTURE;
            case ICE -> EnumDragonTextures.VARIANT1.ICESTAGE3TEXTURE;
            case LIGHTNING -> EnumDragonTextures.VARIANT1.LIGHTNINGSTAGE3TEXTURE;
        };
        for (int stage = 1; stage <= 5; stage++) {
            this.skeletons[stage - 1] = PoisonDragons.id("textures/models/" + kind.id + "dragon/skeleton_" + stage + ".png");
        }
        this.addLayer(new MutationLayer(this));
        this.addLayer(new AffectionLayer(this));
        this.addLayer(new com.glitchcat.poisondragons.client.render.mutation.CollarLayer(this));
        this.addLayer(new LayerDragonRider(this, false));
        this.addLayer(new LayerDragonBanner(this));
        this.addLayer(new ArmorLayer(this, model));
    }

    @Override
    protected void scale(EntityDragonBase dragon, PoseStack pose, float partialTicks) {
        this.shadowRadius = dragon.getRenderSize() / 3.0F;
        float pitch = dragon.prevDragonPitch + (dragon.getDragonPitch() - dragon.prevDragonPitch) * partialTicks;
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.scale(this.shadowRadius, this.shadowRadius, this.shadowRadius);
        if (dragon instanceof EntityGhostDragon) {
            this.shadowRadius = 0.0F; // fantasma não tem sombra
        }
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull EntityDragonBase dragon) {
        if (dragon.isSkeletal()) {
            return this.skeletons[Mth.clamp(dragon.getDragonStage(), 1, 5) - 1];
        }
        DragonRenderState state = DragonRenderState.of(dragon);
        ProceduralDragonTextures.Textures textures = state == null ? null : state.textures(dragon);
        return textures != null ? textures.body : this.fallback;
    }

    /**
     * Armaduras de dragão: as do Ice and Fire, com as texturas do esqueleto que o dragão usa (raio ou fogo), e a de aço
     * dracônico do próprio dragão, com as deste mod. Uma passada por peça.
     */
    private static final class ArmorLayer extends RenderLayer<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> {
        private static final String[] PARTS = {"head", "neck", "body", "tail"};

        private final GeneticDragonModel model;
        /** Texturas do aço dracônico deste dragão, nele mesmo: cabeça, pescoço, corpo, cauda. */
        private final ResourceLocation[] steel = new ResourceLocation[PARTS.length];

        ArmorLayer(RenderLayerParent<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> parent, GeneticDragonModel model) {
            super(parent);
            this.model = model;
            String id = model.dragon().id;
            for (int i = 0; i < PARTS.length; i++) {
                this.steel[i] = PoisonDragons.id("textures/models/" + id + "dragon/armor_" + PARTS[i] + "_" + id + ".png");
            }
        }

        @Override
        public void render(@NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, EntityDragonBase dragon, float limbSwing,
                           float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            if (dragon.isSkeletal()) {
                return;
            }
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack stack = dragon.getItemBySlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ResourceLocation tex = stack.getItem() instanceof ItemElementDragonArmor own && own.dragon == this.model.dragon() ? this.steel[own.dragonSlot] : null;
                if (tex == null) {
                    EnumDragonTextures.Armor armor = EnumDragonTextures.Armor.getArmorForDragon(dragon, slot);
                    if (armor == EnumDragonTextures.Armor.EMPTY) {
                        continue;
                    }
                    tex = switch (this.model.dragon().base) {
                        case FIRE -> armor.FIRETEXTURE;
                        case ICE -> armor.ICETEXTURE;
                        case LIGHTNING -> armor.LIGHTNINGTEXTURE;
                    };
                }
                if (this.getParentModel() instanceof TabulaModel tabula && MutationRig.cover(tabula, pose, buffers, tex, light)) {
                    continue;
                }
                VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(tex));
                this.getParentModel().renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            }
        }
    }
}
