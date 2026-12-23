package com.glitchcat.poisondragons.block;

import com.github.alexthe666.iceandfire.block.IDragonProof;
import com.glitchcat.poisondragons.entity.DragonVariant;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Bloco de escamas de um dragão deste mod ({@code dragonscale_<variante>}): mesmas propriedades do
 * {@code BlockDragonScales} do Ice and Fire (dureza 30, resistência 500, picareta) e {@link IDragonProof} (o sopro
 * dos dragões não o destrói). Sem propriedades de blockstate.
 */
public class BlockVariantScales extends Block implements IDragonProof {
    public final DragonVariant variant;

    public BlockVariantScales(DragonVariant variant) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).dynamicShape()
                .strength(30.0F, 500.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
        this.variant = variant;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable BlockGetter level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(this.variant.translationKey()).withStyle(this.variant.color()));
    }
}
