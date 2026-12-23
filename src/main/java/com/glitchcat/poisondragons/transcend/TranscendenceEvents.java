package com.glitchcat.poisondragons.transcend;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonCharge;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.entity.DragonElement;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;

/**
 * O que um dragão transcendido faz fora do sopro: os +75% do estágio 7, o medo em volta dele, os poderes passivos
 * ({@link AscendedPowers}) e o troco em quem o ataca de perto.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class TranscendenceEvents {
    /** Os atributos que crescem no estágio 7 e o identificador do modificador de cada um. */
    private static final Map<Attribute, UUID> STATS = Map.of(
            Attributes.MAX_HEALTH, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007001"),
            Attributes.ATTACK_DAMAGE, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007002"),
            Attributes.ARMOR, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007003"),
            Attributes.ARMOR_TOUGHNESS, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007004"),
            Attributes.MOVEMENT_SPEED, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007005"),
            Attributes.FOLLOW_RANGE, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007006"),
            Attributes.KNOCKBACK_RESISTANCE, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007007"));
    /** Os mesmos atributos, para o bônus da categoria genética. */
    private static final Map<Attribute, UUID> RANK_STATS = Map.of(
            Attributes.MAX_HEALTH, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007011"),
            Attributes.ATTACK_DAMAGE, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007012"),
            Attributes.ARMOR, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007013"),
            Attributes.ARMOR_TOUGHNESS, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007014"),
            Attributes.MOVEMENT_SPEED, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007015"),
            Attributes.FOLLOW_RANGE, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007016"),
            Attributes.KNOCKBACK_RESISTANCE, UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007017"));
    private static final UUID SPILL = UUID.fromString("7d1e5a40-1c22-4b8e-8f0b-0c7a75007008");

    private TranscendenceEvents() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) {
            return;
        }
        if (event.getEntity() instanceof EntityDragonBase dragon) {
            dragon.goalSelector.addGoal(1, new Fear.Flee(dragon));
        } else if (event.getEntity() instanceof EntityDragonCharge charge && !event.loadedFromDisk() && charge.getOwner() instanceof EntityDragonBase dragon) {
            // a carga dos dragões do Ice and Fire: troca pela da forma, na mesma direção
            Ascension form = Transcendence.form(dragon);
            if (form != null) {
                event.setCanceled(true);
                AscendedBreath.charge(form, dragon, charge.position(), new Vec3(charge.xPower, charge.yPower, charge.zPower));
            }
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof EntityDragonBase dragon) || dragon.level().isClientSide || dragon.tickCount % Fear.PERIOD != 0) {
            return;
        }
        updateStats(dragon);
        Ascension form = Transcendence.form(dragon);
        if (form == null || dragon.isModelDead()) {
            return;
        }
        if (PDConfig.STAGE_SEVEN_FEAR.get() && Transcendence.isStageSeven(dragon)) {
            Fear.radiate(dragon);
        }
        AscendedPowers.tick(form, dragon);
    }

    /**
     * Põe ou tira o bônus da categoria genética e os +75% do estágio 7, mantendo a fração da vida. Os modificadores são salvos com o dragão: sem isso, a
     * vida acima do normal seria cortada cada vez que o mundo abrisse.
     */
    public static void updateStats(EntityDragonBase dragon) {
        double bonus = Transcendence.isStageSeven(dragon) ? PDConfig.STAGE_SEVEN_BONUS.get() : 0.0D;
        float before = dragon.getMaxHealth();
        boolean changed = false;
        for (Map.Entry<Attribute, UUID> stat : STATS.entrySet()) {
            changed |= set(dragon.getAttribute(stat.getKey()), stat.getValue(), "pd_stage_seven", bonus, AttributeModifier.Operation.MULTIPLY_TOTAL);
        }
        double rank = rankBonus(dragon);
        for (Map.Entry<Attribute, UUID> stat : RANK_STATS.entrySet()) {
            changed |= set(dragon.getAttribute(stat.getKey()), stat.getValue(), "pd_rank", rank, AttributeModifier.Operation.MULTIPLY_TOTAL);
        }
        // o jogo não conta armadura acima de 30: o que passaria disso vira resistência da armadura
        AttributeInstance armor = dragon.getAttribute(Attributes.ARMOR);
        double spill = 0.0D;
        if (bonus > 0.0D && armor != null && Attributes.ARMOR instanceof RangedAttribute range) {
            double base = Math.min(range.getMaxValue(), armor.getBaseValue());
            spill = Math.max(0.0D, Math.min(20.0D, (base * (1.0D + bonus) * (1.0D + rank) - range.getMaxValue()) / 2.0D));
        }
        set(dragon.getAttribute(Attributes.ARMOR_TOUGHNESS), SPILL, "pd_stage_seven_spill", spill, AttributeModifier.Operation.ADDITION);
        if (changed && before > 0.0F && dragon.getMaxHealth() != before) {
            dragon.setHealth(dragon.getHealth() * dragon.getMaxHealth() / before);
        }
    }

    /** Quanto a categoria genética soma a todos os atributos (0,055 num Alfa). */
    public static double rankBonus(EntityDragonBase dragon) {
        DragonGenome g = DragonGenetics.genomeOf(dragon);
        return g == null || !PDConfig.MORPHOLOGY_AFFECTS_STATS.get() ? 0.0D : g.rank().stats;
    }

    private static boolean set(AttributeInstance attr, UUID id, String name, double value, AttributeModifier.Operation op) {
        if (attr == null) {
            return false;
        }
        AttributeModifier current = attr.getModifier(id);
        if (current == null ? value == 0.0D : Math.abs(current.getAmount() - value) < 1.0E-3D) {
            return false;
        }
        if (current != null) {
            attr.removeModifier(id);
        }
        if (value != 0.0D) {
            attr.addPermanentModifier(new AttributeModifier(id, name, value, op));
        }
        return true;
    }

    /** O Dragão do Vazio vira sombra e o golpe passa por ele. */
    @SubscribeEvent
    public static void onAttack(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getEntity() instanceof EntityDragonBase dragon && !dragon.level().isClientSide && event.getSource().getEntity() != null
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && !dragon.isModelDead()
                && Transcendence.form(dragon) == Ascension.VOID && AscendedPowers.shade(dragon, event.getSource().getEntity())) {
            event.setCanceled(true);
        }
    }

    /** O sopro não sai de um atributo: cresce aqui, com o resto. */
    @SubscribeEvent
    public static void onBreathDamage(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (event.getEntity().level().isClientSide || DragonElement.ofDamage(source) == null) {
            return;
        }
        EntityDragonBase dragon = source.getDirectEntity() instanceof EntityDragonBase d ? d
                : source.getEntity() instanceof EntityDragonBase d ? d : null;
        if (dragon != null) {
            double seven = Transcendence.isStageSeven(dragon) ? PDConfig.STAGE_SEVEN_BONUS.get() : 0.0D;
            event.setAmount((float) (event.getAmount() * (1.0D + seven) * (1.0D + rankBonus(dragon))));
        }
    }

    /** Quem está com medo não ataca ninguém. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() != null && event.getEntity() instanceof EntityDragonBase dragon && !dragon.level().isClientSide && Fear.isAfraid(dragon)) {
            event.setCanceled(true);
        }
    }

    /** A mordida leva o efeito da forma, e bater de perto num dragão transcendido tem o mesmo troco, mais curto. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0.0F || !(source.getDirectEntity() instanceof LivingEntity attacker)
                || attacker != source.getEntity() || DragonElement.ofDamage(source) != null) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (attacker instanceof EntityDragonBase dragon) {
            Ascension form = Transcendence.form(dragon);
            if (form != null) {
                AscendedBreath.afflict(form, target, dragon, 1, 160);
            }
        }
        if (target instanceof EntityDragonBase dragon && !dragon.isModelDead()) {
            Ascension form = Transcendence.form(dragon);
            if (form != null && AscendedBreath.canHit(dragon, attacker)) {
                AscendedBreath.afflict(form, attacker, dragon, 1, 80);
            }
        }
    }
}
