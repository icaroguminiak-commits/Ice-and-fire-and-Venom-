package com.glitchcat.poisondragons.genetics;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.github.alexthe666.iceandfire.enums.EnumDragonEgg;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.bench.EggSurgery;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityVariantEgg;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Pontos de integração da genética com o ciclo de vida dos dragões. Chamados pelos mixins (dragões nativos do Ice and
 * Fire) e diretamente pelos dragões deste mod.
 * <ol>
 *     <li>{@link #onEggCreated}: dois dragões cruzaram ({@code createEgg}); o ovo recebe o genoma do filhote.</li>
 *     <li>{@link #copyGenomeToStack} / {@link #copyGenomeFromStack}: o ovo vira item e volta a ser entidade.</li>
 *     <li>{@link #onEggHatched}: o ovo chocou; o dragão recebe o genoma do ovo.</li>
 * </ol>
 */
public final class GeneticsHooks {
    /** Chave do genoma no NBT de itens (ovos). */
    public static final String STACK_KEY = "PoisonDragonsGenome";

    private GeneticsHooks() {
    }

    public static String typeName(EntityDragonBase dragon) {
        return dragon.dragonType.getName();
    }

    /** Se filhotes desse tipo devem mostrar a textura procedural. */
    public static boolean expressesFor(String type) {
        return WildGenomes.alwaysExpressed(type) || PDConfig.NATIVE_DRAGON_GENETICS.get();
    }

    /**
     * Dois dragões cruzaram e {@code createEgg} devolveu {@code egg}. Calcula o genoma do filhote (mãe = a fêmea do
     * casal) e guarda no ovo. Para ovos nativos, troca a cor do ovo pela variante mais próxima da cor do filhote.
     */
    public static void onEggCreated(EntityDragonBase parent, EntityDragonBase mate, @Nullable Entity egg) {
        if (egg == null || parent.level().isClientSide) {
            return;
        }
        EntityDragonBase mother = parent.isMale() ? mate : parent;
        EntityDragonBase father = mother == parent ? mate : parent;
        int mutagen = Mutagen.consume(mother, father);
        DragonGenome child = Mutagen.withLuck(mutagen, () -> DragonGenome.cross(DragonGenetics.getOrCreate(mother), DragonGenetics.getOrCreate(father),
                parent.getRandom(), Mutagen.boost(PDConfig.MUTATION_CHANCE.get(), mutagen), Mutagen.boost(PDConfig.MORPH_MUTATION_CHANCE.get(), mutagen)));
        if (mutagen > 0 && parent.level() instanceof net.minecraft.server.level.ServerLevel level) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.WITCH, egg.getX(), egg.getY() + 0.5D, egg.getZ(), 12 * mutagen, 0.35D, 0.4D, 0.35D, 0.02D);
        }
        child.dragonType = typeName(parent);
        child.expressed = expressesFor(child.dragonType);
        child.motherName = mother.hasCustomName() ? mother.getCustomName().getString() : "";
        child.fatherName = father.hasCustomName() ? father.getCustomName().getString() : "";
        child.invalidate();
        DragonGenetics.set(egg, child);

        int nearest = WildGenomes.nearestVariant(child.dragonType, child.phenotype().primary());
        if (egg instanceof EntityVariantEgg variantEgg) {
            variantEgg.setVariant(nearest);
        } else if (egg instanceof EntityDragonEgg nativeEgg) {
            EnumDragonEgg current = nativeEgg.getEggType();
            int start = current.ordinal() - current.ordinal() % 4;
            if (start + nearest < EnumDragonEgg.values().length) {
                nativeEgg.setEggType(EnumDragonEgg.values()[start + nearest]);
            }
        }
        PoisonDragons.LOGGER.debug("Dragon egg bred: {} x {} -> {}", mother, father, child);
    }

    /** O ovo chocou: o dragão herda o genoma do ovo (se houver). Chamar antes de adicionar o dragão ao mundo. */
    public static void onEggHatched(Entity egg, EntityDragonBase dragon) {
        DragonGenetics.get(egg).ifPresent(g -> {
            DragonGenome copy = g.copy();
            copy.dragonType = typeName(dragon);
            DragonGenetics.set(dragon, copy);
        });
    }

    @Nullable
    public static DragonGenome readStack(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(STACK_KEY) ? DragonGenome.fromTag(tag.getCompound(STACK_KEY)) : null;
    }

    public static void writeStack(ItemStack stack, @Nullable DragonGenome genome) {
        if (genome == null) {
            if (stack.getTag() != null) {
                stack.getTag().remove(STACK_KEY);
            }
        } else {
            stack.getOrCreateTag().put(STACK_KEY, genome.save());
        }
    }

    /** O ovo (entidade) vai virar item: grava o genoma no item. */
    public static void copyGenomeToStack(Entity egg, ItemStack stack) {
        DragonGenetics.get(egg).ifPresent(g -> writeStack(stack, g));
        EggSurgery.toStack(egg, stack);
    }

    /** O item do ovo foi colocado no mundo: a entidade do ovo recebe o genoma guardado no item. */
    public static void copyGenomeFromStack(ItemStack stack, Entity egg) {
        DragonGenome g = readStack(stack);
        if (g != null) {
            DragonGenetics.set(egg, g);
        }
        EggSurgery.toEntity(stack, egg);
    }
}
