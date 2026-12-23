package com.glitchcat.poisondragons.client.texture;

import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;
import com.glitchcat.poisondragons.genetics.DragonRank;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Pinta os olhos de um dragão sobre as texturas prontas: cor (uma por lado na heterocromia), quantidade (1 a 5) e os
 * olhos fluorescentes. Trabalha nas duas texturas: a do corpo e a dos olhos, que é desenhada brilhando no escuro.
 */
public final class DragonEyePainter {
    /**
     * Centro de um olho no sistema de coordenadas da parte do modelo (unidades do modelo), para o halo dos olhos
     * fluorescentes.
     */
    public record EyeSpot(String part, float x, float y, float z, int color) {
    }

    private final DragonSurfaceMap surf;
    private final DragonPhenotype ph;
    private final int width;
    private final int height;
    private final int[] body;
    /** Textura emissiva dos olhos, ou null nas texturas de olho fechado. */
    private final int[] eyes;
    private final boolean closed;
    private final List<EyeSpot> spots = new ArrayList<>();

    private DragonEyePainter(DragonSurfaceMap surf, DragonPhenotype ph, int width, int height, int[] body, int[] eyes) {
        this.surf = surf;
        this.ph = ph;
        this.width = width;
        this.height = height;
        this.body = body;
        this.eyes = eyes;
        this.closed = eyes == null;
    }

    /**
     * Recolore a textura dos olhos do Ice and Fire mantendo o brilho relativo; na heterocromia, cada lado da cabeça
     * recebe a sua cor (+x é o lado esquerdo do dragão).
     */
    public static int[] recolor(int[] base, DragonSurfaceMap surf, DragonPhenotype ph) {
        float[] left = ColorMath.toOklab(ph.eye());
        float[] right = ColorMath.toOklab(ph.eyeRight());
        boolean sides = ph.heterochromic() && surf != null && surf.pos.length == base.length * 3;
        float sum = 0;
        int count = 0;
        for (int px : base) {
            if ((px >>> 24) > 0) {
                sum += ColorMath.toOklab(px & 0xFFFFFF)[0];
                count++;
            }
        }
        float mean = count > 0 ? sum / count : 0.7f;
        int[] out = new int[base.length];
        for (int i = 0; i < base.length; i++) {
            int px = base[i];
            if ((px >>> 24) == 0) {
                continue;
            }
            float[] e = sides && surf.pos[i * 3] < 0 ? right : left;
            float l = ColorMath.toOklab(px & 0xFFFFFF)[0];
            out[i] = (px & 0xFF000000) | ColorMath.fromOklab(Math.max(0.1f, Math.min(0.99f, e[0] + (l - mean))), e[1], e[2]);
        }
        return out;
    }

    /**
     * Muda a quantidade de olhos e acende os fluorescentes. 1 olho: some o de um dos lados (sorteado pela semente);
     * 3 e 5 ganham um olho na testa; 4 e 5, um par extra nas bochechas. Com {@code eyes} null, os olhos novos saem
     * fechados (pálpebra).
     *
     * @param mask máscara dos olhos originais (texels opacos da textura de olhos do Ice and Fire)
     * @return centros dos olhos abertos, só quando são fluorescentes
     */
    public static List<EyeSpot> paint(DragonSurfaceMap surf, DragonPhenotype ph, int width, int height, int[] body, int[] eyes,
                                      boolean[] mask) {
        if (surf == null || ph.eyes() == 2 && !ph.neonEyes() && !ph.heterochromic() && ph.rank() == DragonRank.NONE) {
            return List.of();
        }
        DragonEyePainter p = new DragonEyePainter(surf, ph, width, height, body, eyes);
        int count = ph.eyes();
        if (count >= 4) {
            p.cheek(0, mask);
            p.cheek(1, mask);
        }
        boolean left = true;
        boolean right = true;
        if (count == 1) {
            left = ph.singleEyeOnLeft();
            right = !left;
            p.erase(mask, left ? -1 : 1);
        }
        if (count == 3 || count == 5) {
            p.brow();
        }
        if (!p.closed && (ph.neonEyes() || ph.rank() != DragonRank.NONE)) {
            if (left) {
                p.originalSpot(0, mask);
            }
            if (right) {
                p.originalSpot(1, mask);
            }
            if (ph.neonEyes()) {
                p.neon();
            }
        }
        return p.spots;
    }

