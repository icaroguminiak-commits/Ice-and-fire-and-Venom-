package com.glitchcat.poisondragons.client.render.mutation;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.TabulaModel;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.client.render.DragonRenderState;
import com.glitchcat.poisondragons.client.texture.DragonEyePainter;
import com.glitchcat.poisondragons.client.texture.ProceduralDragonTextures;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.genetics.DragonMorphology;
import com.glitchcat.poisondragons.genetics.DragonRank;
import com.glitchcat.poisondragons.genetics.Temperament;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Põe as mutações de forma do corpo no próprio esqueleto do modelo, logo depois da animação do Ice and Fire: pares de
 * asas, patas, caudas (inclusive bifurcadas) e cabeças extras viram partes a mais na árvore, e as partes que somem são
 * escondidas. Assim tudo que o jogo desenha com o modelo — corpo, armadura, olhos, sombra dos shaders — já sai com as
 * mutações, sem passadas extras.
 * <p>
 * O modelo é compartilhado por todos os dragões do mesmo tipo: {@link #release} desfaz tudo no fim de cada desenho (e
 * {@link #apply}, por garantia, antes do próximo). As partes extras dividem as caixas e os filhos com as originais; só
 * as que precisam de pose própria têm cópia.
 */
public final class MutationRig {
    private static final Map<TabulaModel, MutationRig> RIGS = new WeakHashMap<>();
    /** Muda a cada pose nova: diz à {@link DragonMesh} quando a malha guardada ficou velha. */
    private static long stamp;
    /** O modelo que está sendo desenhado agora (entre a animação e o fim do desenho do dragão). */
    @Nullable
    private static MutationRig active;

    private final List<AdvancedModelBox> roots = new ArrayList<>();
    final AdvancedModelBox bodyUpper, bodyLower, jaw, armL, armR;
    final AdvancedModelBox[] thighL, thighR, tail, neck;
    /** Dobras das asas (braço, antebraço, dedos, membranas) na ordem de {@link GesturePose#OPEN_WING}. */
    final AdvancedModelBox[] wingL, wingR;
    private final List<AdvancedModelBox> horns = new ArrayList<>();
    private final List<AdvancedModelBox> spikes = new ArrayList<>();
    private final MorphParts.Anchors anchors;
    final boolean valid;
    /** Só partes comuns do Citadel: a {@link DragonMesh} sabe desenhar o modelo inteiro. */
    private final boolean plain;

    // o dragão da pose atual
    @Nullable
    private DragonRenderState state;
    @Nullable
    private EntityDragonBase dragon;
    private MorphParts geometry = MorphParts.NONE;
    private List<DragonEyePainter.EyeSpot> eyeSpots = List.of();
    private float time;
    private float age;
    /** O primeiro desenho do modelo depois da pose é o corpo; os outros são camadas (olhos, armadura...). */
    private boolean bodyPending;
    /** Dragão fantasma no caminho comum: quem desenha o corpo é a {@link MutationLayer}, depois dos ossos de dentro. */
    private boolean ghostPending;
    /** O dragão da vez saiu inteiro pela {@link DragonGpu}: as camadas comuns não se repetem. */
    private boolean drawnByGpu;
    /** Com shaders: os vértices do dragão da vez já estão na placa de vídeo ({@link DragonSkinner}) e as camadas saem de lá. */
    private boolean skinned;

    private final Limb[] wings = new Limb[4];
    private final Limb[] legs = new Limb[7];
    private final Limb[] tails = new Limb[8];
    private final Limb[] heads = new Limb[2];
    /** Segundo ramo da cauda a partir do segmento 2, 3 ou 4. */
    private final Limb[] branches = new Limb[3];

    // desfazer
    private final List<ObjectList<BasicModelPart>> attachedTo = new ArrayList<>();
    private final List<BasicModelPart> attached = new ArrayList<>();
    private final List<Saved> saved = new ArrayList<>();
    private int savedCount;
    private final List<AdvancedModelBox> asleep = new ArrayList<>(2);

    /** Escala e visibilidade de uma parte original antes da mutação (a pose o Ice and Fire refaz sozinho). */
    private static final class Saved {
        AdvancedModelBox box;
        float sx, sy, sz;
        boolean scaleChildren, show;
    }

    /**
     * Cópia de um caminho de partes (por exemplo pescoço 1 → 2 → 3 → cabeça → mandíbula): cada uma com pose própria, e
     * os outros filhos compartilhados com as originais.
     */
    private static final class Limb {
        final AdvancedModelBox[] path;
        final AdvancedModelBox[] copy;

        Limb(AdvancedModelBox... path) {
            this.path = path;
            this.copy = new AdvancedModelBox[path.length];
            for (int i = 0; i < path.length; i++) {
                AdvancedModelBox box = new AdvancedModelBox(path[i].getModel(), path[i].boxName);
                box.cubeList = path[i].cubeList;
                box.childModels = i == path.length - 1 ? path[i].childModels : new ObjectArrayList<>();
                box.mirror = path[i].mirror;
                copy[i] = box;
            }
        }

        AdvancedModelBox root() {
            return copy[0];
        }

        /** Copia a pose e os filhos atuais das originais. */
        Limb sync() {
            for (int i = 0; i < path.length; i++) {
                AdvancedModelBox from = path[i];
                AdvancedModelBox to = copy[i];
                to.copyModelAngles(from);
                to.setScale(from.scaleX, from.scaleY, from.scaleZ);
                to.scaleChildren = from.scaleChildren;
                to.showModel = true;
                if (i < path.length - 1) {
                    ObjectList<BasicModelPart> children = to.childModels;
                    children.clear();
                    for (int c = 0; c < from.childModels.size(); c++) {
                        BasicModelPart child = from.childModels.get(c);
                        children.add(child == path[i + 1] ? copy[i + 1] : child);
                    }
                }
            }
            return this;
        }
    }

    private MutationRig(TabulaModel model) {
        for (BasicModelPart part : model.parts()) {
            if (part instanceof AdvancedModelBox box) {
                roots.add(box);
            }
        }
        bodyUpper = model.getCube("BodyUpper");
        bodyLower = model.getCube("BodyLower");
        jaw = model.getCube("Jaw");
        armL = model.getCube("armL1");
        armR = model.getCube("armR1");
        thighL = path(model, "ThighL", "LegL");
        thighR = path(model, "ThighR", "LegR");
        tail = path(model, "Tail1", "Tail2", "Tail3", "Tail4", "Tail5");
        neck = path(model, "Neck1", "Neck2", "Neck3", "Head", "Jaw");
        wingL = GesturePose.wing(model, "L");
        wingR = GesturePose.wing(model, "R");
        AdvancedModelBox head = model.getCube("Head");
        AdvancedModelBox headFront = model.getCube("HeadFront");
        AdvancedModelBox hornR = null;
        AdvancedModelBox hornL = null;
        if (head != null) {
            for (BasicModelPart c : head.childModels) {
                if (c instanceof AdvancedModelBox box && box.boxName.startsWith("Horn")) {
                    horns.add(box);
                    if (box.boxName.equals("HornR")) {
                        hornR = box;
                    } else if (box.boxName.equals("HornL")) {
                        hornL = box;
                    }
                }
            }
        }
        for (AdvancedModelBox box : model.getAllParts()) {
            if (box.boxName.toLowerCase().startsWith("spike")) {
                spikes.add(box);
            }
        }
        spikes.sort(java.util.Comparator.comparing(box -> box.boxName)); // o modelo guarda as partes sem ordem
        Vector3f r = hornR != null ? new Vector3f(hornR.defaultPositionX, hornR.defaultPositionY, hornR.defaultPositionZ) : new Vector3f(-1.2F, -1.8F, -2F);
        Vector3f l = hornL != null ? new Vector3f(hornL.defaultPositionX, hornL.defaultPositionY, hornL.defaultPositionZ) : new Vector3f(1.2F, -1.8F, -2F);
        float front = headFront != null ? headFront.defaultPositionZ - 0.6F : -4.5F;
        List<MorphParts.Spike> spikeSpots = new ArrayList<>();
        for (AdvancedModelBox box : spikes) {
            float[] size = DragonMesh.bounds(box);
            if (box.getParent() != null && size != null) {
                spikeSpots.add(new MorphParts.Spike(box.getParent().boxName, box.defaultPositionX, box.defaultPositionY, box.defaultPositionZ, size[5] - size[2]));
            }
        }
        java.util.Map<String, float[]> measured = new java.util.HashMap<>();
        for (String name : MorphParts.MEASURED) {
            float[] b = DragonMesh.bounds(model.getCube(name));
            if (b != null) {
                measured.put(name, b);
            }
        }
        anchors = new MorphParts.Anchors(r, l, Math.min(r.y, l.y) - 0.2F, front, 0F, DragonMesh.bounds(jaw), DragonMesh.bounds(head),
                DragonMesh.bounds(bodyUpper), spikeSpots, measured);
        valid = bodyUpper != null && bodyLower != null && armL != null && armR != null && thighL != null && thighR != null
                && tail != null && neck != null;
        boolean known = !roots.isEmpty();
        for (AdvancedModelBox box : model.getAllParts()) {
            known &= box.getClass() == AdvancedModelBox.class;
        }
        plain = known;
    }

    /** As partes com esses nomes, se formam uma cadeia de pai para filho; senão, null. */
    @Nullable
    private static AdvancedModelBox[] path(TabulaModel model, String... names) {
        AdvancedModelBox[] out = new AdvancedModelBox[names.length];
        for (int i = 0; i < names.length; i++) {
            out[i] = model.getCube(names[i]);
            if (out[i] == null || i > 0 && !out[i - 1].childModels.contains(out[i])) {
                return null;
            }
        }
        return out;
    }

    /** Esquece os modelos antigos (eles são recriados na recarga de recursos). */
    public static void clear() {
        RIGS.clear();
        active = null;
        DragonMesh.clear();
        DragonGpu.clear();
        DragonSkinner.clear();
    }

    static MutationRig of(TabulaModel model) {
        return RIGS.computeIfAbsent(model, MutationRig::new);
    }

    static long stamp() {
        return stamp;
    }

    /** O dragão desenhado agora com este modelo; null para os que usam a aparência original. */
    @Nullable
    static DragonRenderState state(TabulaModel model) {
        return active != null && active == RIGS.get(model) ? active.state : null;
    }

    /**
     * Desenha o modelo inteiro pela {@link DragonMesh}, se ele é o dragão da vez. Vale também para os dragões comuns do
     * Ice and Fire: corpo, olhos e armaduras reaproveitam a mesma malha do quadro.
     *
     * @return false para deixar o Citadel desenhar
     */
    public static boolean draw(Object model, PoseStack pose, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        MutationRig rig = active;
        if (rig == null || !rig.plain || !(model instanceof TabulaModel) || rig != RIGS.get(model)) {
            return false;
        }
        if (rig.bodyPending && rig.state != null && r == 1F && g == 1F && b == 1F && a == 1F && DragonGpu.ready()
                && !Minecraft.getInstance().shouldEntityAppearGlowing(rig.dragon)
                && DragonGpu.dragon(rig, pose, rig.dragon, rig.state, rig.age, light, overlay)) {
            rig.bodyPending = false;
            rig.drawnByGpu = true;
            return true;
        }
        if (rig.bodyPending && rig.state != null && r == 1F && g == 1F && b == 1F && a == 1F && DragonSkinner.ready()
                && rig.state.textures(rig.dragon) != null && !Minecraft.getInstance().shouldEntityAppearGlowing(rig.dragon)
                && DragonSkinner.of(rig, pose) != null) {
            rig.bodyPending = false; // o corpo sai com as outras camadas, no MutationLayer
            rig.skinned = true;
            rig.ghostPending = rig.state.phenotype.ghostly();
            return true;
        }
        if (rig.bodyPending && rig.state != null && rig.state.phenotype.ghostly() && rig.state.textures(rig.dragon) != null) {
            rig.bodyPending = false;
            rig.ghostPending = true;
            return true;
        }
        DragonMesh mesh = DragonMesh.of(rig, pose);
        if (rig.bodyPending && rig.metal()) {
            mesh.emitMetalBody(vc, light, overlay, r, g, b, a);
        } else {
            mesh.emitBody(vc, light, overlay, r, g, b, a);
        }
        rig.bodyPending = false;
        return true;
    }

    /** Uma armadura por cima do dragão desenhado pela placa de vídeo; false se o modelo tem de ser desenhado do jeito comum. */
    public static boolean cover(TabulaModel model, PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, int light) {
        MutationRig rig = active;
        if (rig != null && rig.skinned && rig == RIGS.get(model)) {
            DragonSkinner.Posed posed = DragonSkinner.of(rig, pose);
            if (posed != null) {
                DragonSkinner.part(posed, buffers, DragonSkeleton.BODY, RenderType.entityCutoutNoCull(texture), light, OverlayTexture.NO_OVERLAY,
                        1F, 1F, 1F, false);
                return true;
            }
        }
        return rig != null && rig.drawnByGpu && rig == RIGS.get(model)
                && DragonGpu.cover(rig, pose, Minecraft.getInstance().getTextureManager().getTexture(texture), light, OverlayTexture.NO_OVERLAY);
    }

    boolean drawnByGpu() {
        return drawnByGpu;
    }

    boolean skinned() {
        return skinned;
    }

    /** O corpo já saiu (ou vai sair) pela placa de vídeo: o que a CPU puser por cima chega um nada mais perto. */
    boolean onGpu() {
        return drawnByGpu || skinned;
    }

    @Nullable
    DragonRenderState state() {
        return state;
    }

    boolean ghostPending() {
        return ghostPending;
    }

    MorphParts geometry() {
        return geometry;
    }

    boolean metal() {
        return state != null && state.metalByShaders();
    }

    List<DragonEyePainter.EyeSpot> eyeSpots() {
        return eyeSpots;
    }

    @Nullable
    EntityDragonBase dragon() {
        return dragon;
    }

    float age() {
        return age;
    }

    float time() {
        return time;
    }

    List<AdvancedModelBox> roots() {
        return roots;
    }

    /** Fecha os olhos desta cabeça neste quadro (só nos dragões com textura própria). */
    void closeEyes(AdvancedModelBox head) {
        asleep.add(head);
    }

    boolean isAsleep(AdvancedModelBox head) {
        return !asleep.isEmpty() && asleep.contains(head);
    }

    // ------------------------------------------------------------------------------------------------ aplicar

    /** Depois de cada {@code setRotationAngles} do Ice and Fire: monta as mutações do dragão na pose do quadro. */
    public static void apply(TabulaModel model, EntityDragonBase dragon, float ageInTicks) {
        MutationRig rig = of(model);
        rig.undo();
        stamp++;
        active = rig;
        rig.time = ageInTicks + dragon.getId() * 13.7F;
        rig.age = ageInTicks;
        rig.dragon = dragon;
        rig.drawnByGpu = false;
        rig.skinned = false;
        rig.ghostPending = false;
        rig.state = DragonRenderState.of(dragon);
        rig.bodyPending = !dragon.isInvisible();
        rig.geometry = MorphParts.NONE;
        rig.eyeSpots = List.of();
        if (rig.valid) {
            GesturePose.apply(rig, dragon, ageInTicks); // também nos dragões comuns, e antes das mutações copiarem a pose
        }
        if (rig.state == null) {
            return;
        }
        if (rig.state.phenotype.neonEyes() || rig.state.phenotype.rank() != DragonRank.NONE) {
            ProceduralDragonTextures.Textures textures = rig.state.textures(dragon);
            if (textures != null) {
                rig.eyeSpots = textures.eyeSpots;
            }
        }
        if (rig.valid && (!rig.state.morphology.isWildType() || rig.state.phenotype.speciesParts())) {
            rig.geometry = rig.state.geometry(rig.anchors);
            rig.pose(dragon, rig.state, rig.time);
        }
    }

    /** Fim do desenho do dragão: o modelo volta ao normal. */
    public static void release(TabulaModel model) {
        MutationRig rig = RIGS.get(model);
        if (rig != null) {
            rig.undo();
            rig.state = null;
            rig.dragon = null;
            stamp++;
            if (active == rig) {
                active = null;
            }
        }
    }

    private void undo() {
        for (int i = attached.size() - 1; i >= 0; i--) {
            ObjectList<BasicModelPart> list = attachedTo.get(i);
            BasicModelPart part = attached.get(i);
            for (int k = list.size() - 1; k >= 0; k--) {
                if (list.get(k) == part) {
                    list.remove(k);
                    break;
                }
            }
        }
        attached.clear();
        attachedTo.clear();
        for (int i = savedCount - 1; i >= 0; i--) {
            Saved s = saved.get(i);
            s.box.setScale(s.sx, s.sy, s.sz);
            s.box.scaleChildren = s.scaleChildren;
            s.box.showModel = s.show;
            s.box = null;
        }
        savedCount = 0;
        asleep.clear();
    }

    private void attach(AdvancedModelBox parent, AdvancedModelBox child) {
        parent.childModels.add(child);
        attachedTo.add(parent.childModels);
        attached.add(child);
    }

    private AdvancedModelBox change(AdvancedModelBox box) {
        if (savedCount == saved.size()) {
            saved.add(new Saved());
        }
        Saved s = saved.get(savedCount++);
        s.box = box;
        s.sx = box.scaleX;
        s.sy = box.scaleY;
        s.sz = box.scaleZ;
        s.scaleChildren = box.scaleChildren;
        s.show = box.showModel;
        return box;
    }

    private void hide(AdvancedModelBox box) {
        if (box.showModel) {
            change(box).showModel = false;
        }
    }

    private static void scale(AdvancedModelBox box, float x, float y, float z) {
        box.setScale(box.scaleX * x, box.scaleY * y, box.scaleZ * z);
        box.scaleChildren = true;
    }

    private void pose(EntityDragonBase dragon, DragonRenderState state, float t) {
        DragonMorphology m = state.morphology;
        // as partes originais primeiro: as cópias herdam o que mudar aqui
        if (!m.keepsClassicHorns() || m.crystalBones() || state.phenotype.deepDark() || state.phenotype.aquatic() || state.phenotype.bacterial() || state.phenotype.windy()
                || state.phenotype.ender() || state.phenotype.form() == Ascension.HOLLOW) {
            horns.forEach(this::hide);
        }
        if (m.covering().furry() || m.covering().feathered() || m.crystalBones() || state.phenotype.deepDark() || state.phenotype.aquatic()
                || state.phenotype.windy() || state.phenotype.ender() || state.phenotype.form() != null) {
            spikes.forEach(this::hide);
        }
        if (state.phenotype.bacterial()) {
            // silhueta mais esguia: pescoço fino e comprido, cauda longa, coxas e braços leves
            scale(change(neck[0]), 0.86F, 0.88F, 1.08F);
            scale(change(tail[0]), 0.88F, 0.88F, 1.10F);
            scale(change(thighL[0]), 0.88F, 1F, 0.88F);
            scale(change(thighR[0]), 0.88F, 1F, 0.88F);
        } else if (state.phenotype.windy()) {
            // esguio e comprido, para a pelagem não o deixar pesado
            scale(change(neck[0]), 0.88F, 0.90F, 1.12F);
            scale(change(tail[0]), 0.90F, 0.90F, 1.12F);
            scale(change(thighL[0]), 0.92F, 1F, 0.92F);
            scale(change(thighR[0]), 0.92F, 1F, 0.92F);
        } else if (state.phenotype.ender()) {
            // o pescoço e a cauda longos do Ender Dragon
            scale(change(neck[0]), 0.90F, 0.90F, 1.12F);
            scale(change(tail[0]), 0.92F, 0.92F, 1.12F);
        } else if (state.phenotype.ghostly()) {
            // flutua um pouco, mesmo parado
            bodyUpper.rotationPointY += (float) Math.sin(t * 0.06F) * 0.45F - 0.45F;
        }
        if (state.phenotype.form() != null) {
            silhouette(state.phenotype.form());
        }
        if (m.prognathism() > 0F) {
            change(jaw);
            jaw.rotationPointZ -= 0.5F + 0.8F * m.prognathism();
            jaw.rotationPointY += 0.15F;
            scale(jaw, 1.05F, 1.1F, 1.08F + 0.16F * m.prognathism());
        }
        if (m.forks() > 0) {
            forks(m);
        }
        greaterWings(m, state.phenotype.rank(), dragon);
        wings(m, dragon);
        legs(m.legs());
        if (m.tails() > 1) {
            tails(m, t);
        }
        if (m.heads() > 1) {
            heads(m, t);
        }
    }

    /** As proporções de cada forma transcendida: o corpo muda, mas pouco, para as mutações continuarem encaixando. */
    private void silhouette(Ascension form) {
        float neckWide = 1F, neckLong = 1F, tailWide = 1F, tailLong = 1F, legs = 1F;
        switch (form) {
            case MAGMA -> {
                neckWide = 1.14F;
                tailWide = 1.12F;
                legs = 1.18F;
            }
            case PERMAFROST -> {
                neckWide = 1.10F;
                neckLong = 0.95F;
                legs = 1.22F;
            }
            case STORM -> {
                tailLong = 1.10F;
                legs = 0.94F;
            }
            case DECAY -> {
                neckWide = 0.88F;
                neckLong = 1.05F;
                tailWide = 0.86F;
                legs = 0.84F;
            }
            case ETHER -> {
                neckLong = 1.06F;
                tailWide = 0.92F;
            }
            case ABYSSAL -> {
                neckLong = 1.08F;
                tailLong = 1.14F;
                change(jaw);
                scale(jaw, 1.12F, 1.15F, 1.06F);
            }
            case PHYREXIAN -> neckLong = 1.04F;
            case HOLLOW -> {
                neckWide = 1.06F;
                legs = 1.08F;
            }
            case TORNADO -> {
                neckLong = 1.06F;
                tailLong = 1.08F;
                legs = 0.94F;
            }
            case VOID -> {
                // esguio, como uma sombra esticada
                neckLong = 1.08F;
                neckWide = 0.94F;
                tailLong = 1.06F;
                legs = 0.90F;
            }
        }
        scale(change(neck[0]), neckWide, neckWide, neckLong);
        scale(change(tail[0]), tailWide, tailWide, tailLong);
        scale(change(thighL[0]), legs, 1F, legs);
        scale(change(thighR[0]), legs, 1F, legs);
    }

    /**
     * Asas maiores: das categorias Gama e Ômega e, bem mais, das Asas de Titã. No chão, onde o dragão se apoia nelas, crescem
     * menos no comprimento, para não entrar na terra. Os pares extras copiam a escala daqui.
     */
    private void greaterWings(DragonMorphology m, DragonRank rank, EntityDragonBase d) {
        float more = (rank.atLeast(DragonRank.GAMMA) ? 0.18F : 0F) + (m.titanWings() ? 0.42F : 0F);
        if (more == 0F) {
            return;
        }
        float air = Math.min(1F, Math.max(d.hoverProgress, Math.max(d.flyProgress, d.diveProgress)) / 20F);
        float wide = 1F + more * (0.45F + 0.55F * air), length = 1F + more * (0.12F + 0.88F * air);
        scale(change(armL), wide, length, wide);
        scale(change(armR), wide, length, wide);
    }

    /**
     * Asas: o segundo par atrás do primeiro, ainda no tronco; o terceiro no quadril. No ar, cada par abre mais para trás
     * e mais baixo (como as asas de uma libélula); no chão, fica dobrado cada vez mais alto sobre as costas.
     */
    private void wings(DragonMorphology m, EntityDragonBase d) {
        if (m.wingPairs() < 2) {
            return;
        }
        float air = Math.min(1F, Math.max(d.hoverProgress, Math.max(d.flyProgress, d.diveProgress)) / 20F);
        float lying = Math.min(1F, d.sleepProgress / 20F);
        float dead = d.isModelDead() ? Math.min(1F, d.modelDeadProgress / 20F) : 0F;
        float folded = (1F - air) * (1F - dead) * (1F - 0.6F * lying);
        for (int k = 1; k < m.wingPairs(); k++) {
            boolean torso = k == 1;
            float s = m.wingScales()[k];
            float sweep = air * (torso ? 0.62F : 1.12F) + folded * (torso ? 0.10F : 0.22F) + dead * 0.35F * k;
            float roll = air * (torso ? 0.16F : 0.34F) - folded * (torso ? 0.50F : 0.92F);
            for (int i = 0; i < 2; i++) {
                AdvancedModelBox arm = i == 0 ? armL : armR;
                int slot = (k - 1) * 2 + i;
                if (wings[slot] == null) {
                    wings[slot] = new Limb(arm);
                }
                AdvancedModelBox wing = wings[slot].sync().root();
                float side = Math.signum(arm.rotationPointX);
                wing.rotationPointX = arm.rotationPointX * (torso ? 0.95F : 0.9F);
                wing.rotationPointY = torso ? arm.rotationPointY + 0.1F : arm.rotationPointY - 0.4F;
                wing.rotationPointZ = torso ? arm.rotationPointZ + 3.4F : 4.2F;
                // batida um pouco mais curta nos pares de trás
                float mid = -side * 1.65F;
                float flap = arm.rotateAngleZ + (mid - arm.rotateAngleZ) * 0.14F * k * air;
                wing.rotateAngleX = arm.rotateAngleX + sweep;
                wing.rotateAngleZ = flap + side * roll;
                scale(wing, s, s, s);
                attach(torso ? bodyUpper : bodyLower, wing);
            }
        }
    }

    /** Onde entram os pares extras de patas: {no tronco da frente?, x, y, z}. */
    private static final float[][] LEG_SLOTS = {
            {0F, 3.4F, 1.6F, 2.6F},  // frente (tronco)
            {1F, 3.6F, 1.6F, 2.2F},  // meio (quadril)
            {0F, 3.2F, 1.6F, 0.4F}}; // bem na frente (tronco)

    /**
     * Patas: o par original fica atrás; as extras vão para a frente do tronco e para o meio da barriga. Os pares
     * alternados usam a rotação da perna do lado oposto, para o passo sair alternado.
     */
    private void legs(int count) {
        if (count == 2) {
            return;
        }
        if (count == 1) {
            hide(thighL[0]);
            change(thighR[0]);
            thighR[0].rotationPointX = 0F;
            scale(thighR[0], 1.12F, 1.12F, 1.12F);
            return;
        }
        boolean center = (count & 1) == 1;
        int pairs = (count - (center ? 1 : 0)) / 2 - 1; // pares além do original
        for (int k = 0; k < pairs && k < LEG_SLOTS.length; k++) {
            float[] at = LEG_SLOTS[k];
            boolean torso = at[0] == 0F;
            boolean alternate = (k & 1) == 0;
            float s = torso ? 0.95F : 1F;
            leg(k * 2, thighL, alternate ? thighR : thighL, torso, at[1], at[2], at[3], s);
            leg(k * 2 + 1, thighR, alternate ? thighL : thighR, torso, -at[1], at[2], at[3], s);
        }
        if (center) {
            leg(6, thighR, thighL, count == 3, 0F, 1.8F, count == 3 ? 2.4F : 1.0F, 0.95F);
        }
    }

    private void leg(int slot, AdvancedModelBox[] shape, AdvancedModelBox[] motion, boolean torso, float x, float y, float z, float s) {
        if (legs[slot] == null) {
            legs[slot] = new Limb(shape);
        }
        Limb limb = legs[slot].sync();
        AdvancedModelBox thigh = limb.copy[0];
        thigh.rotationPointX = x;
        thigh.rotationPointY = y;
        thigh.rotationPointZ = z;
        thigh.rotateAngleX = motion[0].rotateAngleX;
        thigh.rotateAngleY = motion[0].rotateAngleY;
        thigh.rotateAngleZ = motion[0].rotateAngleZ;
        limb.copy[1].rotateAngleX = motion[1].rotateAngleX;
        scale(thigh, s, s, s);
        attach(torso ? bodyUpper : bodyLower, thigh);
    }

    /**
     * Bifurcações: a cauda se abre em duas a partir do segmento 4 (só a ponta), do 3 (desde o meio) ou do 2 e de novo do
     * 4 (quatro pontas). Os ramos saem para os lados e voltam a correr quase paralelos, como uma lira.
     */
    private void forks(DragonMorphology m) {
        int seed = (int) (m.seed() >>> 23);
        switch (m.forks()) {
            case 1 -> fork(3, 0.52F, seed);
            case 2 -> fork(2, 0.46F, seed);
            default -> {
                fork(3, 0.42F, seed);
                fork(1, 0.50F, seed >>> 4);
            }
        }
    }

    private void fork(int at, float angle, int seed) {
        if (branches[at - 1] == null) {
            // o ramo copia até a ponta, ou até o segmento onde a próxima bifurcação está pendurada
            int end = at == 1 ? 3 : tail.length;
            AdvancedModelBox[] path = new AdvancedModelBox[end - at];
            System.arraycopy(tail, at, path, 0, path.length);
            branches[at - 1] = new Limb(path);
        }
        Limb branch = branches[at - 1].sync();
        float open = angle * (0.88F + (seed & 7) / 7F * 0.24F);
        float lift = ((seed >> 3 & 3) - 1.5F) * 0.05F;
        // um ramo pode ser um pouco menor que o outro
        float small = 0.86F + (seed >> 5 & 3) * 0.04F;
        boolean leftSmall = (seed & 128) == 0;
        for (int side = -1; side <= 1; side += 2) {
            AdvancedModelBox[] arm = side < 0 ? branch.path : branch.copy;
            float s = 0.8F * ((side < 0) == leftSmall ? small : 1F);
            if (side < 0) {
                change(arm[0]);
            }
            arm[0].rotateAngleY += side * open;
            arm[0].rotateAngleX += side * lift;
            arm[0].rotationPointX += side * 0.55F;
            scale(arm[0], s, s, s * 1.12F);
            for (int k = 1; k < arm.length; k++) {
                arm[k].rotateAngleY -= side * open * (k == 1 ? 0.5F : 0.3F);
            }
        }
        attach(tail[at - 1], branch.root());
    }

    /** Caudas em leque; cada uma ondula no seu próprio tempo. */
    private void tails(DragonMorphology m, float t) {
        int n = m.tails();
        float ts = m.tailScale();
        float spread = (float) Math.toRadians(Math.min(80F, 15F * (n - 1)));
        for (int i = n - 1; i >= 0; i--) {
            AdvancedModelBox[] path;
            if (i == 0) {
                path = tail; // a original por último, porque as cópias partem da pose dela
                change(tail[0]);
            } else {
                if (tails[i - 1] == null) {
                    tails[i - 1] = new Limb(tail[0], tail[1], tail[2]);
                }
                path = tails[i - 1].sync().copy;
            }
            float f = i / (n - 1F) - 0.5F;
            float yaw = spread * f;
            path[0].rotationPointX += (float) Math.sin(yaw) * 1.4F;
            path[0].rotationPointY -= Math.abs(f) * 0.4F;
            path[0].rotationPointZ -= Math.abs(f) * 0.5F;
            path[0].rotateAngleX -= Math.abs(f) * 0.12F;
            path[0].rotateAngleY += yaw + (float) Math.sin(t * 0.05F + i * 1.3F) * 0.05F;
            path[1].rotateAngleY += (float) Math.sin(t * 0.05F + i * 1.3F - 0.7F) * 0.06F;
            path[2].rotateAngleY += (float) Math.sin(t * 0.05F + i * 1.3F - 1.4F) * 0.07F;
            path[2].rotateAngleX += (float) Math.sin(t * 0.04F + i * 2.1F) * 0.05F;
            scale(path[0], ts, ts, 1F);
            if (i > 0) {
                attach(bodyLower, path[0]);
            }
        }
    }

    /** Cabeças: duas lado a lado, ou a original no meio e uma de cada lado, cada uma com o seu temperamento. */
    private void heads(DragonMorphology m, float t) {
        Temperament[] temps = m.headTemperaments();
        boolean three = m.heads() == 3;
        float off = three ? 2.4F : 1.7F;
        float yaw = (float) Math.toRadians(three ? 24F : 14F);
        float s = three ? 0.92F : 0.96F;
        for (int side = -1; side <= 1; side += 2) {
            AdvancedModelBox[] path;
            if (side > 0 && !three) {
                path = neck; // com duas cabeças, a original é a da esquerda do dragão (+x), com o temperamento da mãe
                change(neck[0]);
            } else {
                int slot = side < 0 ? 0 : 1;
                if (heads[slot] == null) {
                    heads[slot] = new Limb(neck);
                }
                path = heads[slot].sync().copy;
            }
            float[] a = temperament(side > 0 ? temps[0] : temps[temps.length - 1], t + side * 40F, side);
            path[0].rotationPointX += side * off;
            path[0].rotationPointZ += a[3];
            path[0].rotateAngleY += side * yaw;
            // o gesto se espalha pelo pescoço em vez de dobrar tudo na base
            bend(path[0], a, 0.55F);
            bend(path[1], a, 0.2F);
            bend(path[2], a, 0.15F);
            bend(path[3], a, 0.25F);
            path[4].rotateAngleX += a[4];
            scale(path[0], s, s, s);
            if (a[5] > 0F) {
                asleep.add(path[3]);
            }
            if (path != neck) {
                attach(bodyUpper, path[0]);
            }
        }
    }

    private static void bend(AdvancedModelBox box, float[] a, float share) {
        box.rotateAngleX += a[0] * share;
        box.rotateAngleY += a[1] * share;
        box.rotateAngleZ += a[2] * share;
    }

    private static final float[] GESTURE = new float[6];

    /**
     * Pose extra de uma cabeça pelo temperamento: {arfagem, guinada, rolagem, recuo (z), abertura da mandíbula,
     * olhos fechados (1/0)}.
     */
    private static float[] temperament(Temperament temp, float t, int side) {
        float[] a = GESTURE;
        java.util.Arrays.fill(a, 0F);
        switch (temp) {
            case CALM -> a[1] = (float) Math.sin(t * 0.025F) * 0.06F;
            case CURIOUS -> {
                a[0] = -0.05F;
                a[1] = (float) Math.sin(t * 0.045F) * 0.34F;
                a[2] = (float) Math.sin(t * 0.03F) * 0.26F;
            }
            case AGGRESSIVE -> {
                a[0] = 0.12F;
                a[4] = 0.22F + (float) Math.max(0, Math.sin(t * 0.18F)) * 0.18F;
            }
            case TIMID -> {
                a[0] = -0.25F;
                a[1] = side * 0.18F;
                a[3] = 1.0F;
            }
            case SLEEPY -> {
                a[0] = 0.42F + (float) Math.sin(t * 0.02F) * 0.05F;
                a[5] = Math.sin(t * 0.008F) > -0.5 ? 1F : 0F;
            }
            case PLAYFUL -> {
                a[0] = (float) Math.sin(t * 0.12F) * 0.2F;
                a[1] = (float) Math.sin(t * 0.09F) * 0.24F;
            }
            case EXCITED -> {
                a[0] = -0.08F + (float) Math.abs(Math.sin(t * 0.16F)) * 0.2F;
                a[1] = (float) Math.sin(t * 0.15F) * 0.2F;
                a[4] = 0.12F;
            }
            case NEEDY -> {
                a[0] = 0.14F + (float) Math.sin(t * 0.05F) * 0.06F;
                a[2] = (float) Math.sin(t * 0.022F) * 0.32F;
            }
            case JEALOUS -> {
                // de olho na outra cabeça
                a[1] = -side * (0.16F + (float) Math.max(0, Math.sin(t * 0.03F)) * 0.26F);
                a[0] = -0.06F;
            }
            case GRUMPY -> {
                a[0] = 0.2F;
                a[1] = side * 0.24F;
                a[4] = Math.sin(t * 0.035F) > 0.8 ? 0.16F : 0F;
            }
        }
        return a;
    }
}
