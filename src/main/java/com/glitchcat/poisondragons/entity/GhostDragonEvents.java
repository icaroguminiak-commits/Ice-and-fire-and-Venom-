package com.glitchcat.poisondragons.entity;

import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.entity.projectile.AbstractArrow;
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
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Eventos do dragão fantasma: o conjunto completo de escamas ({@code #poisondragons:ghost_scale_armor}) é imune ao efeito
 * dele e corta pela metade o dano do elemento; a mordida também aplica o efeito.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class GhostDragonEvents {
    public static final TagKey<Item> ARMOR_SET = TagKey.create(Registries.ITEM, PoisonDragons.id("ghost_scale_armor"));

    private GhostDragonEvents() {
    }

    public static boolean isElementDamage(DamageSource source) {
        return source.is(PDDamageTypes.DRAGON_GHOST);
    }

    public static boolean hasFullArmor(LivingEntity entity) {
        return ItemVariantScaleArmor.hasFullSet(entity, ARMOR_SET);
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect() == PDEffects.HAUNTING.get() && hasFullArmor(event.getEntity())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && event.getSlot().getType() == EquipmentSlot.Type.ARMOR && entity.hasEffect(PDEffects.HAUNTING.get())
                && hasFullArmor(entity)) {
            entity.removeEffect(PDEffects.HAUNTING.get());
        }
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
        } else if (source.getDirectEntity() instanceof EntityGhostDragon dragon) {
            GhostBreathEffects.applyEffect(target, dragon, 20 * dragon.getDragonStage());
        }
    }

    /** Uma em cada quatro flechas passa direto pelo corpo de um dragão fantasma. O sorteio é da flecha, não do tique. */
    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof AbstractArrow arrow && event.getRayTraceResult() instanceof EntityHitResult hit
                && hit.getEntity() instanceof EntityGhostDragon dragon && !dragon.isModelDead() && passesThrough(arrow, dragon)) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        }
    }

    public static boolean passesThrough(AbstractArrow arrow, EntityGhostDragon dragon) {
        return ((arrow.getUUID().getLeastSignificantBits() ^ dragon.getId() * 0x9E3779B97F4A7C15L) >>> 40 & 3L) == 0L;
    }
}
