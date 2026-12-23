package com.glitchcat.poisondragons.client.render.mutation;

import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.TabulaModel;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.bond.BondHolder;
import com.glitchcat.poisondragons.bond.DragonBond;
import com.glitchcat.poisondragons.bond.Gesture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * As animações de carinho, somadas à pose que o Ice and Fire deu ao dragão no quadro: pescoço e cabeça vão até o dono, a cauda
 * abana, a asa abre sobre ele. Tudo calculado na hora a partir do tempo do gesto e de onde o dono está, então serve para
 * qualquer tamanho de dragão, para os nativos e para os mutantes (as cabeças, caudas e asas extras copiam a pose depois).
 */
final class GesturePose {
    private static final String[] WING = {"arm%s1", "arm%s2", "finger%s1.1", "finger%s2.1", "finger%s3.1", "finger%s4.1",
            "membrane%s1", "membrane%s2", "membrane%s3", "membrane%s4", "membrane%s6"};
    /** Asa esquerda aberta (pose de pairar do Ice and Fire), em graus; na direita, y e z trocam de sinal. */
    static final float[][] OPEN_WING = {{6, -3, -112}, {-44, 0, 5}, {33, 0, 0}, {65, 0, 0}, {99, 0, 0}, {133, 0, 0},
            {5, 0, 0}, {5, 0, 0}, {5, 0, 0}, {5, 0, 0}, {-83, 0, 1}};

    /** Aninhado: ângulos (x, y, z) do pescoço, da base à cabeça, e da cauda. */
    private static final float[][] NEST_NECK = {{0.15F, 0.28F, -0.10F}, {-0.05F, 0.62F, 0F}, {0F, 0.74F, 0F}, {-0.18F, 0.36F, -0.26F}};
    private static final float[][] NEST_TAIL = {{-0.10F, -0.34F, -0.12F}, {-0.10F, -0.42F, -0.04F}, {0.11F, -0.48F, -0.04F}, {0.04F, -0.50F, 0F}, {0.18F, -0.58F, 0F}};

    private static void toward(AdvancedModelBox box, float[] angles, float k, float pitch) {
        box.rotateAngleX += (pitch - box.rotateAngleX) * k;
        box.rotateAngleY += (angles[1] - box.rotateAngleY) * k;
        box.rotateAngleZ += (angles[2] - box.rotateAngleZ) * k;
    }

    private GesturePose() {
    }

    /** As partes da asa de um lado, ou null se o modelo não é o esperado. */
    static AdvancedModelBox[] wing(TabulaModel model, String side) {
        AdvancedModelBox[] out = new AdvancedModelBox[WING.length];
        for (int i = 0; i < WING.length; i++) {
            out[i] = model.getCube(String.format(WING[i], side));
            if (out[i] == null) {
                return null;
            }
        }
        return out;
    }

    static void apply(MutationRig rig, EntityDragonBase dragon, float age) {
        DragonBond bond = ((BondHolder) dragon).poisondragons$bondIfPresent();
        if (bond == null || bond.playing == null && bond.fading == null) {
            return;
        }
        float still = 1F - Math.min(1F, Math.max(dragon.sleepProgress, Math.max(dragon.hoverProgress, dragon.flyProgress)) / 20F);
        if (bond.fading != null) {
            if (age >= bond.fading.end) {
                bond.fading = null;
            } else {
                pose(rig, dragon, bond.fading, age, bond.fading.weight(age) * still);
            }
        }
        if (bond.playing != null) {
            if (age >= bond.playing.end) {
                bond.playing = null;
            } else {
                pose(rig, dragon, bond.playing, age, bond.playing.weight(age) * (bond.playing.gesture == Gesture.SNUGGLE ? 1F : still));
            }
        }
    }