    private int colorAt(int i) {
        return surf.pos[i * 3] < 0 ? ph.eyeRight() : ph.eye();
    }

    // ------------------------------------------------------------------------------------------------ olhos extras

    /** Retângulo de uma face em pixels inteiros. */
    private record Px(int x0, int y0, int x1, int y1) {
        static Px of(DragonSurfaceMap.FaceRect r) {
            return new Px((int) Math.ceil(r.minU()), (int) Math.ceil(r.minV()), (int) Math.floor(r.maxU()), (int) Math.floor(r.maxV()));
        }
    }

    /** Par extra: um olho na bochecha, embaixo e um pouco atrás do original. */
    private void cheek(int dir, boolean[] mask) {
        DragonSurfaceMap.FaceRect side = surf.rect("Head", dir);
        if (side == null) {
            return;
        }
        Px r = Px.of(side);
        boolean frontAtMinU = frontAtMinU(side);
        // olho original: até onde ele vai para trás (a partir da frente da face) e em que linha está
        int back = 3;
        int row = r.y0 + Math.max(1, (r.y1 - r.y0) / 4);
        int top = Integer.MAX_VALUE;
        int far = -1;
        for (int y = r.y0; y < r.y1; y++) {
            for (int x = r.x0; x < r.x1; x++) {
                if (mask[y * width + x]) {
                    top = Math.min(top, y);
                    far = Math.max(far, frontAtMinU ? x - r.x0 : r.x1 - 1 - x);
                }
            }
        }
        if (far >= 0) {
            back = far;
            row = top;
        }
        int fromFront = Math.min(back, r.x1 - r.x0 - 4);
        int y = Math.max(r.y0 + 1, Math.min(row + 3, r.y1 - 2));
        int x = frontAtMinU ? r.x0 + fromFront : r.x1 - 1 - fromFront;
        int step = frontAtMinU ? 1 : -1;
        // mesmo traço do Ice and Fire: 4x2 pixels, pupila preta no meio, um brilho claro e sobrancelha escura em cima
        String[] art = closed ? new String[]{".bb.", "dddd", ".ss."} : new String[]{".dd.", "iPLi", "iPii"};
        draw(x, y - 1, step, 1, art);
        spot(side, x + step * 1.5, y + 0.5);
    }

    /** Olho da testa, visto de cima e de frente: fenda no sentido do focinho. */
    private void brow() {
        DragonSurfaceMap.FaceRect top = surf.rect("HeadFront", 2);
        if (top == null) {
            return;
        }
        Px r = Px.of(top);
        boolean backAtMaxV = backAtMaxV(top);
        int cx = (r.x0 + r.x1) / 2;
        int hidden = rowsUnderSkull(cx, r.y0, r.y1, backAtMaxV);
        String[] art = closed ? new String[]{".bb.", "dddd", ".bb."} : new String[]{"diid", "iPLi", "diid"};
        int y = backAtMaxV ? r.y1 - 2 - hidden : r.y0 + 1 + hidden;
        int step = backAtMaxV ? -1 : 1;
        draw(cx - 2, y, 1, step, art);
        spot(top, cx, y + step + 0.5);
    }

    /** Quantas linhas do topo do focinho, a partir de trás, ficam debaixo do crânio (no dragão de gelo ele avança mais). */
    private int rowsUnderSkull(int x, int y0, int y1, boolean backAtMaxV) {
        DragonSurfaceMap.FaceRect skull = surf.rect("Head", 2);
        if (skull == null || x < 0 || x >= width) {
            return 0;
        }
        float front = Float.MAX_VALUE;
        int sx = clamp((int) ((skull.minU() + skull.maxU()) / 2), 0, width - 1);
        for (int y = Math.max(0, (int) Math.ceil(skull.minV())); y < Math.min(height, (int) Math.floor(skull.maxV())); y++) {
            front = Math.min(front, surf.pos[(y * width + sx) * 3 + 2]);
        }
        int hidden = 0;
        while (hidden < Math.min(4, y1 - y0 - 6)) {
            int y = backAtMaxV ? y1 - 1 - hidden : y0 + hidden;
            if (surf.pos[(y * width + x) * 3 + 2] <= front) {
                break;
            }
            hidden++;
        }
        return hidden;
    }

