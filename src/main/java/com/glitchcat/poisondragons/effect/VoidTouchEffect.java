package com.glitchcat.poisondragons.effect;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Toque do Vazio, do dragão do End: quem o tem não consegue se teletransportar (pérola, fruta do coro, os saltos dos
 * endermen) e se cura pela metade.
 */
public class VoidTouchEffect extends MobEffect {
    public static final int COLOR = 0xB23FE0;
    public static final float HEALING = 0.5F;

    public VoidTouchEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    @Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void onHeal(LivingHealEvent event) {
            if (event.getEntity().hasEffect(PDEffects.VOID_TOUCH.get())) {
                event.setAmount(event.getAmount() * HEALING);
            }
        }

        @SubscribeEvent
        public static void onPearl(EntityTeleportEvent.EnderPearl event) {
            hold(event);
        }

        @SubscribeEvent
        public static void onChorus(EntityTeleportEvent.ChorusFruit event) {
            hold(event);
        }

        @SubscribeEvent
        public static void onEnder(EntityTeleportEvent.EnderEntity event) {
            hold(event);
        }

        /** Os comandos ({@code TeleportCommand}, {@code SpreadPlayersCommand}) continuam valendo. */
        private static void hold(EntityTeleportEvent event) {
            Entity e = event.getEntity();
            if (e instanceof LivingEntity living && living.hasEffect(PDEffects.VOID_TOUCH.get())) {
                event.setCanceled(true);
            }
        }
    }
}
