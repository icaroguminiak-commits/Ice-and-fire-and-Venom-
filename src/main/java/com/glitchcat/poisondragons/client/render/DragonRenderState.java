package com.glitchcat.poisondragons.client.render;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.client.compat.ShaderCompat;
import com.glitchcat.poisondragons.client.render.mutation.MorphParts;
import com.glitchcat.poisondragons.client.texture.ProceduralDragonTextures;
import com.glitchcat.poisondragons.client.texture.ProceduralDragonTextures.Textures;
import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.DragonMorphology;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * O que o renderizador precisa saber de um dragão, calculado uma vez e guardado no genoma
 * ({@link DragonGenome#renderState}): fenótipo e a chave das texturas, forma do corpo, texturas prontas e geometria
 * procedural. Um genoma alterado perde o estado, então nada aqui fica velho.
 */
public final class DragonRenderState {
    /** Ticks em que um dragão recém-visto espera o genoma chegar do servidor. */
    private static final int SYNC_TICKS = 40;
    private static final Map<String, DragonGenome> FALLBACKS = new HashMap<>();

    public final DragonGenome genome;
    public final DragonPhenotype phenotype;
    public final DragonMorphology morphology;
    private final String type;
    private final long phenotypeKey;
    private final int sculkLight;

    @Nullable
    private Textures open;
    @Nullable
    private Textures closed;
    private int openKey = -1;
    private int closedKey = -1;
    private int generation;
    @Nullable
    private MorphParts geometry;
    private MorphParts.Anchors anchors;

    private DragonRenderState(DragonGenome genome) {
        this.genome = genome;
        this.phenotype = genome.phenotype();
        this.morphology = genome.morphology();
        this.type = genome.dragonType;
        this.phenotypeKey = phenotype.textureKey();
        // o recife do dragão de água tem as cores na própria textura; os tentáculos do sculk são tingidos
        // só os tentáculos do sculk são tingidos; os outros atlas já vêm coloridos
        this.sculkLight = phenotype.atlas() != DragonPhenotype.ATLAS_SCULK ? 0xFFFFFF : ColorMath.neon(phenotype.patternColor());
    }

    /**
     * Estado do dragão, ou null se ele usa a textura original do Ice and Fire (nativo selvagem, esqueleto, ou genoma que
     * ainda não chegou do servidor). Chamar na thread de render.
     */
    @Nullable
    public static DragonRenderState of(EntityDragonBase dragon) {
        if (dragon.isSkeletal()) {
            return null;
        }
        DragonGenome genome = DragonGenetics.genomeOf(dragon);
        if (genome == null) {
            String type = dragon.dragonType.getName();
            if (!WildGenomes.alwaysExpressed(type) || dragon.tickCount < SYNC_TICKS) {
                return null;
            }
            genome = FALLBACKS.computeIfAbsent(type + dragon.getVariant(), k -> WildGenomes.fallback(type, dragon.getVariant()));
        }
        if (!genome.expressed) {
            return null;
        }
        if (genome.renderState instanceof DragonRenderState state) {
            return state;
        }
        DragonRenderState state = new DragonRenderState(genome);
        genome.renderState = state;
        return state;
    }

    /**
     * Cromado com um pacote de shaders ligado: o reflexo vai na cor do próprio corpo em vez de numa camada por cima
     * (ver {@code ChromeReflection}). No mapa de sombras, o corpo comum basta.
     */
    public boolean metalByShaders() {
        return phenotype.chrome() && ShaderCompat.shadersOn() && !ShaderCompat.shadowPass();
    }

    /** Olhos fechados: dormindo, piscando ou morto (como o Ice and Fire faz com a textura "sleeping" na morte). */
    public static boolean eyesClosed(EntityDragonBase dragon) {
        return dragon.isSleeping() || dragon.isBlinking() || dragon.isModelDead();
    }

    /** Texturas do dragão agora (olhos abertos ou fechados), ou null enquanto a primeira é gerada. */
    @Nullable
    public Textures textures(EntityDragonBase dragon) {
        return textures(dragon, eyesClosed(dragon));
    }

    @Nullable
    public Textures textures(EntityDragonBase dragon, boolean eyesClosed) {
        int stage = dragon.getDragonStage();
        boolean male = dragon.isMale() && !phenotype.bacterial(); // a bactéria tem sempre os traços da fêmea
        int key = stage << 2 | (male ? 2 : 0) | (ShaderCompat.shadersOn() ? 1 : 0);
        if (generation != ProceduralDragonTextures.generation()) {
            generation = ProceduralDragonTextures.generation();
            openKey = closedKey = -1;
        }
        Textures known = eyesClosed ? closed : open;
        if (known != null && key == (eyesClosed ? closedKey : openKey) && known.use()) {
            return known;
        }
        Textures found = ProceduralDragonTextures.get(type, stage, eyesClosed, male, phenotype, phenotypeKey);
        if (found != null && found.use() && ProceduralDragonTextures.isExact(type, stage, eyesClosed, male, phenotypeKey)) {
            if (eyesClosed) {
                closed = found;
                closedKey = key;
            } else {
                open = found;
                openKey = key;
            }
        }
        return found;
    }

    /**
     * Se o dragão ainda espera o genoma do servidor ou a primeira textura: por um instante, melhor não desenhar do que
     * mostrar as cores originais.
     */
    public static boolean waiting(EntityDragonBase dragon) {
        if (dragon.isSkeletal()) {
            return false;
        }
        if (dragon.tickCount < SYNC_TICKS && WildGenomes.alwaysExpressed(dragon.dragonType.getName()) && DragonGenetics.genomeOf(dragon) == null) {
            return true;
        }
        DragonRenderState state = of(dragon);
        if (state == null) {
            return false;
        }
        boolean eyesClosed = eyesClosed(dragon);
        return state.textures(dragon, eyesClosed) == null && ProceduralDragonTextures.waiting(state.type, dragon.getDragonStage(), eyesClosed,
                dragon.isMale() && !state.phenotype.bacterial(), state.phenotypeKey);
    }

    /** Cor acesa do sculk deste dragão (RGB): tinge os tentáculos e o coração. */
    public int sculkLight() {
        return sculkLight;
    }

    /** Chifres, pelos, penas e as outras peças procedurais, montadas para o modelo com esses pontos de apoio. */
    public MorphParts geometry(MorphParts.Anchors at) {
        if (geometry == null || anchors != at) {
            geometry = MorphParts.build(morphology, at, phenotype);
            anchors = at;
        }
        return geometry;
    }
}
