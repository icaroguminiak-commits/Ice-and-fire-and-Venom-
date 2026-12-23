package com.glitchcat.poisondragons.collar;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.network.PDNetwork;
import com.glitchcat.poisondragons.network.SyncCollarPacket;
import com.glitchcat.poisondragons.registry.PDItems;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

/**
 * O colar que o dragão usa: fica no NBT dele (o slot da tela só mostra), vale nos dois lados (o cliente recebe por
 * {@link SyncCollarPacket}) e cuida do que os colares de efeito fazem:
 * <ul>
 *     <li>Totem: evita uma morte, como o totem da imortalidade; o pingente quebra e fica a coleira, da mesma cor.</li>
 *     <li>Baluarte: +8 de armadura, +4 de resistência e um pouco de firmeza contra empurrão.</li>
 *     <li>Fúria: +25% de ataque. Vitalidade: +25% de vida. Vento: +15% de velocidade no chão e no ar.</li>
 * </ul>
 * O sininho toca quando o dragão anda ou voa. O colar cai no chão se o dragão morrer.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class DragonCollar {
    public static final String KEY = "PoisonDragonsCollar";

    private static final UUID ARMOR = UUID.fromString("c0a11a40-0001-4b0b-8d6e-5a7e00000001");
    private static final UUID TOUGHNESS = UUID.fromString("c0a11a40-0001-4b0b-8d6e-5a7e00000002");
    private static final UUID STEADY = UUID.fromString("c0a11a40-0001-4b0b-8d6e-5a7e00000003");
    private static final UUID ATTACK = UUID.fromString("c0a11a40-0002-4b0b-8d6e-5a7e00000001");
    private static final UUID HEALTH = UUID.fromString("c0a11a40-0003-4b0b-8d6e-5a7e00000001");
    private static final UUID SPEED = UUID.fromString("c0a11a40-0004-4b0b-8d6e-5a7e00000001");
    private static final UUID FLIGHT = UUID.fromString("c0a11a40-0004-4b0b-8d6e-5a7e00000002");

    public static final double BULWARK_ARMOR = 8D, BULWARK_TOUGHNESS = 4D, BULWARK_STEADY = 0.2D;
    public static final double FURY = 0.25D, VITALITY = 0.25D, WIND = 0.15D;

    private DragonCollar() {
    }

    public static ItemStack get(LivingEntity dragon) {
        CompoundTag data = dragon.getPersistentData();
        return data.contains(KEY) ? ItemStack.of(data.getCompound(KEY)) : ItemStack.EMPTY;
    }

    public static ItemDragonCollar.Kind kind(LivingEntity dragon) {
        return get(dragon).getItem() instanceof ItemDragonCollar collar ? collar.kind() : null;
    }

    /**
     * Põe (ou tira, com uma pilha vazia) o colar por fora da tela do dragão (o totem que se gasta, comandos, testes): além
     * de {@link #store}, atualiza o slot de quem estiver com a tela dele aberta, para não sobrar lá o colar antigo.
     */
    public static void set(EntityDragonBase dragon, ItemStack stack) {
        store(dragon, stack);
        if (dragon.level() instanceof net.minecraft.server.level.ServerLevel level) {
            for (ServerPlayer p : level.players()) {
                for (net.minecraft.world.inventory.Slot s : p.containerMenu.slots) {
                    if (s instanceof CollarSlot slot && slot.dragon() == dragon) {
                        slot.reload();
                    }
                }
            }
        }
    }

    /** Guarda o colar, aplica os efeitos e avisa quem está vendo o dragão. */
    static void store(EntityDragonBase dragon, ItemStack stack) {
        if (stack.isEmpty()) {
            dragon.getPersistentData().remove(KEY);
        } else {
            dragon.getPersistentData().put(KEY, stack.copyWithCount(1).save(new CompoundTag()));
        }
        if (!dragon.level().isClientSide) {
            apply(dragon);
            PDNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dragon), new SyncCollarPacket(dragon.getId(), get(dragon)));
        }
    }

    /** Só no cliente, com o que o servidor mandou. */
    public static void applySync(EntityDragonBase dragon, ItemStack stack) {
        if (stack.isEmpty()) {
            dragon.getPersistentData().remove(KEY);
        } else {
            dragon.getPersistentData().put(KEY, stack.save(new CompoundTag()));
        }
    }

    /** Os modificadores de atributo do colar atual; os dos outros colares saem. */
    public static void apply(EntityDragonBase dragon) {
        ItemDragonCollar.Kind kind = kind(dragon);
        modifier(dragon, Attributes.ARMOR, ARMOR, "pd_collar_armor", kind == ItemDragonCollar.Kind.BULWARK ? BULWARK_ARMOR : 0D, AttributeModifier.Operation.ADDITION);
        modifier(dragon, Attributes.ARMOR_TOUGHNESS, TOUGHNESS, "pd_collar_toughness", kind == ItemDragonCollar.Kind.BULWARK ? BULWARK_TOUGHNESS : 0D,
                AttributeModifier.Operation.ADDITION);
        modifier(dragon, Attributes.KNOCKBACK_RESISTANCE, STEADY, "pd_collar_steady", kind == ItemDragonCollar.Kind.BULWARK ? BULWARK_STEADY : 0D,
                AttributeModifier.Operation.ADDITION);
        modifier(dragon, Attributes.ATTACK_DAMAGE, ATTACK, "pd_collar_fury", kind == ItemDragonCollar.Kind.FURY ? FURY : 0D, AttributeModifier.Operation.MULTIPLY_BASE);
        modifier(dragon, Attributes.MAX_HEALTH, HEALTH, "pd_collar_vitality", kind == ItemDragonCollar.Kind.VITALITY ? VITALITY : 0D,
                AttributeModifier.Operation.MULTIPLY_BASE);
        modifier(dragon, Attributes.MOVEMENT_SPEED, SPEED, "pd_collar_wind", kind == ItemDragonCollar.Kind.WIND ? WIND : 0D, AttributeModifier.Operation.MULTIPLY_BASE);
        modifier(dragon, Attributes.FLYING_SPEED, FLIGHT, "pd_collar_wind_air", kind == ItemDragonCollar.Kind.WIND ? WIND : 0D, AttributeModifier.Operation.MULTIPLY_BASE);
        if (dragon.getHealth() > dragon.getMaxHealth()) {
            dragon.setHealth(dragon.getMaxHealth());
        }
    }

    private static void modifier(LivingEntity e, Attribute attribute, UUID id, String name, double amount, AttributeModifier.Operation op) {
        AttributeInstance a = e.getAttribute(attribute);
        if (a == null) {
            return;
        }
        AttributeModifier old = a.getModifier(id);
        if (old != null && old.getAmount() == amount) {
            return;
        }
        if (old != null) {
            a.removeModifier(id);
        }
        if (amount != 0D) {
            a.addPermanentModifier(new AttributeModifier(id, name, amount, op));
        }
    }

    // ------------------------------------------------------------------------------------------------ eventos

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof EntityDragonBase dragon && dragon.getPersistentData().contains(KEY)) {
            apply(dragon);
        }
    }

    @SubscribeEvent
    public static void onTrack(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof EntityDragonBase dragon && dragon.getPersistentData().contains(KEY)) {
            PDNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncCollarPacket(dragon.getId(), get(dragon)));
        }
    }

    /** O colar-totem: como o totem da imortalidade, antes de qualquer outro mod decidir a morte. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof EntityDragonBase dragon) || dragon.level().isClientSide || event.isCanceled()
                || kind(dragon) != ItemDragonCollar.Kind.TOTEM || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        ItemStack used = get(dragon);
        ItemStack left = new ItemStack(PDItems.COLLAR.get());
        if (used.getItem() instanceof ItemDragonCollar collar && collar.hasCustomColor(used)) {
            collar.setColor(left, collar.getColor(used));
        }
        event.setCanceled(true);
        set(dragon, left);
        dragon.setHealth(1.0F);
        dragon.removeAllEffects();
        dragon.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
        dragon.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
        dragon.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
        dragon.level().broadcastEntityEvent(dragon, (byte) 35);
        if (dragon.getOwner() instanceof Player owner) {
            owner.displayClientMessage(Component.translatable("poisondragons.collar.totem_used", dragon.getDisplayName()), false);
        }
    }

    /** O colar cai junto com o resto. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof EntityDragonBase dragon) || !dragon.getPersistentData().contains(KEY)) {
            return;
        }
        ItemStack collar = get(dragon);
        set(dragon, ItemStack.EMPTY);
        if (!collar.isEmpty()) {
            event.getDrops().add(new ItemEntity(dragon.level(), dragon.getX(), dragon.getY() + 1D, dragon.getZ(), collar));
        }
    }

    /** O sininho: toca de vez em quando, enquanto o dragão anda ou voa. */
    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (e.tickCount % 16 != 0 || e.level().isClientSide || !(e instanceof EntityDragonBase dragon) || !dragon.getPersistentData().contains(KEY)) {
            return;
        }
        double moving = dragon.getDeltaMovement().horizontalDistanceSqr();
        if (moving > 0.0025D && kind(dragon) == ItemDragonCollar.Kind.BELL) {
            float size = Math.max(0.5F, dragon.getRenderSize() / 5F);
            dragon.level().playSound(null, dragon.getX(), dragon.getEyeY(), dragon.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL,
                    0.45F, Math.max(0.6F, 2.0F - size * 0.15F) + dragon.getRandom().nextFloat() * 0.1F);
        }
    }
}
