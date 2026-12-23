package com.glitchcat.poisondragons.alloy;

import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.item.DragonsteelHits;
import com.glitchcat.poisondragons.registry.PDItems;
import com.glitchcat.poisondragons.transcend.AscendedBreath;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.transcend.Transcendence;
import com.github.alexthe666.iceandfire.IafConfig;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.props.EntityDataProvider;
import com.github.alexthe666.iceandfire.event.ServerEvents;
import com.github.alexthe666.iceandfire.item.DragonsteelArmorMaterial;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.TierSortingRegistry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Liga da Transcendência: netherita + aço dracônico de um elemento, forjada com o coração de dragão do mesmo elemento na
 * forja dele, enquanto um dragão TRANSCENDIDO desse elemento sopra nela. Uma liga por forma ({@link Ascension}).
 * <ul>
 *     <li>Ferramentas: o tier fica acima do aço dracônico (dano +5, 9600 usos) e minera tudo o que ele minera.</li>
 *     <li>Armadura: +1 de proteção por peça e +1 de resistência sobre o aço dracônico, 0,15 de firmeza contra empurrão
 *     por peça (a netherita dá 0,1) e a proteção contra sopro do aço dracônico.</li>
 *     <li>Tudo é à prova de fogo e lava, como a netherita.</li>
 *     <li>O golpe junta o do aço dracônico do elemento com um nível do efeito da forma transcendida.</li>
 * </ul>
 */
public final class TranscendenceAlloy {
    public static final String PREFIX = "transcendence_alloy_";
    /** Dano somado pelo tier (aço dracônico: 21). */
    public static final float ATTACK_BONUS = 26.0F;
    public static final int USES = 9600;
    public static final float SPEED = 12.0F;
    public static final float KNOCKBACK_RESISTANCE = 0.15F;
    /** Quanto dura o efeito da forma que o golpe aplica (ticks). */
    public static final int AFFLICT_TICKS = 100;
    /** Até onde a forja procura o dragão transcendido que sopra nela. */
    public static final double FORGE_REACH = 32.0D;

    private static final int RECHECK_TICKS = 10;
    /** Por mundo e forja: {quando olhou, forma, achou (1) ou não (0)}. */
    private static final Map<Level, Map<BlockPos, long[]>> CACHE = new WeakHashMap<>();
    private static final Map<Ascension, Tier> TIERS = new EnumMap<>(Ascension.class);
    private static final Map<Ascension, DragonsteelArmorMaterial> ARMOR = new EnumMap<>(Ascension.class);

    static {
        for (Ascension form : Ascension.values()) {
            List<Object> after = new ArrayList<>(List.of(Tiers.NETHERITE));
            for (ModDragon d : ModDragon.values()) {
                after.add(PoisonDragons.id("dragonsteel_tier_" + d.id));
            }
            TIERS.put(form, TierSortingRegistry.registerTier(new ForgeTier(4, USES, SPEED, ATTACK_BONUS, 15,
                            BlockTags.create(PoisonDragons.id("needs_transcendence_alloy_tool")), () -> Ingredient.of(ingot(form))),
                    PoisonDragons.id(PREFIX + "tier_" + form.id), after, List.of()));
            ARMOR.put(form, armorMaterial(form));
        }
    }

    private TranscendenceAlloy() {
    }

    public static Tier tier(Ascension form) {
        return TIERS.get(form);
    }

    public static DragonsteelArmorMaterial armor(Ascension form) {
        return ARMOR.get(form);
    }

    public static ItemStack ingot(Ascension form) {
        return new ItemStack(PDItems.alloy(form).ingot().get());
    }

    /** O dragão deste mod do elemento da forma, ou null se o elemento é do próprio Ice and Fire. */
    @Nullable
    public static ModDragon modDragon(Ascension form) {
        return ModDragon.of(form.type);
    }

    /** O modelo vestido do aço dracônico que a armadura usa. */
    public static ModDragon.Base modelBase(Ascension form) {
        ModDragon d = modDragon(form);
        if (d != null) {
            return d.base;
        }
        return switch (form.type) {
            case "ice" -> ModDragon.Base.ICE;
            case "lightning" -> ModDragon.Base.LIGHTNING;
            default -> ModDragon.Base.FIRE;
        };
    }

