package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.item.ItemVariantScaleArmor;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.effect.WindsweptEffect;
import net.minecraft.tags.DamageTypeTags;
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
 * Eventos do dragão de vento: o conjunto completo de escamas ({@code #poisondragons:wind_scale_armor}) é imune ao efeito
 * dele e corta pela metade o dano do elemento; a mordida também aplica o efeito.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class WindDragonEvents {
    public static final TagKey<Item> ARMOR_SET = TagKey.create(Registries.ITEM, PoisonDragons.id("wind_scale_armor"));

    private WindDragonEvents() {
    }

    public static boolean isElementDamage(DamageSource source) {
        return source.is(PDDamageTypes.DRAGON_WIND);
    }

    public static boolean hasFullArmor(LivingEntity entity) {
        return ItemVariantScaleArmor.hasFullSet(entity, ARMOR_SET);
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect() == PDEffects.WINDSWEPT.get() && hasFullArmor(event.getEntity())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && event.getSlot().getType() == EquipmentSlot.Type.ARMOR && entity.hasEffect(PDEffects.WINDSWEPT.get())
                && hasFullArmor(entity)) {
            entity.removeEffect(PDEffects.WINDSWEPT.get());
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getAmount() <= 0.0F) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.IS_FALL) && target.hasEffect(PDEffects.WINDSWEPT.get())) {
            event.setAmount(event.getAmount() * WindsweptEffect.FALL_DAMAGE);
        }
        if (isElementDamage(source)) {
            if (hasFullArmor(target)) {
                event.setAmount(event.getAmount() * 0.5F);
            }
        } else if (source.getDirectEntity() instanceof EntityWindDragon dragon) {
            WindBreathEffects.applyEffect(target, dragon, 20 * dragon.getDragonStage());
        }
    }
}
