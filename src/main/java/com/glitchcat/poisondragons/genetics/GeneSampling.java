package com.glitchcat.poisondragons.genetics;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Coleta e transplante de genes com a seringa. Cada dragão aguenta {@link #SAFE} coletas na vida inteira; a seguinte
 * quebra o DNA dele e o mata ({@link #breakDown}). A conta fica nos dados persistentes do dragão, então vale também depois
 * de guardado no chifre ou de recarregar o mundo.
 */
public final class GeneSampling {
    /** Quantas amostras um dragão pode dar sem morrer. */
    public static final int SAFE = 3;
    private static final String TAKEN = "PoisonDragonsGeneSamples";

    private GeneSampling() {
    }

    /**
     * Um gene colhido: qual, e um genoma que só carrega aquele alelo (o resto é o padrão), para mostrar e transplantar.
     *
     * @param donor nome do doador
     */
    public record Sample(GeneTable.Gene<?, ?> gene, DragonGenome carrier, String donor) {
        public CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("Gene", gene.id);
            t.put("Carrier", carrier.saveGenes());
            t.putString("Donor", donor);
            return t;
        }

        @Nullable
        public static Sample load(@Nullable CompoundTag t) {
            GeneTable.Gene<?, ?> gene = t == null ? null : GeneTable.byId(t.getString("Gene"));
            return gene == null ? null : new Sample(gene, DragonGenome.fromTag(t.getCompound("Carrier")), t.getString("Donor"));
        }
    }

    public static int taken(Entity dragon) {
        return dragon.getPersistentData().getInt(TAKEN);
    }

    /** Coletas que ainda não matam. */
    public static int left(Entity dragon) {
        return Math.max(0, SAFE - taken(dragon));
    }

    public static void setTaken(Entity dragon, int count) {
        dragon.getPersistentData().putInt(TAKEN, Math.max(0, count));
    }

    /**
     * Um gene ao acaso. Sorteia dois candidatos e fica com o que é mutação, se só um for: assim as raridades aparecem um
     * pouco mais do que apareceriam num sorteio cego entre os trinta e tantos genes.
     */
    public static Sample draw(DragonGenome genome, String donor, RandomSource rand) {
        List<GeneTable.Gene<?, ?>> genes = GeneTable.GENES;
        GeneTable.Gene<?, ?> gene = genes.get(rand.nextInt(genes.size()));
        int allele = rand.nextInt(2);
        if (gene.alleleRarity(genome, allele) == null) {
            GeneTable.Gene<?, ?> other = genes.get(rand.nextInt(genes.size()));
            int second = rand.nextInt(2);
            if (other.alleleRarity(genome, second) != null) {
                gene = other;
                allele = second;
            }
        }
        return of(gene, genome, allele, donor);
    }

    public static Sample of(GeneTable.Gene<?, ?> gene, DragonGenome genome, int allele, String donor) {
        DragonGenome carrier = new DragonGenome();
        carrier.dragonType = genome.dragonType;
        gene.transplant(genome, allele, carrier, 0);
        gene.transplant(genome, allele, carrier, 1);
        return new Sample(gene, carrier, donor);
    }

    /** O genoma com o gene da amostra no lugar de um dos dois alelos (sorteado). O original não muda. */
    public static DragonGenome inject(DragonGenome genome, Sample sample, RandomSource rand) {
        DragonGenome out = DragonGenome.fromTag(genome.save());
        int slot = rand.nextInt(2);
        sample.gene().transplant(sample.carrier(), 0, out, slot);
        if (WildGenomes.SCULK.equals(out.dragonType) && out.covering[slot] == Covering.SCALES) {
            out.covering[slot] = Covering.SCULK; // no dragão de sculk, o sculk faz as vezes das escamas
        }
        out.expressed = true;
        out.invalidate();
        return out;
    }

    /** A coleta que passa da conta: o DNA se desfaz e o dragão morre, qualquer que seja a vida ou a armadura. */
    public static void breakDown(EntityDragonBase dragon, Player culprit) {
        dragon.invulnerableTime = 0;
        dragon.hurt(PDDamageTypes.source(dragon.level(), PDDamageTypes.DNA_BREAKDOWN, null, culprit), Float.MAX_VALUE);
        if (dragon.isAlive() && dragon.getHealth() > 0.0F) {
            dragon.setHealth(0.0F);
            dragon.die(PDDamageTypes.source(dragon.level(), PDDamageTypes.DNA_BREAKDOWN, null, culprit));
        }
    }
}