    /** Os números do aço dracônico (lidos do IafConfig) um pouco acima, mais a firmeza da netherita. */
    private static DragonsteelArmorMaterial armorMaterial(Ascension form) {
        return new DragonsteelArmorMaterial("poisondragons:" + PREFIX + form.id, (int) (0.024D * IafConfig.dragonsteelBaseDurabilityEquipment),
                new int[]{IafConfig.dragonsteelBaseArmor - 5, IafConfig.dragonsteelBaseArmor - 2, IafConfig.dragonsteelBaseArmor + 1, IafConfig.dragonsteelBaseArmor - 4},
                30, SoundEvents.ARMOR_EQUIP_NETHERITE, IafConfig.dragonsteelBaseArmorToughness + 1.0F) {
            @Override
            public int getDefenseForType(@NotNull ArmorItem.Type type) {
                int base = IafConfig.dragonsteelBaseArmor + 1;
                return switch (type) {
                    case BOOTS -> base - 6;
                    case LEGGINGS -> base - 3;
                    case CHESTPLATE -> base;
                    case HELMET -> base - 5;
                };
            }

            @Override
            public float getToughness() {
                return IafConfig.dragonsteelBaseArmorToughness + 1.0F;
            }

            @Override
            public float getKnockbackResistance() {
                return KNOCKBACK_RESISTANCE;
            }

            @Override
            public int getDurabilityForType(@NotNull ArmorItem.Type type) {
                return (int) (super.getDurabilityForType(type) * 1.2D);
            }

            @Override
            public @NotNull Ingredient getRepairIngredient() {
                return Ingredient.of(ingot(form));
            }
        };
    }

    // ------------------------------------------------------------------------------------------------ golpe

    /** O golpe da liga: o do aço dracônico do elemento e um nível do efeito da forma. */
    public static void hit(Ascension form, LivingEntity target, LivingEntity attacker) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        ModDragon dragon = modDragon(form);
        if (dragon != null) {
            DragonsteelHits.hit(dragon, target, attacker);
        } else {
            nativeHit(level, form.type, target, attacker);
        }
        if (target.isAlive()) {
            AscendedBreath.afflict(form, target, null, 1, AFFLICT_TICKS);
        }
    }

    /** O mesmo que o aço dracônico de fogo, gelo e raio faz no Ice and Fire (e as mesmas opções de config). */
    private static void nativeHit(ServerLevel level, String type, LivingEntity target, LivingEntity attacker) {
        switch (type) {
            case "fire" -> {
                if (IafConfig.dragonWeaponFireAbility) {
                    target.setSecondsOnFire(15);
                }
            }
            case "ice" -> {
                if (IafConfig.dragonWeaponIceAbility) {
                    EntityDataProvider.getCapability(target).ifPresent(data -> data.frozenData.setFrozen(target, 300));
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2));
                }
            }
            default -> {
                boolean full = !(attacker instanceof Player) || attacker.attackAnim <= 0.2F;
                if (IafConfig.dragonWeaponLightningAbility && full) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt != null) {
                        bolt.getTags().add(ServerEvents.BOLT_DONT_DESTROY_LOOT);
                        bolt.getTags().add(attacker.getStringUUID());
                        bolt.moveTo(target.position());
                        level.addFreshEntity(bolt);
                    }
                }
            }
        }
        target.knockback(1.0D, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
    }

    public static Component tooltip(Ascension form) {
        return Component.translatable("poisondragons.alloy.hit." + form.id).withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    // ------------------------------------------------------------------------------------------------ forja

    /** A pilha na entrada da forja é a mescla de alguma liga (então a receita pede o sopro transcendido). */
    @Nullable
    public static Ascension blendForm(ItemStack stack) {
        return stack.getItem() instanceof ItemAlloyBlend blend ? blend.form() : null;
    }

    /**
     * Se a forja em {@code pos} pode forjar a liga dessa forma agora: um dragão transcendido dela está soprando por perto.
     * Sem a opção da config, qualquer sopro do elemento serve.
     */
    public static boolean canForge(Level level, BlockPos pos, Ascension form) {
        if (!PDConfig.ALLOY_NEEDS_TRANSCENDED_BREATH.get()) {
            return true;
        }
        // a forja pergunta a cada tique: a busca vale por meio segundo
        long now = level.getGameTime();
        long[] c = CACHE.computeIfAbsent(level, l -> new HashMap<>()).computeIfAbsent(pos.immutable(), p -> new long[]{Long.MIN_VALUE, -1, 0});
        if (now - c[0] < RECHECK_TICKS && c[1] == form.ordinal()) {
            return c[2] == 1;
        }
        boolean found = !level.getEntitiesOfClass(EntityDragonBase.class, new AABB(pos).inflate(FORGE_REACH),
                d -> d.isAlive() && d.isBreathingFire() && Transcendence.form(d) == form).isEmpty();
        c[0] = now;
        c[1] = form.ordinal();
        c[2] = found ? 1 : 0;
        return found;
    }

    /** Para as forjas: falso se a entrada é uma mescla e não há dragão transcendido dela soprando. */
    public static boolean allowsSmelting(Level level, BlockPos pos, ItemStack input) {
        Ascension form = blendForm(input);
        return form == null || canForge(level, pos, form);
    }
}
