package com.glitchcat.poisondragons.bench;

import com.github.alexthe666.iceandfire.item.ItemDragonEgg;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.GeneSampling;
import com.glitchcat.poisondragons.genetics.GeneTable;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.item.ItemGeneSyringe;
import com.glitchcat.poisondragons.item.ItemVariantEgg;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Incisões de DNA num ovo de dragão, feitas na bancada genética. Cada ovo aguenta sem risco de {@link #MIN} a {@link #MAX}
 * incisões: quanto mais genes com os dois alelos diferentes ele traz dos pais, mais resistente (o vigor dos híbridos).
 * Daí em diante cada incisão pode matá-lo, e a chance cresce. A conta fica no item e segue com o ovo se ele for colocado
 * no mundo e recolhido.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class EggSurgery {
    public static final int MIN = 2, MAX = 6;
    /** Limite de um ovo cujo genoma ainda não foi sorteado (os dos ninhos). */
    private static final int WILD = 3;
    private static final String KEY = "PoisonDragonsIncisions";

    private EggSurgery() {
    }

    public static boolean isEgg(ItemStack stack) {
        return stack.getItem() instanceof ItemVariantEgg || stack.getItem() instanceof ItemDragonEgg;
    }

    /** Quantas incisões o ovo aguenta sem risco, contando as que já levou. */
    public static int limit(ItemStack egg) {
        CompoundTag tag = egg.getTagElement(KEY);
        if (tag != null && tag.contains("Limit")) {
            return tag.getInt("Limit");
        }
        DragonGenome genome = GeneticsHooks.readStack(egg);
        return genome == null ? WILD : limit(genome);
    }

    public static int limit(DragonGenome genome) {
        int mixed = 0;
        for (GeneTable.Gene<?, ?> gene : GeneTable.GENES) {
            if (gene.group != GeneTable.Group.COLORS && gene.mixed(genome)) {
                mixed++;
            }
        }
        return Mth.clamp(MIN + (mixed + 1) / 2, MIN, MAX);
    }

    public static int done(ItemStack egg) {
        CompoundTag tag = egg.getTagElement(KEY);
        return tag == null ? 0 : tag.getInt("Done");
    }

    /** Incisões que ainda não trazem risco. */
    public static int safeLeft(ItemStack egg) {
        return Math.max(0, limit(egg) - done(egg));
    }

    /** Resistência que resta (0..1), depois de mais {@code extra} incisões. */
    public static float endurance(ItemStack egg, int extra) {
        return Mth.clamp((limit(egg) - done(egg) - extra) / (float) limit(egg), 0.0F, 1.0F);
    }

    /** Chance (0..1) de a próxima incisão matar o ovo. */
    public static float risk(ItemStack egg) {
        int over = done(egg) - limit(egg);
        return over < 0 ? 0.0F : Math.min(0.95F, 0.35F + 0.25F * over);
    }

    /** Faz a incisão no item. Devolve false se o ovo morreu (quem chama tira o item). */
    public static boolean inject(ItemStack egg, GeneSampling.Sample sample, RandomSource rand) {
        int limit = limit(egg), done = done(egg);
        if (rand.nextFloat() < risk(egg)) {
            return false;
        }
        DragonGenome genome = GeneticsHooks.readStack(egg);
        if (genome == null) {
            genome = wild(egg, rand);
        }
        GeneticsHooks.writeStack(egg, GeneSampling.inject(genome, sample, rand));
        CompoundTag tag = egg.getOrCreateTagElement(KEY);
        tag.putInt("Limit", limit);
        tag.putInt("Done", done + 1);
        return true;
    }

    /** O genoma de um ovo que ainda não tinha um (dos ninhos): o de um selvagem da cor dele. */
    private static DragonGenome wild(ItemStack egg, RandomSource rand) {
        if (egg.getItem() instanceof ItemVariantEgg item) {
            return WildGenomes.create(item.variant.dragonType(), item.variant.ordinal(), rand);
        }
        var type = ((ItemDragonEgg) egg.getItem()).type;
        return WildGenomes.create(type.dragonType.getName(), type.ordinal() % 4, rand);
    }

    /** Item -> ovo no mundo. */
    public static void toEntity(ItemStack stack, Entity egg) {
        CompoundTag tag = stack.getTagElement(KEY);
        if (tag != null) {
            egg.getPersistentData().put(KEY, tag.copy());
        }
    }

    /** Ovo no mundo -> item. */
    public static void toStack(Entity egg, ItemStack stack) {
        if (egg.getPersistentData().contains(KEY)) {
            stack.getOrCreateTag().put(KEY, egg.getPersistentData().getCompound(KEY).copy());
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().getTagElement(KEY) != null && isEgg(event.getItemStack())) {
            int limit = limit(event.getItemStack()), done = done(event.getItemStack());
            event.getToolTip().add(Component.translatable("poisondragons.bench.tooltip", done, limit).withStyle(done < limit ? ChatFormatting.GRAY : ChatFormatting.RED));
        }
    }

    /** A amostra de uma seringa cheia, ou null. */
    @Nullable
    public static GeneSampling.Sample sample(ItemStack stack) {
        return GeneSampling.Sample.load(stack.getTagElement(ItemGeneSyringe.SAMPLE));
    }
}
