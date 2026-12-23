package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Set;

/**
 * Aplica o ciclo de {@link DragonElement}:
 * <ul>
 *     <li>sopro de dragão em dragão: x{@code elementAdvantage} quando o elemento do sopro vence o do alvo, dividido
 *     quando o alvo vence o sopro;</li>
 *     <li>espada de osso de dragão em dragão que o elemento dela vence: o dano a mais somado ao golpe, numa conta só.
 *     As espadas do Ice and Fire tentam isso com um segundo golpe, que a invulnerabilidade de meio segundo engole
 *     quando o primeiro já foi forte; aqui o bônus anunciado vale sempre;</li>
 *     <li>no tooltip das seis espadas, contra quem cada uma é forte.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class ElementCycleEvents {
    public static final float SOAKED_LIGHTNING = 1.5F;

    private ElementCycleEvents() {
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        DragonElement defender = DragonElement.of(target);
        if (defender == null || target.level().isClientSide) {
            return;
        }
        event.setAmount(event.getAmount() * multiplier(event.getSource(), defender));
    }

    /** Raio em quem está encharcado (dragão ou não) dói 50% a mais. */
    @SubscribeEvent
    public static void onSoakedHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (!target.level().isClientSide && target.hasEffect(com.glitchcat.poisondragons.registry.PDEffects.SOAKED.get())
                && (event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_LIGHTNING) || DragonElement.ofDamage(event.getSource()) == DragonElement.LIGHTNING)) {
            event.setAmount(event.getAmount() * SOAKED_LIGHTNING);
        }
    }

    /** Quanto um dano vale contra um dragão do elemento {@code defender}. */
    public static float multiplier(DamageSource source, DragonElement defender) {
        float result = 1.0F;
        DragonElement breath = DragonElement.ofDamage(source);
        if (breath != null) {
            float advantage = PDConfig.ELEMENT_ADVANTAGE.get().floatValue();
            if (breath.beats(defender)) {
                result *= advantage;
            } else if (defender.beats(breath)) {
                result /= advantage;
            }
        }
        return result;
    }

    /** Somado em {@link #onSwordHit}, para os GameTests e para quem quiser saber o bônus. */
    public static float swordBonus(ItemStack weapon, DragonElement defender) {
        DragonElement sword = DragonElement.ofBoneSword(weapon);
        return sword != null && sword.beats(defender) && PDConfig.ELEMENT_WEAPONS.get() ? sword.swordBonus : 0.0F;
    }

    @SubscribeEvent
    public static void onSwordHit(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        LivingEntity target = event.getEntity();
        DragonElement defender = DragonElement.of(target);
        if (defender == null || target.level().isClientSide || !(source.getEntity() instanceof LivingEntity attacker)
                || source.getDirectEntity() != attacker || source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) {
            return;
        }
        float bonus = swordBonus(attacker.getMainHandItem(), defender);
        if (bonus > 0.0F) {
            event.setAmount(event.getAmount() + bonus);
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        DragonElement sword = DragonElement.ofBoneSword(event.getItemStack());
        if (sword == null) {
            return;
        }
        Set<DragonElement> strong = sword.strongAgainst();
        // as do Ice and Fire já dizem contra quem são fortes entre fogo, gelo e raio; aqui entram só os novos
        boolean native_ = sword.ordinal() <= DragonElement.LIGHTNING.ordinal();
        if (native_) {
            strong.removeIf(e -> e.ordinal() <= DragonElement.LIGHTNING.ordinal());
        }
        if (strong.isEmpty()) {
            return;
        }
        List<Component> lines = event.getToolTip();
        int at = Math.min(lines.size(), native_ ? 3 : 2);
        lines.add(at, Component.translatable("poisondragons.element.sword_bonus", (int) sword.swordBonus, names(strong))
                .withStyle(ChatFormatting.GREEN));
    }

    /** "Dragões de Raio e Dragões de Sculk". */
    public static MutableComponent names(Set<DragonElement> elements) {
        MutableComponent out = Component.empty();
        int i = 0;
        for (DragonElement e : elements) {
            if (i > 0) {
                out.append(Component.translatable(i == elements.size() - 1 ? "poisondragons.element.and" : "poisondragons.element.comma"));
            }
            out.append(Component.translatable(e.nameKey()));
            i++;
        }
        return out;
    }
}
