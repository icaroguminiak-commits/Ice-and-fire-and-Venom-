package com.glitchcat.poisondragons.client.gear;

import com.glitchcat.poisondragons.PoisonDragons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterial;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.geometry.UnbakedGeometryHelper;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SÓ CLIENTE. O acabamento no ícone das armaduras deste mod. O jogo pede um modelo pronto para cada par de peça e material; aqui
 * a camada é montada na hora, então vale para qualquer material, inclusive os do Additional Trims e de outros mods: usa o
 * desenho do material se ele existir e, se não, o desenho neutro pintado com a cor do material.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TrimmedIcons {
    private TrimmedIcons() {
    }

    @SubscribeEvent
    public static void onBake(ModelEvent.ModifyBakingResult event) {
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (item instanceof ArmorItem armor && id.getNamespace().equals(PoisonDragons.MOD_ID)) {
                event.getModels().computeIfPresent(new ModelResourceLocation(id, "inventory"), (k, model) -> new Icon(model, armor.getType().getName()));
            }
        }
    }

    private static final class Icon extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides;

        Icon(BakedModel original, String piece) {
            super(original);
            this.overrides = new Overrides(original, piece);
        }

        @Override
        public @NotNull ItemOverrides getOverrides() {
            return this.overrides;
        }
    }

    private static final class Overrides extends ItemOverrides {
        private final BakedModel plain;
        private final String piece;
        private final Map<TrimMaterial, BakedModel> made = new HashMap<>();

        Overrides(BakedModel plain, String piece) {
            this.plain = plain;
            this.piece = piece;
        }

        @Override
        public BakedModel resolve(@NotNull BakedModel model, @NotNull ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            BakedModel base = this.plain.getOverrides().resolve(this.plain, stack, level, entity, seed);
            ClientLevel world = level != null ? level : Minecraft.getInstance().level;
            if (world == null || base == null || !stack.hasTag()) {
                return base;
            }
            ArmorTrim trim = ArmorTrim.getTrim(world.registryAccess(), stack).orElse(null);
            return trim == null ? base : this.made.computeIfAbsent(trim.material().value(), m -> new Trimmed(base, layer(this.piece, m)));
        }
    }

    private static List<BakedQuad> layer(String piece, TrimMaterial material) {
        TextureAtlas atlas = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);
        String base = "trims/items/" + piece + "_trim";
        TextureAtlasSprite sprite = atlas.getSprite(new ResourceLocation(base + "_" + material.assetName()));
        int tint = -1;
        if (sprite.contents().name().getPath().equals("missingno")) {
            sprite = atlas.getSprite(PoisonDragons.id("item/" + piece + "_trim_neutral"));
            TextColor color = material.description().getStyle().getColor();
            tint = color == null ? 0xFFFFFF : color.getValue();
        }
        TextureAtlasSprite found = sprite;
        List<BakedQuad> quads = UnbakedGeometryHelper.bakeElements(UnbakedGeometryHelper.createUnbakedItemElements(0, found.contents()), m -> found,
                BlockModelRotation.X0_Y0, PoisonDragons.id("trim"));
        List<BakedQuad> out = new ArrayList<>(quads.size());
        for (BakedQuad q : quads) {
            int[] v = q.getVertices().clone();
            for (int k = 0; k < 4; k++) {
                int at = k * 8;
                // um fio à frente do ícone, para não brigar com ele, e a cor do material (ABGR)
                float z = Float.intBitsToFloat(v[at + 2]);
                v[at + 2] = Float.floatToRawIntBits(0.5F + (z - 0.5F) * 1.03F);
                if (tint != -1) {
                    v[at + 3] = 0xFF000000 | (tint & 255) << 16 | tint & 0xFF00 | tint >> 16 & 255;
                }
            }
            out.add(new BakedQuad(v, -1, q.getDirection(), q.getSprite(), q.isShade()));
        }
        return out;
    }

    private static final class Trimmed extends BakedModelWrapper<BakedModel> {
        private final List<BakedQuad> quads;

        Trimmed(BakedModel base, List<BakedQuad> layer) {
            super(base);
            this.quads = new ArrayList<>(base.getQuads(null, null, RandomSource.create(42L), ModelData.EMPTY, null));
            this.quads.addAll(layer);
        }

        @Override
        public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand) {
            return side == null ? this.quads : List.of();
        }

        @Override
        public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand, @NotNull ModelData data, @Nullable RenderType type) {
            return this.getQuads(state, side, rand);
        }

        @Override
        public @NotNull BakedModel applyTransform(@NotNull ItemDisplayContext context, @NotNull com.mojang.blaze3d.vertex.PoseStack pose, boolean left) {
            super.applyTransform(context, pose, left);
            return this;
        }

        @Override
        public @NotNull List<BakedModel> getRenderPasses(@NotNull ItemStack stack, boolean fabulous) {
            return List.of(this);
        }
    }
}
