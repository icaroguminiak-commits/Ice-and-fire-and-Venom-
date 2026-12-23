package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.item.ItemVariantScaleArmor;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Eventos do veneno (barramento do Forge):
 * <ul>
 *     <li>quem veste as 4 peças de armadura de escamas de veneno ({@code #poisondragons:poison_scale_armor}) é imune a
 *     veneno e à Peçonha Dracônica;</li>
 *     <li>a mordida do dragão de veneno também envenena.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class PoisonDragonEvents {
    private PoisonDragonEvents() {
    }

    /** Veneno comum ou Peçonha Dracônica. */
    public static boolean isPoisonEffect(MobEffect effect) {
        return effect == MobEffects.POISON || effect == PDEffects.DRAGON_VENOM.get();
    }

    /** Dano do sopro/cargas do dragão de veneno ou da Peçonha Dracônica. */
    public static boolean isPoisonDamage(DamageSource source) {
        return source.is(PDDamageTypes.DRAGON_POISON) || source.is(PDDamageTypes.DRAGON_VENOM);
    }

    public static boolean hasFullPoisonArmor(LivingEntity entity) {
        return ItemVariantScaleArmor.hasFullSet(entity, ItemVariantScaleArmor.POISON_SET);
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (isPoisonEffect(event.getEffectInstance().getEffect()) && hasFullPoisonArmor(event.getEntity())) {
            event.setResult(Event.Result.DENY);
        }
    }

    /** Vestiu a última peça já envenenado: limpa o veneno na hora. */
    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && event.getSlot().getType() == EquipmentSlot.Type.ARMOR
                && (entity.hasEffect(MobEffects.POISON) || entity.hasEffect(PDEffects.DRAGON_VENOM.get())) && hasFullPoisonArmor(entity)) {
            entity.removeEffect(MobEffects.POISON);
            entity.removeEffect(PDEffects.DRAGON_VENOM.get());
        }
    }

    /** Mordida, cauda e asas do dragão de veneno (dano corpo a corpo do Ice and Fire) também aplicam a peçonha. */
    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.getDirectEntity() instanceof EntityPoisonDragon dragon && !isPoisonDamage(source) && event.getAmount() > 0.0F
                && !event.getEntity().level().isClientSide) {
            int stage = dragon.getDragonStage();
            PoisonBreathEffects.applyVenom(event.getEntity(), dragon, PDConfig.VENOM_DURATION_PER_STAGE.get() * stage / 2,
                    PoisonBreathEffects.venomAmplifier(stage));
        }
    }
}
