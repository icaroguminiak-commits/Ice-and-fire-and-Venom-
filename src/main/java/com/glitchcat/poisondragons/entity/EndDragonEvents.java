package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.item.ItemVariantScaleArmor;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.UUID;

/**
 * Eventos do dragão do End: o conjunto completo de escamas ({@code #poisondragons:end_scale_armor}) é imune ao efeito
 * dele e corta pela metade o dano do elemento; a mordida também aplica o efeito.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class EndDragonEvents {
    public static final TagKey<Item> ARMOR_SET = TagKey.create(Registries.ITEM, PoisonDragons.id("end_scale_armor"));

    private EndDragonEvents() {
    }

    public static boolean isElementDamage(DamageSource source) {
        return source.is(PDDamageTypes.DRAGON_END);
    }

    public static boolean hasFullArmor(LivingEntity entity) {
        return ItemVariantScaleArmor.hasFullSet(entity, ARMOR_SET);
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect() == PDEffects.VOID_TOUCH.get() && hasFullArmor(event.getEntity())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && event.getSlot().getType() == EquipmentSlot.Type.ARMOR && entity.hasEffect(PDEffects.VOID_TOUCH.get())
                && hasFullArmor(entity)) {
            entity.removeEffect(PDEffects.VOID_TOUCH.get());
        }
    }

    /** Como um enderman, ele some da frente de metade das flechas. */
    @SubscribeEvent
    public static void onProjectile(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof EntityEndDragon dragon && !dragon.level().isClientSide
                && !dragon.isModelDead() && !dragon.hasEffect(PDEffects.VOID_TOUCH.get()) && dodges(event.getEntity().getUUID())) {
            event.setCanceled(true);
            if (dragon.tickCount % 4 == 0 && dragon.level() instanceof ServerLevel level) {
                Vec3 at = hit.getLocation();
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 12, 0.4D, 0.4D, 0.4D, 0.05D);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.6F, 1.3F);
            }
        }
    }

    /** Sorteado uma vez por projétil: enquanto atravessa o corpo ele bate a cada tique. */
    public static boolean dodges(UUID projectile) {
        return (projectile.getLeastSignificantBits() & 1L) == 0L;
    }

    /** Um frasco vazio usado dentro de uma nuvem do sopro vira Bafo de Dragão, como com o Ender Dragon. */
    @SubscribeEvent
    public static void onBottle(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        if (event.getLevel().isClientSide || !stack.is(Items.GLASS_BOTTLE)) {
            return;
        }
        List<EndBreathCloud> clouds = event.getLevel().getEntitiesOfClass(EndBreathCloud.class, player.getBoundingBox().inflate(2.0D), EndBreathCloud::isAlive);
        if (clouds.isEmpty()) {
            return;
        }
        clouds.get(0).setRadius(clouds.get(0).getRadius() - 0.5F);
        event.getLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.NEUTRAL, 1.0F, 1.0F);
        player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, new ItemStack(Items.DRAGON_BREATH)));
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getAmount() <= 0.0F) {
            return;
        }
        DamageSource source = event.getSource();
        if (isElementDamage(source)) {
            if (hasFullArmor(target)) {
                event.setAmount(event.getAmount() * 0.5F);
            }
        } else if (source.getDirectEntity() instanceof EntityEndDragon dragon) {
            EndBreathEffects.applyEffect(target, dragon, 20 * dragon.getDragonStage());
        }
    }
}
