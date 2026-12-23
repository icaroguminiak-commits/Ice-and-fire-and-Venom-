package com.glitchcat.poisondragons.item;

import com.glitchcat.poisondragons.entity.EntityVariantEgg;
import com.glitchcat.poisondragons.entity.DragonVariant;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ovo de um dragão deste mod ({@code dragonegg_<variante>}), como o {@code ItemDragonEgg} do Ice and Fire: clicar num
 * bloco coloca um {@link EntityVariantEgg} na face clicada, com a variante, o dono, o nome personalizado e o
 * genoma guardado no NBT do item (ovos de cruzamento). Quando o ovo é quebrado, o agente de entidades grava o genoma de
 * volta no item, então um ovo de cruzamento pode ser recolhido e recolocado sem perder a genética.
 */
public class ItemVariantEgg extends Item {
    public final DragonVariant variant;

    public ItemVariantEgg(DragonVariant variant) {
        super(new Item.Properties().stacksTo(1));
        this.variant = variant;
    }

    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos offset = context.getClickedPos().relative(context.getClickedFace());
        if (!level.isClientSide) {
            EntityVariantEgg egg = this.variant.eggEntity().create(level);
            if (egg == null) {
                return InteractionResult.FAIL;
            }
            egg.setVariant(this.variant);
            egg.moveTo(offset.getX() + 0.5D, offset.getY(), offset.getZ() + 0.5D, 0.0F, 0.0F);
            if (player != null) {
                egg.onPlayerPlace(player);
            }
            if (stack.hasCustomHoverName()) {
                egg.setCustomName(stack.getHoverName());
            }
            GeneticsHooks.copyGenomeFromStack(stack, egg);
            level.addFreshEntity(egg);
        }
        // como no Ice and Fire; no criativo o jogo devolve a contagem sozinho
        stack.shrink(1);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(this.variant.translationKey()).withStyle(this.variant.color()));
        appendGenomeTooltip(stack, tooltip);
    }

    /** Linhas da genética (geração, desenho expresso, pais) para qualquer item de ovo que carregue genoma. */
    public static void appendGenomeTooltip(ItemStack stack, List<Component> tooltip) {
        DragonGenome genome = GeneticsHooks.readStack(stack);
        if (genome == null) {
            return;
        }
        tooltip.add(Component.translatable("item.poisondragons.dragonegg.bred").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("item.poisondragons.dragonegg.generation", genome.generation).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.poisondragons.dragonegg.pattern",
                Component.translatable(genome.expressedPattern().translationKey())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.poisondragons.dragonegg.parents", parentName(genome.motherName), parentName(genome.fatherName))
                .withStyle(ChatFormatting.GRAY));
    }

    private static Component parentName(String name) {
        return name == null || name.isEmpty() ? Component.translatable("item.poisondragons.dragonegg.unknown_parent") : Component.literal(name);
    }
}
