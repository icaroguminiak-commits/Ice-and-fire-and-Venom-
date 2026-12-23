package com.glitchcat.poisondragons.item;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.github.alexthe666.iceandfire.entity.EntityMutlipartPart;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.ClientHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Lente de Linhagem: clicar com o botão direito num dragão ({@link EntityDragonBase}, inclusive nas partes do corpo)
 * ou num ovo ({@link EntityDragonEgg}) abre, no cliente, a tela com o genoma ({@link ClientHooks#openLineageScreen}).
 * <p>
 * O clique é tratado no {@link PlayerInteractEvent.EntityInteract} (antes do {@code mobInteract} do dragão, para que o
 * dono não mande sentar/montar por engano e para funcionar nas partes do corpo, que não são {@link LivingEntity}) e,
 * como reserva, em {@link #interactLivingEntity}.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public class ItemLineageLens extends Item {
    public ItemLineageLens() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public @NotNull InteractionResult interactLivingEntity(@NotNull ItemStack stack, @NotNull Player player, @NotNull LivingEntity target, @NotNull InteractionHand hand) {
        Entity resolved = resolveTarget(target);
        if (resolved == null) {
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide) {
            openScreen(resolved);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.poisondragons.lineage_lens.desc_0").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.poisondragons.lineage_lens.desc_1").withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getItemStack().getItem() instanceof ItemLineageLens)) {
            return;
        }
        Entity resolved = resolveTarget(event.getTarget());
        if (resolved == null) {
            return;
        }
        if (event.getLevel().isClientSide) {
            openScreen(resolved);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
    }

    /** Dragão ou ovo alvo do clique; para uma parte do corpo do dragão, devolve o dragão dono da parte. */
    @Nullable
    public static Entity resolveTarget(Entity target) {
        if (target instanceof EntityDragonBase || target instanceof EntityDragonEgg) {
            return target;
        }
        if (target instanceof EntityMutlipartPart part) {
            Entity parent = part.getParent(); // só funciona no servidor
            if (parent instanceof EntityDragonBase) {
                return parent;
            }
            // no cliente a parte só conhece o UUID do dono (sincronizado): procura o dragão por perto
            UUID parentId = part.getParentId();
            if (parentId != null) {
                return target.level().getEntitiesOfClass(EntityDragonBase.class, target.getBoundingBox().inflate(48.0D),
                                dragon -> parentId.equals(dragon.getUUID()))
                        .stream().min(Comparator.comparingDouble(d -> d.distanceToSqr(target))).orElse(null);
            }
        }
        return null;
    }

    private static void openScreen(Entity target) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openLineageScreen(target));
    }
}
