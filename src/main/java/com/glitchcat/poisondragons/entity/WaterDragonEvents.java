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
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Eventos do dragão de água: o conjunto completo de escamas ({@code #poisondragons:water_scale_armor}) é imune a
 * Encharcado, corta pela metade o dano do elemento e deixa respirar embaixo d’água; a mordida também encharca.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class WaterDragonEvents {
    public static final TagKey<Item> ARMOR_SET = TagKey.create(Registries.ITEM, PoisonDragons.id("water_scale_armor"));

    private WaterDragonEvents() {
    }

    public static boolean isElementDamage(DamageSource source) {
        return source.is(PDDamageTypes.DRAGON_WATER);
    }

    public static boolean hasFullArmor(LivingEntity entity) {
        return ItemVariantScaleArmor.hasFullSet(entity, ARMOR_SET);
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect() == PDEffects.SOAKED.get() && hasFullArmor(event.getEntity())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && event.getSlot().getType() == EquipmentSlot.Type.ARMOR && entity.hasEffect(PDEffects.SOAKED.get())
                && hasFullArmor(entity)) {
            entity.removeEffect(PDEffects.SOAKED.get());
        }
    }

    /** A cada 2 s, quem veste o conjunto e está submerso ganha 15 s de Respiração Aquática (sem partículas). */
    @SubscribeEvent
    public static void onLivingTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.tickCount % 40 == 0 && !entity.level().isClientSide && entity.isEyeInFluid(net.minecraft.tags.FluidTags.WATER)
                && hasFullArmor(entity)) {
            entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 300, 0, true, false, true));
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
        } else if (source.getDirectEntity() instanceof EntityWaterDragon dragon) {
            WaterBreathEffects.applyEffect(target, dragon, 20 * dragon.getDragonStage());
        }
    }
}
