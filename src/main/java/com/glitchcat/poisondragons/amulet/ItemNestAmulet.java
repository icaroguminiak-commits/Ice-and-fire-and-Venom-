package com.glitchcat.poisondragons.amulet;

import com.glitchcat.poisondragons.compat.CuriosCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Amuleto Farejador: no colar do Curios ou na segunda mão, sente os dragões selvagens de estágio 5 ({@link NestAmuletEvents}).
 * Agachado, o clique direito cala ou solta o som.
 */
public class ItemNestAmulet extends Item {
    private static final String MUTED = "Muted";

    public ItemNestAmulet() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    /** O amuleto que a criatura está usando, ou vazio. */
    public static ItemStack worn(LivingEntity entity) {
        ItemStack off = entity.getOffhandItem();
        return off.getItem() instanceof ItemNestAmulet ? off : CuriosCompat.find(entity, stack -> stack.getItem() instanceof ItemNestAmulet);
    }

    public static boolean isMuted(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean(MUTED);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                boolean muted = !isMuted(stack);
                stack.getOrCreateTag().putBoolean(MUTED, muted);
                player.displayClientMessage(Component.translatable("item.poisondragons.wyrmseeker_amulet." + (muted ? "muted" : "unmuted")), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        // com o Curios, ele mesmo põe no colar; sem ele (ou com o colar ocupado), vai para a segunda mão
        if (hand == InteractionHand.MAIN_HAND && player.getOffhandItem().isEmpty()) {
            player.setItemSlot(EquipmentSlot.OFFHAND, stack.copy());
            return InteractionResultHolder.sidedSuccess(ItemStack.EMPTY, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        for (int i = 0; i < 3; i++) {
            tooltip.add(Component.translatable("item.poisondragons.wyrmseeker_amulet.desc_" + i).withStyle(ChatFormatting.GRAY));
        }
        if (isMuted(stack)) {
            tooltip.add(Component.translatable("item.poisondragons.wyrmseeker_amulet.muted").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
