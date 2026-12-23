package com.glitchcat.poisondragons.client.render.mutation;

import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.glitchcat.poisondragons.client.texture.DragonEyePainter;
import it.unimi.dsi.fastutil.objects.ObjectList;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Arrays;
import java.util.List;

/**
 * A árvore do modelo já animado, percorrida uma vez por pose: a matriz de cada parte, no espaço do próprio dragão, e quais
 * caixas vão em cada uma. Não depende da câmera, então serve para o quadro e para a sombra dos shaders. Quem desenha é a
 * placa de vídeo ({@link DragonGpu}) ou, com shaders ligados, a {@link DragonMesh}.
 * <p>
 * Nada é alocado depois que os vetores crescem até o tamanho do maior dragão. Só na thread de render.
 */
final class DragonSkeleton {
    /** Onde uma peça é desenhada. A ordem é a dos tipos em {@code dragon.fsh}. */
    static final int BODY = 0, PIECE = 1, TIP = 2, TENDRIL = 3, TENDRIL_LIT = 4, GEM = 5, GEM_TINTED = 6;
    static final int KINDS = 7;

    static final DragonSkeleton INSTANCE = new DragonSkeleton();

    /** Matrizes das partes; as que não têm caixas ficam de fora da numeração {@link #bone}. */
    private Matrix4f[] nodes = new Matrix4f[0];
    private int nodeCount;

    // peças: caixas prontas (formato de DragonMesh#baked), a parte em que vão, o tipo e a cabeça (0 = nenhuma)
    private float[][] boxes = new float[64][];
    private int[] node = new int[64];
    private int[] bone = new int[64];
    private byte[] kind = new byte[64];
    private byte[] head = new byte[64];
    private int parts;
    private int bones;
    private int boneNode = -1;
    /** Nó de cada osso numerado. */
    private int[] nodeOfBone = new int[64];

    private int heads;
    private int asleep;

    // olhos fluorescentes: o nó e o olho
    private int[] spotNode = new int[8];
    private DragonEyePainter.EyeSpot[] spots = new DragonEyePainter.EyeSpot[8];
    private int spotCount;

    private final Quaternionf rotation = new Quaternionf();
    private MutationRig rig;
    private long stamp = -1;
    private long shape;
    private MorphParts geometry = MorphParts.NONE;
    private List<DragonEyePainter.EyeSpot> eyeSpots = List.of();
    private float time;
    private int currentHead;

    private DragonSkeleton() {
    }

    void clear() {
        stamp = -1;
        rig = null;
    }

    /** O esqueleto na pose atual deste modelo. Devolve o que já está pronto se nada mudou desde a última chamada. */
    static DragonSkeleton of(MutationRig rig) {
        DragonSkeleton s = INSTANCE;
        if (s.rig != rig || s.stamp != MutationRig.stamp()) {
            s.rig = rig;
            s.stamp = MutationRig.stamp();
            s.geometry = rig.geometry();
            s.eyeSpots = rig.eyeSpots();
            s.time = rig.time();
            s.capture();
        }
        return s;
    }

    private void capture() {
        nodeCount = parts = bones = heads = asleep = spotCount = currentHead = 0;
        boneNode = -1;
        shape = 1469598103934665603L;
        int root = newNode();
        nodes[root].identity();
        for (AdvancedModelBox box : rig.roots()) {
            walk(box, root);
        }
    }

    private int newNode() {
        if (nodeCount == nodes.length) {
            nodes = Arrays.copyOf(nodes, nodes.length + 128);
            for (int i = nodeCount; i < nodes.length; i++) {
                nodes[i] = new Matrix4f();
            }
        }
        return nodeCount++;
    }

