package com.glitchcat.poisondragons.item;

import com.github.alexthe666.iceandfire.item.ItemDragonSkull;
import com.glitchcat.poisondragons.entity.EntityModDragonSkull;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Crânio de um dos dragões deste mod ({@code dragon_skull_poison}, {@code dragon_skull_sculk}). Subclasse do
 * {@link ItemDragonSkull} do Ice and Fire, com o tipo do modelo que o dragão usa (raio ou fogo), para o loot
 * "customize_to_dragon" e a receita do cajado de dragão ({@code #iceandfire:dragon_skulls}) o reconhecerem. Colocar o item
 * cria um {@link EntityModDragonSkull} com o estágio e a idade guardados no NBT ("Stage", "DragonAge"), como no Ice and
 * Fire.
 */
public class ItemModDragonSkull extends ItemDragonSkull {
    private final int model;
    private final Supplier<? extends EntityType<EntityModDragonSkull>> entity;
    private final String nameKey;

    public ItemModDragonSkull(int model, Supplier<? extends EntityType<EntityModDragonSkull>> entity, String nameKey) {
        super(model);
        this.model = model;
        this.entity = entity;
        this.nameKey = nameKey;
    }

    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        Player player = context.getPlayer();
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            Level level = context.getLevel();
            if (!level.isClientSide) {
                EntityModDragonSkull skull = this.entity.get().create(level);
                if (skull == null) {
                    return InteractionResult.FAIL;
                }
                skull.setDragonType(this.model);
                skull.setStage(tag.getInt("Stage"));
                skull.setDragonAge(tag.getInt("DragonAge"));
                BlockPos offset = context.getClickedPos().relative(context.getClickedFace(), 1);
                skull.moveTo(offset.getX() + 0.5D, offset.getY(), offset.getZ() + 0.5D, 0.0F, 0.0F);
                float yaw = player != null ? player.getYRot() : 0.0F;
                if (context.getClickedFace() != Direction.UP && player != null) {
                    yaw = player.getDirection().toYRot();
                }
                skull.setYaw(yaw);
                if (stack.hasCustomHoverName()) {
                    skull.setCustomName(stack.getHoverName());
                }
                level.addFreshEntity(skull);
            }
            if (player == null || !player.isCreative()) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(this.nameKey).withStyle(ChatFormatting.GRAY));
        if (stack.getTag() != null) {
            tooltip.add(Component.translatable("dragon.stage").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(" " + stack.getTag().getInt("Stage"))));
        }
    }
}