    private static void pose(MutationRig rig, EntityDragonBase dragon, DragonBond.Playing p, float age, float w) {
        if (w <= 0.001F) {
            return;
        }
        float t = age - p.start;
        Entity target = p.target < 0 ? null : dragon.level().getEntity(p.target);
        float yaw = 0F;    // para onde o dono está, a partir da frente do corpo: + é a direita do dragão
        float down = 0.2F; // quanto o pescoço desce (+) ou sobe (-) para a cabeça chegar na altura dele
        float back = 0F;   // quanto o pescoço se recolhe, de 0 a 1, com o dono mais perto do que o focinho alcança
        if (target != null) {
            float partial = Mth.clamp(age - dragon.tickCount, 0F, 1F);
            double dx = Mth.lerp(partial, target.xo, target.getX()) - Mth.lerp(partial, dragon.xo, dragon.getX());
            double dz = Mth.lerp(partial, target.zo, target.getZ()) - Mth.lerp(partial, dragon.zo, dragon.getZ());
            float to = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90F;
            yaw = Mth.wrapDegrees(to - Mth.rotLerp(partial, dragon.yBodyRotO, dragon.yBodyRot)) * Mth.DEG_TO_RAD;
            float size = Math.max(0.5F, dragon.getRenderSize());
            float high = p.gesture == Gesture.LICK ? 0.92F : p.gesture == Gesture.PURR ? 0.78F : 0.7F;
            back = Mth.clamp((0.64F * size + 0.3F - (float) Math.sqrt(dx * dx + dz * dz)) / (0.22F * size), 0F, 1F);
            double head = dragon.getY() + (0.265F + 0.05F * dragon.sitProgress / 20F) * size;
            down = Mth.clamp((float) (head - target.getY() - target.getBbHeight() * high) / (0.231F * size), -0.95F, 1.25F);
        }
        float side = yaw >= 0F ? 1F : -1F;
        float near = Mth.clamp(yaw, -1.15F, 1.15F);
        switch (p.gesture) {
            case NUZZLE -> {
                float rub = Mth.sin(t * 0.30F);
                neck(rig, w * (down + 0.08F * Mth.sin(t * 0.60F)), w * (near + 0.20F * rub), 0F);
                recoil(rig, w * back);
                head(rig, w * -0.1F, w * -0.35F * rub, w * 0.55F * rub, 0F);
                wag(rig, w * 0.18F, t * 0.22F, 0F);
                rig.closeEyes(rig.neck[3]);
            }
            case LICK -> {
                float stroke = Mth.sin(t * 0.35F);
                neck(rig, w * (down - 0.10F * stroke), w * near, 0F);
                recoil(rig, w * back);
                head(rig, w * (0.05F - 0.28F * stroke), 0F, w * 0.12F * Mth.sin(t * 0.17F), w * (0.34F + 0.12F * stroke));
                wag(rig, w * 0.25F, t * 0.30F, 0F);
            }
            case CARRY -> {
                neck(rig, w * -0.12F, 0F, 0F);
                head(rig, w * -0.12F, 0F, 0F, w * 0.24F);
                wag(rig, w * 0.22F, t * 0.30F, w * -0.10F);
            }
            case GIFT -> {
                float bow = hold(t, 4F, 16F, 26F, 36F);
                float hope = Mth.clamp((t - 34F) / 8F, 0F, 1F); // olha para o dono, de cabeça tombada
                neck(rig, w * (down * 0.6F * bow + 0.35F * bow - 0.15F * hope), w * near, 0F);
                head(rig, w * 0.1F * bow, 0F, w * 0.38F * hope * side, w * (t < 24F ? 0.24F : 0.5F * (1F - Mth.clamp((t - 27F) / 7F, 0F, 1F))));
                wag(rig, w * 0.30F, t * 0.45F, w * -0.12F);
            }
            case GUARD -> {
                float scan = Mth.sin(t * 0.035F);
                neck(rig, w * -0.34F, w * 0.55F * scan, 0F);
                head(rig, w * 0.12F, w * 0.35F * Mth.sin(t * 0.035F + 0.5F), 0F, 0F);
                wag(rig, w * 0.05F, t * 0.05F, 0F);
            }
            case CURL -> {
                float breath = Mth.sin(t * 0.07F) * 0.025F;
                neck(rig, w * (0.62F + breath), w * side * 0.85F, 0F);
                head(rig, w * -0.25F, w * side * 0.35F, w * side * 0.25F, 0F);
                for (AdvancedModelBox box : rig.tail) {
                    // a cauda dá a volta pelo mesmo lado e fecha o círculo em torno do dono
                    box.rotateAngleY -= w * side * 0.42F;
                }
                rig.closeEyes(rig.neck[3]);
            }
            case SNUGGLE -> {
                // o Ice and Fire já o deita como quem dorme, mas cada corpo se curva de um jeito: aqui todos fecham o anel para a
                // direita, onde o dono está, com o focinho de um lado e a cauda do outro
                float breath = Mth.sin(t * 0.055F);
                // o de raio dorme de peito erguido, apoiado nas asas: o corpo fica, e é o pescoço que desce o que falta
                float raised = Math.max(0F, 0.217F - rig.bodyUpper.rotateAngleX);
                boolean upright = raised > 0.3F;
                for (int i = 0; i < 4; i++) {
                    toward(rig.neck[i], NEST_NECK[i], w, NEST_NECK[i][0] + (upright && i < 3 ? raised * 0.45F : 0F));
                }
                for (int i = 0; i < rig.tail.length; i++) {
                    float[] bend = NEST_TAIL[Math.min(i, NEST_TAIL.length - 1)];
                    toward(rig.tail[i], bend, w, upright ? rig.tail[i].rotateAngleX : bend[0]);
                }
                rig.bodyUpper.rotateAngleX += 0.014F * breath * w;
                rig.jaw.rotateAngleX += (rig.jaw.defaultRotationX - rig.jaw.rotateAngleX) * w;
                rig.bodyLower.rotateAngleX += (-0.264F - 0.010F * breath - rig.bodyLower.rotateAngleX) * w;
                rig.closeEyes(rig.neck[3]);
            }
            case SCRUFF -> {
                float bow = hold(t, 6F, 22F, 60F, 61F); // desce, abre a boca e fecha na gola
                neck(rig, w * (down * bow - 0.1F * (1F - bow)), w * near, 0F);
                recoil(rig, w * back);
                head(rig, w * 0.12F * bow, 0F, 0F, w * 0.5F * hold(t, 8F, 16F, 21F, 26F));
                wag(rig, w * 0.2F, t * 0.25F, 0F);
            }
            case HAUL -> {
                neck(rig, w * -0.30F, 0F, 0F);
                head(rig, w * 0.12F, 0F, w * 0.03F * Mth.sin(t * 0.12F), w * 0.12F);
                wag(rig, w * 0.18F, t * 0.2F, w * -0.08F);
            }
            case PLAY -> {
                float phase = t % 24F;
                float jump = t > 18F && phase < 12F ? Mth.sin(phase / 12F * Mth.PI) : 0F;
                float bow = w * (1F - jump) * 0.26F;
                rig.bodyUpper.rotateAngleX += bow;
                rig.bodyLower.rotateAngleX -= bow * 0.6F;
                rig.bodyUpper.rotationPointY += w * ((1F - jump) * 1.5F - jump * 5F);
                for (AdvancedModelBox[] thigh : new AdvancedModelBox[][]{rig.thighL, rig.thighR}) {
                    thigh[0].rotateAngleX -= bow * 0.4F - w * jump * 0.35F;
                }
                neck(rig, w * (0.05F - bow), w * (near * 0.7F + 0.16F * Mth.sin(t * 0.26F)), 0F);
                head(rig, w * -0.2F, 0F, w * 0.32F * Mth.sin(t * 0.13F), w * 0.16F);
                wag(rig, w * 0.48F, t * 0.62F, w * -0.22F);
                openWing(rig.wingL, false, w * 0.22F * jump);
                openWing(rig.wingR, true, w * 0.22F * jump);
            }
            case GREET -> {
                float up = hold(t, 2F, 12F, 26F, 38F);
                neck(rig, w * (-0.45F * up + 0.10F), w * near, 0F);
                head(rig, w * (0.18F * Mth.sin(t * 0.5F)), 0F, w * 0.2F * Mth.sin(t * 0.2F), w * 0.35F * up);
                wag(rig, w * 0.42F, t * 0.55F, w * -0.18F);
                openWing(rig.wingL, false, w * 0.20F * up);
                openWing(rig.wingR, true, w * 0.20F * up);
            }
            case HUFF -> {
                // vira a cara para o lado oposto, de queixo erguido, e dá um tranco ao bufar
                float puff = hold(t, 3F, 6F, 8F, 16F);
                neck(rig, w * (-0.28F + 0.16F * puff), w * (near * 0.15F - side * 0.75F), 0F);
                head(rig, w * (-0.22F + 0.35F * puff), w * -side * 0.35F, 0F, w * 0.14F * puff);
                wag(rig, w * 0.10F, t * 0.12F, w * 0.12F * Math.max(0F, Mth.sin(t * 0.5F)));
            }
            case PURR -> {
                neck(rig, w * (down * 0.8F + 0.05F * Mth.sin(t * 0.28F)), w * near * 0.85F, 0F);
                recoil(rig, w * back);
                head(rig, w * -0.12F, w * 0.12F * Mth.sin(t * 0.21F), w * side * (0.34F + 0.06F * Mth.sin(t * 0.42F)), 0F);
                wag(rig, w * 0.16F, t * 0.16F, 0F);
                rig.closeEyes(rig.neck[3]);
            }
            case SHELTER -> {
                neck(rig, w * -0.08F, w * side * 0.55F, 0F);
                head(rig, w * 0.18F, w * side * 0.3F, 0F, 0F);
                openWing(side > 0F ? rig.wingR : rig.wingL, side > 0F, w * (0.97F + 0.03F * Mth.sin(t * 0.09F)));
                wag(rig, w * 0.06F, t * 0.08F, 0F);
            }
            default -> {
            }
        }
    }

