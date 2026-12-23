package com.glitchcat.poisondragons.bond;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.item.ItemLineageLens;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * O que aproxima e o que afasta um dragão do dono:
 * <ul>
 *     <li>carinho (clique com a mão vazia na cabeça): +2, uma vez por minuto; escovar com o pincel do jogo: +4 a cada 5 min;</li>
 *     <li>dar comida: +2; caçar junto: +0,5 por monstro; voar ou andar montado: +0,5 a cada 10 segundos de caminho;</li>
 *     <li>ficar por perto: +0,25 por minuto; cada demonstração de carinho completa: +1;</li>
 *     <li>apanhar do dono: −8 e mágoa por alguns minutos; tirar gene com a seringa: −5; passar fome: −0,5 por minuto.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class BondEvents {
    public static final float PET = 2F;
    public static final float BRUSH = 4F;
    public static final float FEED = 2F;
    public static final float HUNT = 0.5F;
    public static final float RIDE = 0.5F;
    public static final float HIT = -8F;
    public static final float SYRINGE = -5F;

    private BondEvents() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof EntityDragonBase dragon) {
            dragon.goalSelector.addGoal(2, new AffectionGoal(dragon)); // acima de voltar para o ninho, seguir e passear
        }
    }

    @SubscribeEvent
    public static void onTrack(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof EntityDragonBase dragon && dragon.isTame() && event.getEntity() instanceof ServerPlayer player) {
            DragonBond.of(dragon).syncTo(player);
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof EntityDragonBase dragon) || dragon.level().isClientSide || !dragon.isTame()) {
            return;
        }
        DragonBond bond = DragonBond.of(dragon);
        bond.brain().tick();
        bond.quirks().tick();
        if (dragon.tickCount % 20 != 0) {
            return;
        }
        bond.checkOwner();
        BondPerkEvents.updateSpeed(dragon);
        BondPerk perk = bond.isBestFriend() ? BondPerk.of(dragon) : null;
        if (perk != null && !dragon.isModelDead() && dragon.getOwner() instanceof Player owner && owner.level() == dragon.level()
                && owner.distanceToSqr(dragon) < BondPerk.RANGE * BondPerk.RANGE) {
            BondPerk.grant(owner, perk);
        }
        if (dragon.tickCount % 200 == 0 && dragon.getControllingPassenger() instanceof Player rider && dragon.isOwnedBy(rider)) {
            bond.ridden();
        }
    }

    /** Pendurado na boca, o dono passa rente a galhos e paredes: nem sufoca nem se machuca neles. */
    @SubscribeEvent
    public static void onCarriedHurt(LivingAttackEvent event) {
        if (event.getEntity().getVehicle() instanceof EntityDragonBase dragon && !dragon.level().isClientSide && DragonBond.of(dragon).hauling()
                && (event.getSource().is(DamageTypes.IN_WALL) || event.getSource().is(DamageTypes.FALL) || event.getSource().is(DamageTypes.FLY_INTO_WALL))) {
            event.setCanceled(true);
        }
    }

    /** Chamado pelo mixin quando o dragão come: na mão do dono ou do chão, com ele por perto. */
    public static void onFed(EntityDragonBase dragon) {
        if (!dragon.level().isClientSide && dragon.isTame() && dragon.getOwner() instanceof Player owner && owner.distanceToSqr(dragon) < 20 * 20) {
            DragonBond bond = DragonBond.of(dragon);
            bond.add(bond.personality().has(Quirk.GLUTTON) ? FEED * 2F : FEED);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof EntityDragonBase dragon && !dragon.level().isClientSide && dragon.isTame()
                && event.getSource().getEntity() instanceof Player player && dragon.isOwnedBy(player) && event.getAmount() > 0F) {
            DragonBond bond = DragonBond.of(dragon);
            bond.add(HIT);
            bond.brain().offended(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!victim.level().isClientSide && victim instanceof Enemy && event.getSource().getEntity() instanceof EntityDragonBase dragon
                && dragon.isTame() && dragon.getOwner() instanceof Player owner && owner.distanceToSqr(dragon) < 48 * 48) {
            DragonBond.of(dragon).add(HUNT);
        }
    }

    // ------------------------------------------------------------------------------------------------ carinho na mão

    /**
     * Mão vazia na cabeça do dragão: carinho, em vez de montar (o resto do corpo continua montando). Com o pincel do jogo, em
     * qualquer parte. Tem de cancelar nos dois lados: do cliente sai também o clique da parte do corpo.
     */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        boolean brush = stack.is(Items.BRUSH);
        if (event.getHand() != InteractionHand.MAIN_HAND || !brush && (!stack.isEmpty() || player.isShiftKeyDown())) {
            return;
        }
        if (!(ItemLineageLens.resolveTarget(event.getTarget()) instanceof EntityDragonBase dragon) || !dragon.isTame() || !dragon.isOwnedBy(player)
                || !dragon.isAlive() || dragon.isModelDead() || !dragon.getPassengers().isEmpty() || dragon.isPassenger()) {
            return;
        }
        if (!brush && !touchesHead(player, dragon)) {
            return;
        }
        if (!player.level().isClientSide) {
            pet(player, dragon, brush, stack);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
    }

    public static void pet(Player player, EntityDragonBase dragon, boolean brush, ItemStack tool) {
        DragonBond bond = DragonBond.of(dragon);
        boolean liked = bond.brain().petted(player, brush ? BRUSH : PET, brush);
        if (brush) {
            player.level().playSound(null, dragon.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 1.0F, 0.8F);
            tool.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
            player.getCooldowns().addCooldown(tool.getItem(), 20);
        }
        if (liked) {
            player.displayClientMessage(Component.translatable("poisondragons.bond.petted", dragon.getDisplayName(), bond.percent())
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        } else {
            player.displayClientMessage(Component.translatable("poisondragons.bond.upset", dragon.getDisplayName()).withStyle(ChatFormatting.GRAY), true);
        }
    }

    /**
     * Se o jogador está apontando para a cabeça. O dragão jovem (estágio 2), grande demais para o ombro e pequeno demais para
     * montar, aceita carinho em qualquer lugar; o que está com a cabeça encostada no dono, também.
     */
    static boolean touchesHead(Player player, EntityDragonBase dragon) {
        if (dragon.getDragonStage() == 2) {
            return true;
        }
        DragonBond bond = DragonBond.of(dragon);
        Gesture now = player.level().isClientSide ? bond.playing == null ? Gesture.NONE : bond.playing.gesture : bond.brain().gesture();
        if (now == Gesture.NUZZLE || now == Gesture.LICK) {
            return true;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 to = dragon.getHeadPosition().add(0, 0.06 * dragon.getRenderSize(), 0).subtract(eye);
        Vec3 look = player.getLookAngle();
        double along = Mth.clamp(to.dot(look), 0.0, 8.0);
        double radius = Mth.clamp(0.12 * dragon.getRenderSize(), 0.35, 1.8);
        return to.subtract(look.scale(along)).lengthSqr() <= radius * radius;
    }
}
