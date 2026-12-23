package com.glitchcat.poisondragons.item;

import com.glitchcat.poisondragons.genetics.GeneSampling;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.ClientHooks;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import com.glitchcat.poisondragons.network.OpenDnaPacket;
import com.glitchcat.poisondragons.network.PDNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Verificador de DNA: um mostrador de ouro e esmeralda que lê o genoma.
 * <ul>
 *     <li>Botão direito num dragão (ou parte do corpo) ou num ovo: abre a tela com os genes — alelos da mãe e do pai,
 *     dominante/recessivo, de quem veio cada característica e a chance de ter nascido assim.</li>
 *     <li>O verificador lembra o último dragão examinado: ao examinar outro do mesmo tipo, a aba "Cruzamento" mostra
 *     as chances de cada característica nos filhotes do casal.</li>
 *     <li>Botão direito no ar com um ovo de dragão na outra mão: lê o genoma guardado no item do ovo.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public class ItemDnaVerifier extends Item {
    public static final String PARTNER = "Partner";

    public ItemDnaVerifier() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    @Override
    public @NotNull InteractionResult interactLivingEntity(@NotNull ItemStack stack, @NotNull Player player, @NotNull LivingEntity target, @NotNull InteractionHand hand) {
        Entity resolved = ItemLineageLens.resolveTarget(target);
        if (resolved == null) {
            return InteractionResult.PASS;
        }
        scan(stack, player, resolved);
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        DragonGenome egg = other.isEmpty() ? null : GeneticsHooks.readStack(other);
        if (egg == null) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.poisondragons.dna_verifier.hint"), true);
            }
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openDnaScreen(egg, null, other.getHoverName(), null, -1));
        } else {
            chime(level, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.poisondragons.dna_verifier.desc_0").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.poisondragons.dna_verifier.desc_1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.poisondragons.dna_verifier.desc_2").withStyle(ChatFormatting.GRAY));
        CompoundTag partner = stack.getTagElement(PARTNER);
        if (partner != null) {
            tooltip.add(Component.translatable("item.poisondragons.dna_verifier.remembers", partner.getString("Name"))
                    .withStyle(ChatFormatting.GREEN));
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getItemStack().getItem() instanceof ItemDnaVerifier)) {
            return;
        }
        Entity resolved = ItemLineageLens.resolveTarget(event.getTarget());
        if (resolved == null) {
            return;
        }
        scan(event.getItemStack(), event.getEntity(), resolved);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
    }

    /**
     * O servidor manda o genoma completo (o cliente só tem os genes do próprio dragão) com o parceiro lembrado no item, se
     * houver, e passa a lembrar deste dragão para o próximo exame.
     */
    private static void scan(ItemStack stack, Player player, Entity target) {
        if (player.level().isClientSide) {
            return;
        }
        EntityDragonBase dragon = target instanceof EntityDragonBase d ? d : null;
        DragonGenome genome = dragon != null ? DragonGenetics.getOrCreate(dragon) : DragonGenetics.genomeOf(target);
        if (genome == null) {
            player.displayClientMessage(Component.translatable("poisondragons.lens.no_genome"), true);
            return;
        }
        Component title = target.hasCustomName() ? target.getCustomName() : target.getType().getDescription();
        CompoundTag partner = dragon == null ? null : stack.getTagElement(PARTNER); // ovos não cruzam
        if (partner != null && partner.hasUUID("Id") && target.getUUID().equals(partner.getUUID("Id"))) {
            partner = null;
        }
        if (player instanceof ServerPlayer reader) {
            PDNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> reader),
                    new OpenDnaPacket(target.getId(), genome, title, partner == null ? null : partner.copy(),
                            dragon == null ? -1 : GeneSampling.left(dragon), dragon == null ? 0 : com.glitchcat.poisondragons.genetics.Mutagen.tier(dragon)));
        }
        chime(player.level(), player);
        if (dragon != null) {
            CompoundTag remembered = new CompoundTag();
            remembered.put("Genes", genome.saveGenes());
            remembered.putUUID("Id", dragon.getUUID());
            remembered.putString("Name", title.getString());
            remembered.putBoolean("Male", dragon.isMale());
            stack.addTagElement(PARTNER, remembered);
        }
    }

    private static void chime(Level level, Player player) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.7F, 1.4F);
    }
}
