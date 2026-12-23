package com.glitchcat.poisondragons.client.gear;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.PDClientConfig;
import com.glitchcat.poisondragons.client.compat.SwordAnimations;
import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/**
 * SÓ CLIENTE. As espadas de dragão em movimento: cada golpe deixa no ar um rastro do elemento ({@link SwordSlash}), o corpo faz
 * um golpe próprio (com o Player Animator, {@link SwordAnimations}) e, paradas, elas soltam faíscas do elemento.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID, value = Dist.CLIENT)
public final class SwordEffects {
    /** Mods de combate que já animam o golpe inteiro: aí fica só o rastro. */
    private static final boolean BODY = ModList.get().isLoaded("playeranimator") && !ModList.get().isLoaded("bettercombat") && !ModList.get().isLoaded("epicfight");
    private static final double RANGE = 48.0D * 48.0D;

    private SwordEffects() {
    }

    public static void init() {
        if (BODY) {
            SwordAnimations.init();
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof AbstractClientPlayer player) || !PDClientConfig.SWORD_EFFECTS.get()) {
            return;
        }
        boolean swing = player.swinging && player.swingTime == 0;
        boolean idle = (player.tickCount + player.getId()) % 5 == 0;
        if (!swing && !idle || player.isSpectator() || player.isInvisible()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(player.position()) > RANGE) {
            return;
        }
        ItemStack held = swing ? player.getItemInHand(player.swingingArm) : player.getMainHandItem();
        GearLook look = held.getItem() instanceof SwordItem ? GearLook.of(held.getItem()) : null;
        if (look == null) {
            return;
        }
        if (swing) {
            if (player instanceof LocalPlayer && mc.gameMode != null && mc.gameMode.isDestroying()) {
                return;
            }
            swing(player, look);
        } else {
            idle(player, look, player == mc.player && mc.options.getCameraType().isFirstPerson());
        }
    }

    /** Um golpe: o rastro, as faíscas e o movimento do corpo, alternando o lado. */
    public static void swing(AbstractClientPlayer player, GearLook look) {
        int count = SwordAnimations.next(player);
        SwordSlash.spawn(player, look, count % 2 == 0);
        if (BODY) {
            SwordAnimations.play(player, look.element, count % 2 == 0);
        }
    }

    private static void idle(AbstractClientPlayer player, GearLook look, boolean firstPerson) {
        if (firstPerson) {
            return;
        }
        RandomSource r = player.getRandom();
        float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
        double side = player.getMainArm() == HumanoidArm.RIGHT ? -0.38D : 0.38D;
        Vec3 fwd = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw)), right = new Vec3(Mth.cos(yaw), 0.0D, Mth.sin(yaw));
        double along = 0.35D + r.nextDouble() * 1.1D;
        Vec3 at = player.position().add(right.scale(side)).add(fwd.scale(along)).add(0.0D, 0.75D + along * 0.45D, 0.0D);
        player.level().addParticle(spark(look, r), at.x, at.y, at.z, 0.0D, 0.01D, 0.0D);
    }

    static ParticleOptions spark(GearLook look, RandomSource r) {
        return look.form != null && r.nextInt(3) != 0 ? CorruptionParticleOptions.core(look.form.tint(r.nextFloat() * 1.9F), 0.07F) : look.element.spark.get();
    }
}
