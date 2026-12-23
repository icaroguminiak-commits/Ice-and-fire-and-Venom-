package com.glitchcat.poisondragons.bond;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.item.ItemLineageLens;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Dar um dragão a outro jogador. Os dois precisam querer: o dono assina o Termo de Adoção no dragão e entrega o papel; quem
 * recebeu usa o papel no dragão. Só vale para dragão que já passou do estágio 1 e ainda não é apegado demais ao dono, e isso é
 * conferido nas duas pontas.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class DragonAdoption {
    private DragonAdoption() {
    }

    /** Antes do carinho e do clique do Ice and Fire; cancela nos dois lados. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getItemStack().getItem() instanceof ItemAdoptionPapers) || !(ItemLineageLens.resolveTarget(event.getTarget()) instanceof EntityDragonBase dragon)) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            use(player, dragon, event.getItemStack());
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
    }

    /** Por que este dragão não pode ser dado agora, ou {@code null} se pode. */
    @Nullable
    public static Component refusal(EntityDragonBase dragon) {
        if (!dragon.isAlive() || dragon.isModelDead() || !dragon.isTame()) {
            return Component.translatable("poisondragons.adoption.not_tamed");
        }
        if (dragon.getDragonStage() < 2) {
            return Component.translatable("poisondragons.adoption.too_young", dragon.getDisplayName());
        }
        if (DragonBond.of(dragon).friendship() > PDConfig.ADOPTION_MAX_FRIENDSHIP.get()) {
            return Component.translatable("poisondragons.adoption.too_attached", dragon.getDisplayName(), PDConfig.ADOPTION_MAX_FRIENDSHIP.get());
        }
        // o cristal continuaria chamando o dragão para o dono antigo
        if (dragon.isBoundToCrystal()) {
            return Component.translatable("poisondragons.adoption.crystal", dragon.getDisplayName());
        }
        return dragon.getPassengers().isEmpty() && !dragon.isPassenger() ? null : Component.translatable("poisondragons.adoption.busy", dragon.getDisplayName());
    }

    /** Assina, cancela ou aceita, conforme quem usa. Devolve se o dragão mudou de dono. */
    public static boolean use(ServerPlayer player, EntityDragonBase dragon, ItemStack stack) {
        CompoundTag t = ItemAdoptionPapers.signed(stack);
        boolean same = t != null && t.getUUID("Dragon").equals(dragon.getUUID());
        if (dragon.isTame() && dragon.isOwnedBy(player)) {
            if (same) {
                stack.removeTagKey(ItemAdoptionPapers.TAG);
                say(player, Component.translatable("poisondragons.adoption.cancelled"), ChatFormatting.GRAY);
                return false;
            }
            Component no = refusal(dragon);
            if (no != null) {
                say(player, no, ChatFormatting.RED);
                return false;
            }
            CompoundTag signed = new CompoundTag();
            signed.putUUID("Dragon", dragon.getUUID());
            signed.putUUID("From", player.getUUID());
            signed.putString("Name", dragon.getDisplayName().getString());
            signed.putString("FromName", player.getGameProfile().getName());
            stack.getOrCreateTag().put(ItemAdoptionPapers.TAG, signed);
            player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 1.0F, 1.0F);
            say(player, Component.translatable("poisondragons.adoption.signed", dragon.getDisplayName()), ChatFormatting.GOLD);
            return false;
        }
        if (!same || !t.getUUID("From").equals(dragon.getOwnerUUID())) {
            say(player, Component.translatable(t == null ? "poisondragons.adoption.unsigned" : "poisondragons.adoption.other"), ChatFormatting.RED);
            return false;
        }
        Component no = refusal(dragon);
        if (no != null) {
            say(player, no, ChatFormatting.RED);
            return false;
        }
        Player before = dragon.level().getServer() == null ? null : dragon.level().getServer().getPlayerList().getPlayer(t.getUUID("From"));
        transfer(dragon, player);
        stack.shrink(1);
        say(player, Component.translatable("poisondragons.adoption.received", dragon.getDisplayName()), ChatFormatting.LIGHT_PURPLE);
        if (before != null) {
            say(before, Component.translatable("poisondragons.adoption.given", dragon.getDisplayName(), player.getDisplayName()), ChatFormatting.LIGHT_PURPLE);
        }
        return true;
    }

    /** Troca o dono: as ordens, o lar e a amizade do antigo não passam para o novo. */
    private static void transfer(EntityDragonBase dragon, Player to) {
        dragon.setTarget(null);
        dragon.setOrderedToSit(false);
        dragon.setInSittingPose(false);
        dragon.hasHomePosition = false;
        dragon.homePos = null;
        dragon.tame(to);
        dragon.setCommand(2);
        DragonBond.of(dragon).adopted();
        if (dragon.level() instanceof ServerLevel level) {
            level.broadcastEntityEvent(dragon, (byte) 7);
            level.playSound(null, dragon.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.8F, 1.2F);
        }
    }

    private static void say(Player player, Component text, ChatFormatting color) {
        player.displayClientMessage(text.copy().withStyle(color), true);
    }
}