    /** Percorre a árvore como o {@code AdvancedModelBox#render} do Citadel. */
    private void walk(AdvancedModelBox box, int parent) {
        if (!box.showModel || box.cubeList.isEmpty() && box.childModels.isEmpty()) {
            return;
        }
        int at = newNode();
        Matrix4f m = nodes[at].set(nodes[parent]);
        m.translate(box.rotationPointX / 16.0F, box.rotationPointY / 16.0F, box.rotationPointZ / 16.0F);
        if (box.rotateAngleZ != 0.0F) {
            m.rotate(rotation.rotationZ(box.rotateAngleZ));
        }
        if (box.rotateAngleY != 0.0F) {
            m.rotate(rotation.rotationY(box.rotateAngleY));
        }
        if (box.rotateAngleX != 0.0F) {
            m.rotate(rotation.rotationX(box.rotateAngleX));
        }
        boolean scaled = box.scaleX != 1.0F || box.scaleY != 1.0F || box.scaleZ != 1.0F;
        if (scaled) {
            m.scale(box.scaleX, box.scaleY, box.scaleZ);
        }
        String name = box.boxName;
        boolean isHead = "Head".equals(name);
        if (isHead) {
            currentHead = ++heads;
            if (rig.isAsleep(box)) {
                asleep |= 1 << currentHead;
            }
        }
        if (!box.cubeList.isEmpty()) {
            part(DragonMesh.baked(box), at, BODY);
        }
        List<MorphParts.Group> groups = geometry.get(name);
        for (int i = 0; i < groups.size(); i++) {
            group(groups.get(i), at);
        }
        for (int i = 0; i < eyeSpots.size(); i++) {
            DragonEyePainter.EyeSpot eye = eyeSpots.get(i);
            if ((currentHead == 0 || (asleep >> currentHead & 1) == 0) && eye.part().equals(name)) {
                if (spotCount == spots.length) {
                    spots = Arrays.copyOf(spots, spotCount + 8);
                    spotNode = Arrays.copyOf(spotNode, spotCount + 8);
                }
                spotNode[spotCount] = at;
                spots[spotCount++] = eye;
            }
        }
        ObjectList<BasicModelPart> children = box.childModels;
        if (scaled && !box.scaleChildren && !children.isEmpty()) {
            int whole = newNode();
            nodes[whole].set(nodes[at]).scale(1.0F / Math.max(box.scaleX, 1.0E-4F), 1.0F / Math.max(box.scaleY, 1.0E-4F),
                    1.0F / Math.max(box.scaleZ, 1.0E-4F));
            at = whole;
        }
        for (int i = 0; i < children.size(); i++) {
            if (children.get(i) instanceof AdvancedModelBox child) {
                walk(child, at);
            }
        }
        if (isHead) {
            currentHead = 0;
        }
    }

    private void group(MorphParts.Group g, int at) {
        if (g.sways()) {
            int swing = newNode();
            rotation.rotationYXZ(g.yawAt(time), g.pitchAt(time), g.rollAt(time));
            nodes[swing].set(nodes[at]).translate(g.px(), g.py(), g.pz()).rotate(rotation);
            at = swing;
        }
        float[][] layers = g.layers();
        for (int k = 0; k < layers.length; k++) {
            if (layers[k].length > 0) {
                part(layers[k], at, k + 1);
            }
        }
    }

    private void part(float[] box, int at, int type) {
        if (parts == boxes.length) {
            int n = parts * 2;
            boxes = Arrays.copyOf(boxes, n);
            node = Arrays.copyOf(node, n);
            bone = Arrays.copyOf(bone, n);
            kind = Arrays.copyOf(kind, n);
            head = Arrays.copyOf(head, n);
        }
        if (boneNode != at) {
            boneNode = at;
            if (bones == nodeOfBone.length) {
                nodeOfBone = Arrays.copyOf(nodeOfBone, bones * 2);
            }
            nodeOfBone[bones++] = at;
        }
        boxes[parts] = box;
        node[parts] = at;
        bone[parts] = bones - 1;
        kind[parts] = (byte) type;
        head[parts] = (byte) currentHead;
        parts++;
        shape = (shape ^ System.identityHashCode(box)) * 1099511628211L;
        shape = (shape ^ (bones << 8 | type << 4 | currentHead)) * 1099511628211L;
    }

    int parts() {
        return parts;
    }

    float[] boxes(int part) {
        return boxes[part];
    }

    Matrix4f pose(int part) {
        return nodes[node[part]];
    }

    int bone(int part) {
        return bone[part];
    }

    int kind(int part) {
        return kind[part];
    }

    int head(int part) {
        return head[part];
    }

    int bones() {
        return bones;
    }

    Matrix4f bonePose(int bone) {
        return nodes[nodeOfBone[bone]];
    }

    /** Muda quando as caixas, ou a parte em que cada uma vai, mudam; a pose não conta. */
    long shape() {
        return shape;
    }

    int heads() {
        return heads;
    }

    /** Cabeças que cochilam, em bits (a primeira cabeça é o bit 1). */
    int asleep() {
        return asleep;
    }

    int spots() {
        return spotCount;
    }

    DragonEyePainter.EyeSpot spot(int i) {
        return spots[i];
    }

    Matrix4f spotPose(int i) {
        return nodes[spotNode[i]];
    }
}