    /** Se a frente da cabeça (menor z) fica do lado de u mínimo da face. */
    private boolean frontAtMinU(DragonSurfaceMap.FaceRect r) {
        int y = clamp((int) ((r.minV() + r.maxV()) * 0.5), 0, height - 1);
        int x0 = clamp((int) r.minU(), 0, width - 1);
        int x1 = clamp((int) Math.ceil(r.maxU()) - 1, 0, width - 1);
        return surf.pos[(y * width + x0) * 3 + 2] < surf.pos[(y * width + x1) * 3 + 2];
    }

    private boolean backAtMaxV(DragonSurfaceMap.FaceRect r) {
        int x = clamp((int) ((r.minU() + r.maxU()) * 0.5), 0, width - 1);
        int y0 = clamp((int) r.minV(), 0, height - 1);
        int y1 = clamp((int) Math.ceil(r.maxV()) - 1, 0, height - 1);
        return surf.pos[(y1 * width + x) * 3 + 2] > surf.pos[(y0 * width + x) * 3 + 2];
    }

    /** Desenha um mapa de pixels: i íris, L brilho, P pupila, d contorno escuro, b e s pele sombreada (pálpebra). */
    private void draw(int x, int y, int dirU, int dirV, String[] art) {
        for (int r = 0; r < art.length; r++) {
            for (int c = 0; c < art[r].length(); c++) {
                int xx = x + c * dirU;
                int yy = y + r * dirV;
                if (xx < 0 || yy < 0 || xx >= width || yy >= height) {
                    continue;
                }
                int i = yy * width + xx;
                if ((body[i] >>> 24) == 0) {
                    continue;
                }
                int color = colorAt(i);
                int glow = 0;
                switch (art[r].charAt(c)) {
                    case 'i' -> body[i] = glow = 0xFF000000 | color;
                    case 'L' -> {
                        float[] e = ColorMath.toOklab(color);
                        body[i] = glow = 0xFF000000 | ColorMath.fromOklab(Math.min(0.98f, e[0] + 0.2f), e[1] * 0.45f, e[2] * 0.45f);
                    }
                    case 'P' -> body[i] = 0xFF000000;
                    case 'd' -> body[i] = darken(body[i], 0.4f);
                    case 'b' -> body[i] = darken(body[i], 0.8f);
                    case 's' -> body[i] = darken(body[i], 0.9f);
                    default -> {
                        continue;
                    }
                }
                if (eyes != null) {
                    eyes[i] = glow;
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ olho que falta

    /** Apaga o olho original de um lado ({@code side} = sinal de x): os texels viram a média dos vizinhos. */
    private void erase(boolean[] mask, int side) {
        int n = width * height;
        boolean[] hole = new boolean[n];
        for (int i = 0; i < n; i++) {
            if (!mask[i] || Math.signum(surf.pos[i * 3]) != side) {
                continue;
            }
            int x = i % width, y = i / width;
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int xx = x + dx, yy = y + dy;
                    if (xx >= 0 && yy >= 0 && xx < width && yy < height && (body[yy * width + xx] >>> 24) > 0) {
                        hole[yy * width + xx] = true;
                    }
                }
            }
            if (eyes != null) {
                eyes[i] = 0;
            }
        }
        // a pupila é preta e não está na máscara (só a íris brilha): segue os pixels quase pretos encostados nela
        growIntoBlack(hole, body, width);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int i = 0; i < n; i++) {
            if (hole[i]) {
                queue.add(i);
            }
        }
        int guard = queue.size() * 8 + 64;
        while (!queue.isEmpty() && guard-- > 0) {
            int i = queue.poll();
            int x = i % width, y = i / width;
            float r = 0, g = 0, b = 0;
            int c = 0;
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int xx = x + dx, yy = y + dy;
                    if (xx < 0 || yy < 0 || xx >= width || yy >= height) {
                        continue;
                    }
                    int j = yy * width + xx;
                    if (hole[j] || (body[j] >>> 24) == 0) {
                        continue;
                    }
                    r += (body[j] >> 16) & 255;
                    g += (body[j] >> 8) & 255;
                    b += body[j] & 255;
                    c++;
                }
            }
            if (c == 0) {
                queue.add(i);
                continue;
            }
            body[i] = (body[i] & 0xFF000000) | (Math.round(r / c) << 16) | (Math.round(g / c) << 8) | Math.round(b / c);
            hole[i] = false;
        }
    }

    /** Aumenta a máscara pelos pixels quase pretos encostados nela (a pupila não está na máscara da íris). */
    static void growIntoBlack(boolean[] mask, int[] body, int width) {
        int n = mask.length;
        for (int step = 0; step < 4; step++) {
            boolean[] before = mask.clone();
            for (int i = 0; i < n; i++) {
                if (before[i] || (body[i] >>> 24) == 0 || brightness(body[i]) > 40) {
                    continue;
                }
                int x = i % width;
                mask[i] = x > 0 && before[i - 1] || x < width - 1 && before[i + 1] || i >= width && before[i - width]
                        || i + width < n && before[i + width];
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ fluorescentes

    /** O olho inteiro acende (a pupila vira um tom escuro da mesma cor) e a luz vaza para as escamas em volta. */
    private void neon() {
        int n = width * height;
        boolean[] lit = new boolean[n];
        for (int i = 0; i < n; i++) {
            lit[i] = (eyes[i] >>> 24) > 0 && brightness(eyes[i]) > 8;
        }
        // pupila: pixels pretos da cabeça cercados pela íris
        boolean[] pupil = lit.clone();
        growIntoBlack(pupil, body, width);
        int radius = Math.max(2, Math.round(3F * width / 512F));
        int[] glow = new int[n];
        for (int i = 0; i < n; i++) {
            if (!pupil[i]) {
                continue;
            }
            int color = colorAt(i);
            float strength = lit[i] ? 1F : 0.5F;
            glow[i] = 0xFF000000 | scale(color, strength);
            body[i] = 0xFF000000 | scale(color, strength);
        }
        for (int i = 0; i < n; i++) {
            if (!lit[i]) {
                continue;
            }
            int x = i % width, y = i / width;
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    int xx = x + dx, yy = y + dy;
                    if (xx < 0 || yy < 0 || xx >= width || yy >= height) {
                        continue;
                    }
                    int j = yy * width + xx;
                    double d = Math.sqrt(dx * dx + dy * dy);
                    if (pupil[j] || d > radius || surf.face[j] != surf.face[i] || (body[j] >>> 24) == 0) {
                        continue;
                    }
                    int add = scale(colorAt(i), (float) (0.5 * (1 - d / (radius + 1))));
                    if (brightness(add) > brightness(glow[j])) {
                        glow[j] = 0xFF000000 | add;
                    }
                }
            }
        }
        System.arraycopy(glow, 0, eyes, 0, n);
    }

    /** Centro do olho original de um lado da cabeça. */
    private void originalSpot(int dir, boolean[] mask) {
        for (String part : new String[]{"Head", "HeadFront"}) {
            DragonSurfaceMap.FaceRect side = surf.rect(part, dir);
            if (side == null) {
                continue;
            }
            Px r = Px.of(side);
            double sx = 0, sy = 0;
            int c = 0;
            for (int y = Math.max(0, r.y0); y < Math.min(height, r.y1); y++) {
                for (int x = Math.max(0, r.x0); x < Math.min(width, r.x1); x++) {
                    if (mask[y * width + x]) {
                        sx += x + 0.5;
                        sy += y + 0.5;
                        c++;
                    }
                }
            }
            if (c > 0) {
                spot(side, sx / c, sy / c);
                return;
            }
        }
    }

    private void spot(DragonSurfaceMap.FaceRect face, double u, double v) {
        if (closed || !ph.neonEyes() && ph.rank() == DragonRank.NONE) {
            return;
        }
        double[] p = face.localAt(u, v);
        int i = clamp((int) v, 0, height - 1) * width + clamp((int) u, 0, width - 1);
        spots.add(new EyeSpot(face.name(), (float) p[0], (float) p[1], (float) p[2], colorAt(i)));
    }

    // ------------------------------------------------------------------------------------------------ utilitários

    static int brightness(int argb) {
        return Math.max((argb >> 16) & 255, Math.max((argb >> 8) & 255, argb & 255));
    }

    static int scale(int rgb, float mul) {
        int r = Math.round(((rgb >> 16) & 255) * mul);
        int g = Math.round(((rgb >> 8) & 255) * mul);
        int b = Math.round((rgb & 255) * mul);
        return (r << 16) | (g << 8) | b;
    }

    private static int darken(int argb, float mul) {
        return (argb & 0xFF000000) | scale(argb, mul);
    }

    private static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : Math.min(hi, v);
    }
}
