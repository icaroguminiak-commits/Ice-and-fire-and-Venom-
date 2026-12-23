package com.glitchcat.poisondragons.item;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.genetics.Mutagen;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Comida lendária, feita com itens raros do Ice and Fire: um dragão adulto do jogador come e a próxima ninhada dele sai com
 * mais mutações ({@link Mutagen}). Três níveis, cada um feito a partir do anterior.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public class ItemMutagenFood extends Item {
    /** O estágio em que o dragão do Ice and Fire já pode cruzar. */
    public static final int ADULT_STAGE = 4;

    private final int tier;

    public ItemMutagenFood(int tier) {
        super(new Item.Properties().stacksTo(16).rarity(tier == 1 ? Rarity.UNCOMMON : tier == 2 ? Rarity.RARE : Rarity.EPIC));
        this.tier = tier;
    }

    public int tier() {
        return this.tier;
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return this.tier == Mutagen.MAX;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("poisondragons.mutagen.desc_0").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("poisondragons.mutagen.chance", (int) Mutagen.chanceFactor(this.tier)).withStyle(ChatFormatting.GREEN));
        if (this.tier >= 2) {
            tooltip.add(Component.translatable(this.tier == 2 ? "poisondragons.mutagen.luck2" : "poisondragons.mutagen.luck3").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        tooltip.add(Component.translatable("poisondragons.mutagen.desc_1").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Dar de comer a um dragão. Devolve a mensagem para o jogador; null se comeu. */
    @Nullable
    public Component feed(Player player, EntityDragonBase dragon, ItemStack stack) {
        if (!dragon.isTame() || !player.getUUID().equals(dragon.getOwnerUUID())) {
            return Component.translatable("poisondragons.mutagen.not_yours");
        }
        if (dragon.getDragonStage() < ADULT_STAGE) {
            return Component.translatable("poisondragons.mutagen.too_young", ADULT_STAGE);
        }
        if (!Mutagen.feed(dragon, this.tier)) {
            return Component.translatable("poisondragons.mutagen.already");
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        if (dragon.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.WITCH, dragon.getX(), dragon.getY() + dragon.getBbHeight() * 0.6D, dragon.getZ(),
                    16 + 12 * this.tier, dragon.getBbWidth() * 0.4D, dragon.getBbHeight() * 0.3D, dragon.getBbWidth() * 0.4D, 0.05D);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, dragon.getX(), dragon.getY() + dragon.getBbHeight() * 0.8D, dragon.getZ(),
                    6, dragon.getBbWidth() * 0.3D, 0.3D, dragon.getBbWidth() * 0.3D, 0.0D);
            level.playSound(null, dragon.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 1.2F, 0.6F);
            level.playSound(null, dragon.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.NEUTRAL, 0.7F, 0.8F + 0.2F * this.tier);
        }
        return null;
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getItemStack().getItem() instanceof ItemMutagenFood food) || !(event.getTarget() instanceof EntityDragonBase dragon)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (event.getLevel().isClientSide) {
            return;
        }
        Player player = event.getEntity();
        Component refusal = food.feed(player, dragon, event.getItemStack());
        player.displayClientMessage(refusal != null ? refusal
                : Component.translatable("poisondragons.mutagen.fed", dragon.getDisplayName(), (int) Mutagen.chanceFactor(food.tier)), true);
    }
}