    /** Sobe entre a e b, fica, desce entre c e d. */
    private static float hold(float t, float a, float b, float c, float d) {
        float k = Math.min(Mth.clamp((t - a) / (b - a), 0F, 1F), Mth.clamp((d - t) / (d - c), 0F, 1F));
        return k * k * (3F - 2F * k);
    }

    /** Dobra o pescoço inteiro; a cabeça desfaz parte da inclinação para continuar olhando para a frente. */
    private static void neck(MutationRig rig, float pitch, float yaw, float roll) {
        AdvancedModelBox[] n = rig.neck;
        n[0].rotateAngleX += pitch * 0.45F;
        n[1].rotateAngleX += pitch * 0.35F;
        n[2].rotateAngleX += pitch * 0.20F;
        n[3].rotateAngleX -= pitch * 0.70F;
        n[0].rotateAngleY += yaw * 0.36F;
        n[1].rotateAngleY += yaw * 0.30F;
        n[2].rotateAngleY += yaw * 0.20F;
        n[3].rotateAngleY += yaw * 0.14F;
        n[2].rotateAngleZ += roll;
    }

    /** Recolhe o pescoço em S: a base sobe e a ponta volta a descer, e a cabeça fica mais perto do peito. */
    private static void recoil(MutationRig rig, float k) {
        AdvancedModelBox[] n = rig.neck;
        n[0].rotateAngleX -= k * 0.95F;
        n[1].rotateAngleX += k * 0.55F;
        n[2].rotateAngleX += k * 0.95F;
        n[3].rotateAngleX -= k * 0.55F;
    }

