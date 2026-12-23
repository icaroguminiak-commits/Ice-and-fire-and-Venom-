package com.glitchcat.poisondragons.genetics;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * Efeitos das mutações no servidor (ver {@link DragonMorphology}):
 * <ul>
 *     <li>velocidade: no chão pelas patas, voando pelas asas (o modificador troca quando o dragão decola ou pousa);</li>
 *     <li>mordida: cabeças extras e temperamentos;</li>
 *     <li>armadura: cromado e pelagem;</li>
 *     <li>pelagem: não congela em neve fofa;</li>
 *     <li>luminoso: com o mod Dynamic Lights (Tschipcraft, datapack), chama a função {@code place_light} todo tick na
 *     posição do dragão — a luz some sozinha no tick seguinte e acompanha o dragão.</li>
 * </ul>
 * Os modificadores são transitórios (não vão para o save) e são reaplicados aqui; desligar
 * {@code morphologyAffectsStats} na config remove tudo.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class MorphologyEvents {
    private static final UUID SPEED_ID = UUID.fromString("6b1f1c55-4d0a-4f33-9a52-61f0c1d0a001");
    private static final UUID ATTACK_ID = UUID.fromString("6b1f1c55-4d0a-4f33-9a52-61f0c1d0a002");
    private static final UUID ARMOR_ID = UUID.fromString("6b1f1c55-4d0a-4f33-9a52-61f0c1d0a003");
    private static final UUID TOUGHNESS_ID = UUID.fromString("6b1f1c55-4d0a-4f33-9a52-61f0c1d0a004");
    private static final UUID KNOCKBACK_ID = UUID.fromString("6b1f1c55-4d0a-4f33-9a52-61f0c1d0a005");
    private static final String DYNAMIC_LIGHTS = "dynamiclights";
    private static final ResourceLocation[] PLACE_LIGHT = new ResourceLocation[16];
    private static Boolean dynamicLightsLoaded;

    private MorphologyEvents() {
    }

    /** Quanto o voo sozinho acelera: a velocidade do dragão em relação à de base, com teto para ele ainda conseguir fazer curva. */
    public static double flightBoost(EntityDragonBase dragon) {
        AttributeInstance speed = dragon.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed == null || speed.getBaseValue() <= 0.0 ? 1.0 : Math.min(2.5, Math.max(1.0, speed.getValue() / speed.getBaseValue()));
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof EntityDragonBase dragon) || dragon.level().isClientSide) {
            return;
        }
        DragonGenome genome = DragonGenetics.genomeOf(dragon);
        DragonMorphology m = genome == null ? null : genome.morphology();
        boolean stats = m != null && PDConfig.MORPHOLOGY_AFFECTS_STATS.get() && dragon.isAlive();
        if (stats) {
            boolean flying = dragon.isFlying() || dragon.isHovering();
            set(dragon.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_ID, "pd_morph_speed",
                    (flying ? m.flightSpeedMultiplier() : m.groundSpeedMultiplier()) - 1.0, AttributeModifier.Operation.MULTIPLY_TOTAL);
            if (dragon.tickCount % 20 == 0) {
                set(dragon.getAttribute(Attributes.ATTACK_DAMAGE), ATTACK_ID, "pd_morph_attack", m.attackMultiplier() - 1.0,
                        AttributeModifier.Operation.MULTIPLY_TOTAL);
                set(dragon.getAttribute(Attributes.ARMOR), ARMOR_ID, "pd_morph_armor", m.armorBonus(), AttributeModifier.Operation.ADDITION);
                set(dragon.getAttribute(Attributes.ARMOR_TOUGHNESS), TOUGHNESS_ID, "pd_morph_toughness", m.armorToughness(),
                        AttributeModifier.Operation.ADDITION);
                set(dragon.getAttribute(Attributes.KNOCKBACK_RESISTANCE), KNOCKBACK_ID, "pd_morph_knockback", m.knockbackResistance(),
                        AttributeModifier.Operation.ADDITION);
            }
            if (m.freezeImmune() && dragon.getTicksFrozen() > 0) {
                dragon.setTicksFrozen(0);
            }
        } else if (dragon.tickCount % 20 == 0) {
            clear(dragon, Attributes.MOVEMENT_SPEED, SPEED_ID);
            clear(dragon, Attributes.ATTACK_DAMAGE, ATTACK_ID);
            clear(dragon, Attributes.ARMOR, ARMOR_ID);
            clear(dragon, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_ID);
            clear(dragon, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID);
        }
        if (m != null && m.lightLevel() > 0 && dragon.isAlive() && PDConfig.LUMINOUS_DYNAMIC_LIGHT.get() && dynamicLights()) {
            placeLight(dragon, m.lightLevel());
        }
    }

    /** Drusas de ametista tilintam quando o dragão apanha, como o bloco quando é atingido. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof EntityDragonBase dragon) || dragon.level().isClientSide || dragon.isSkeletal()) {
            return;
        }
        DragonGenome genome = DragonGenetics.genomeOf(dragon);
        if (genome == null || !genome.expressed || !genome.morphology().amethystBones()) {
            return;
        }
        float pitch = 0.5F + dragon.getRandom().nextFloat() * 1.2F;
        float volume = Math.min(2.5F, 0.8F + dragon.getDragonStage() * 0.3F);
        dragon.level().playSound(null, dragon.getX(), dragon.getY() + dragon.getBbHeight() * 0.6, dragon.getZ(),
                SoundEvents.AMETHYST_CLUSTER_HIT, dragon.getSoundSource(), volume, pitch);
        dragon.level().playSound(null, dragon.getX(), dragon.getY() + dragon.getBbHeight() * 0.6, dragon.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, dragon.getSoundSource(), volume, pitch * 0.9F);
    }

    private static void set(AttributeInstance attr, UUID id, String name, double value, AttributeModifier.Operation op) {
        if (attr == null) {
            return;
        }
        AttributeModifier current = attr.getModifier(id);
        if (Math.abs(value) < 1.0E-4) {
            if (current != null) {
                attr.removeModifier(id);
            }
            return;
        }
        if (current != null && Math.abs(current.getAmount() - value) < 1.0E-4 && current.getOperation() == op) {
            return;
        }
        if (current != null) {
            attr.removeModifier(id);
        }
        attr.addTransientModifier(new AttributeModifier(id, name, value, op));
    }

    private static void clear(EntityDragonBase dragon, Attribute attribute, UUID id) {
        AttributeInstance attr = dragon.getAttribute(attribute);
        if (attr != null && attr.getModifier(id) != null) {
            attr.removeModifier(id);
        }
    }

    private static boolean dynamicLights() {
        if (dynamicLightsLoaded == null) {
            dynamicLightsLoaded = ModList.get().isLoaded(DYNAMIC_LIGHTS);
        }
        return dynamicLightsLoaded;
    }

    /** Chama {@code dynamiclights:api/place_light/<nível>} no meio do corpo do dragão. */
    private static void placeLight(EntityDragonBase dragon, int level) {
        MinecraftServer server = dragon.getServer();
        if (server == null) {
            return;
        }
        if (PLACE_LIGHT[level] == null) {
            PLACE_LIGHT[level] = new ResourceLocation(DYNAMIC_LIGHTS, "api/place_light/" + level);
        }
        server.getFunctions().get(PLACE_LIGHT[level]).ifPresent(fn -> {
            Vec3 pos = dragon.position().add(0.0, Math.min(dragon.getBbHeight() * 0.5, 3.0), 0.0);
            CommandSourceStack source = dragon.createCommandSourceStack().withPosition(pos).withSuppressedOutput().withPermission(2);
            server.getFunctions().execute(fn, source);
        });
    }
}
