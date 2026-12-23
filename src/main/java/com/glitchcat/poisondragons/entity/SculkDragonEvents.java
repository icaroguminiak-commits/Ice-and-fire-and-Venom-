package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.item.ItemVariantScaleArmor;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Eventos do dragão de sculk:
 * <ul>
 *     <li>o conjunto completo de escamas de sculk ({@code #poisondragons:sculk_scale_armor}) é imune à Escuridão, corta
 *     pela metade o dano sônico e abafa os passos: sensores de sculk, o Warden e o dragão dormindo não os ouvem;</li>
 *     <li>a mordida do dragão de sculk também escurece a visão.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class SculkDragonEvents {
    private SculkDragonEvents() {
    }

    public static boolean isSonicDamage(DamageSource source) {
        return source.is(PDDamageTypes.DRAGON_SONIC) || source.is(DamageTypes.SONIC_BOOM);
    }

    public static boolean hasFullSculkArmor(LivingEntity entity) {
        return ItemVariantScaleArmor.hasFullSet(entity, ItemVariantScaleArmor.SCULK_SET);
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect() == MobEffects.DARKNESS && hasFullSculkArmor(event.getEntity())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && event.getSlot().getType() == EquipmentSlot.Type.ARMOR && entity.hasEffect(MobEffects.DARKNESS)
                && hasFullSculkArmor(entity)) {
            entity.removeEffect(MobEffects.DARKNESS);
        }
    }

    /** Passos, quedas e nado de quem veste o conjunto completo não viram vibração. */
    @SubscribeEvent
    public static void onVibration(VanillaGameEvent event) {
        GameEvent kind = event.getVanillaEvent();
        if ((kind == GameEvent.STEP || kind == GameEvent.HIT_GROUND || kind == GameEvent.SWIM || kind == GameEvent.SPLASH)
                && event.getCause() instanceof LivingEntity living && hasFullSculkArmor(living)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        DamageSource source = event.getSource();
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getAmount() <= 0.0F) {
            return;
        }
        if (isSonicDamage(source)) {
            if (hasFullSculkArmor(target)) {
                event.setAmount(event.getAmount() * 0.5F);
            }
        } else if (source.getDirectEntity() instanceof EntitySculkDragon dragon) {
            int duration = PDConfig.DARKNESS_DURATION_PER_STAGE.get() * dragon.getDragonStage() / 2;
            if (duration > 0) {
                target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, Math.max(60, duration), 0), dragon);
            }
        }
    }
}