    private static void head(MutationRig rig, float pitch, float yaw, float roll, float jaw) {
        AdvancedModelBox head = rig.neck[3];
        head.rotateAngleX += pitch;
        head.rotateAngleY += yaw;
        head.rotateAngleZ += roll;
        rig.jaw.rotateAngleX += jaw;
    }

    /** Abana a cauda em onda, da base para a ponta; {@code lift} levanta (-) ou abaixa (+). */
    private static void wag(MutationRig rig, float amount, float phase, float lift) {
        for (int i = 0; i < rig.tail.length; i++) {
            rig.tail[i].rotateAngleY += amount * Mth.sin(phase - i * 0.55F);
            rig.tail[i].rotateAngleX += i == 0 ? lift : 0F;
        }
    }

    /** Leva uma asa da pose atual para a aberta. */
    private static void openWing(AdvancedModelBox[] wing, boolean right, float k) {
        if (wing == null || k <= 0F) {
            return;
        }
        float s = right ? -1F : 1F;
        for (int i = 0; i < wing.length; i++) {
            float[] open = OPEN_WING[i];
            AdvancedModelBox box = wing[i];
            box.rotateAngleX += (open[0] * Mth.DEG_TO_RAD - box.rotateAngleX) * k;
            box.rotateAngleY += (s * open[1] * Mth.DEG_TO_RAD - box.rotateAngleY) * k;
            box.rotateAngleZ += (s * open[2] * Mth.DEG_TO_RAD - box.rotateAngleZ) * k;
        }
    }
}
