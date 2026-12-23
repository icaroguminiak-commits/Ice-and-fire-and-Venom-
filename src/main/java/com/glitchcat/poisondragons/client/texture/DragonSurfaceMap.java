package com.glitchcat.poisondragons.client.texture;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Mapa de superfície de um modelo tabula do Ice and Fire: para cada texel da textura, o ponto 3D (espaço do modelo,
 * pose "ground") da face de cubo que o usa, a coordenada ao longo do "esqueleto" (cabeça → cauda), a face e se é
 * membrana de asa. É o que deixa os desenhos contínuos no corpo, em vez de recortados pela planificação da textura.
 */
public final class DragonSurfaceMap {
    public final int width;
    public final int height;
    /** x, y, z por texel (3 floats por texel). */
    public final float[] pos;
    /** Coordenada ao longo do esqueleto, por texel. */
    public final float[] spine;
    /** Índice da face (em {@link #faceNames}) por texel; -1 = nenhuma. */
    public final int[] face;
    public final boolean[] membrane;
    /** Normal da face (espaço do modelo, y para baixo), 3 floats por texel. */
    public final float[] normal;
    public final List<String> faceNames = new ArrayList<>();
    /** Retângulos de textura de cada face de cada cubo (na ordem do modelo). */
    public final List<FaceRect> rects = new ArrayList<>();
    /** z médio dos texels da cabeça e da ponta da cauda (para o degradê cabeça → cauda). */
    public float headZ = -20F;
    public float tailZ = 40F;
    /** Maior |x| das membranas das asas (para o degradê rumo às pontas das asas). */
    public float membraneMaxX = 30F;

    /**
     * Retângulo de uma face na textura (pixels). {@code dir}: 0 = +x, 1 = −x, 2 = cima (y mínimo), 3 = baixo,
     * 4 = frente (−z), 5 = trás (+z).
     *
     * @param local os quatro cantos da face no sistema da própria parte (unidades do modelo)
     */
    public record FaceRect(String name, int dir, double u0, double v0, double u1, double v1, double[][] local) {
        /** Ponto da parte (coordenadas locais) desenhado pelo pixel (u, v) da textura. */
        public double[] localAt(double u, double v) {
            double s = (u - u0) / (u1 - u0);
            double r = (v - v0) / (v1 - v0);
            double[] out = new double[3];
            for (int k = 0; k < 3; k++) {
                out[k] = local[1][k] * (1 - s) * (1 - r) + local[0][k] * s * (1 - r) + local[2][k] * (1 - s) * r + local[3][k] * s * r;
            }
            return out;
        }

        public double minU() {
            return Math.min(u0, u1);
        }

        public double maxU() {
            return Math.max(u0, u1);
        }

        public double minV() {
            return Math.min(v0, v1);
        }

        public double maxV() {
            return Math.max(v0, v1);
        }
    }

    private DragonSurfaceMap(int width, int height) {
        this.width = width;
        this.height = height;
        int n = width * height;
        this.pos = new float[n * 3];
        this.spine = new float[n];
        this.face = new int[n];
        this.membrane = new boolean[n];
        this.normal = new float[n * 3];
        java.util.Arrays.fill(face, -1);
    }

    /** Lê {@code assets/iceandfire/models/tabula/<folder>/<folder>_ground.tbl} e rasteriza na resolução dada. */
    public static DragonSurfaceMap build(String folder, int width, int height) throws IOException {
        JsonObject model = readModel(new ResourceLocation("iceandfire", "models/tabula/" + folder + "/" + folder + "_ground.tbl"));
        DragonSurfaceMap map = new DragonSurfaceMap(width, height);
        double kx = width / model.get("textureWidth").getAsDouble();
        List<Face> faces = new ArrayList<>();
        List<CubeInfo> cubes = new ArrayList<>();
        double[][] identity = {{1, 0, 0, 0}, {0, 1, 0, 0}, {0, 0, 1, 0}, {0, 0, 0, 1}};
        for (JsonElement c : model.getAsJsonArray("cubes")) {
            walk(c.getAsJsonObject(), identity, null, kx, faces, cubes, map.faceNames);
        }
        map.rasterize(faces, cubes);
        for (Face f : faces) {
            map.rects.add(new FaceRect(map.faceNames.get(f.nameIndex), f.dir, f.u0, f.v0, f.u1, f.v1, f.local));
        }
        map.measure();
        return map;
    }

    private static JsonObject readModel(ResourceLocation location) throws IOException {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(location);
        if (resource.isEmpty()) {
            throw new IOException("modelo não encontrado: " + location);
        }
        try (InputStream in = resource.get().open(); ZipInputStream zip = new ZipInputStream(in)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.getName().equals("model.json")) {
                    return JsonParser.parseReader(new InputStreamReader(zip, StandardCharsets.UTF_8)).getAsJsonObject();
                }
            }
        }
        throw new IOException("model.json ausente em " + location);
    }

    // ------------------------------------------------------------------------------------------------ geometria

    private record Face(double u0, double v0, double u1, double v1, double[][] corners, double[][] local, int nameIndex, int dir,
                        double[] normal) {
    }

    private record CubeInfo(int start, int end, double[] origin, double[] dir, double along, boolean membrane) {
    }

    private static double[] vec(JsonObject o, String key) {
        JsonArray a = o.getAsJsonArray(key);
        return new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
    }

    private static double[][] mul(double[][] a, double[][] b) {
        double[][] r = new double[4][4];
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                double s = 0;
                for (int k = 0; k < 4; k++) {
                    s += a[i][k] * b[k][j];
                }
                r[i][j] = s;
            }
        }
        return r;
    }

    private static double[][] translate(double x, double y, double z) {
        return new double[][]{{1, 0, 0, x}, {0, 1, 0, y}, {0, 0, 1, z}, {0, 0, 0, 1}};
    }

    private static double[][] rotX(double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new double[][]{{1, 0, 0, 0}, {0, c, -s, 0}, {0, s, c, 0}, {0, 0, 0, 1}};
    }

    private static double[][] rotY(double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new double[][]{{c, 0, s, 0}, {0, 1, 0, 0}, {-s, 0, c, 0}, {0, 0, 0, 1}};
    }

    private static double[][] rotZ(double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new double[][]{{c, -s, 0, 0}, {s, c, 0, 0}, {0, 0, 1, 0}, {0, 0, 0, 1}};
    }

    private static double[] apply(double[][] m, double[] p) {
        return new double[]{
                m[0][0] * p[0] + m[0][1] * p[1] + m[0][2] * p[2] + m[0][3],
                m[1][0] * p[0] + m[1][1] * p[1] + m[1][2] * p[2] + m[1][3],
                m[2][0] * p[0] + m[2][1] * p[1] + m[2][2] * p[2] + m[2][3]};
    }

    private static void walk(JsonObject cube, double[][] parent, CubeInfo parentInfo, double kx, List<Face> faces, List<CubeInfo> cubes,
                             List<String> names) {
        double[] p = vec(cube, "position");
        double[] r = vec(cube, "rotation");
        double[][] m = mul(parent, translate(p[0], p[1], p[2]));
        m = mul(m, rotZ(Math.toRadians(r[2])));
        m = mul(m, rotY(Math.toRadians(r[1])));
        m = mul(m, rotX(Math.toRadians(r[0])));
        double[] origin = apply(m, new double[]{0, 0, 0});
        JsonArray children = cube.getAsJsonArray("children");

        // direção do "osso": média das origens dos filhos
        double[] acc = new double[3];
        int count = 0;
        for (JsonElement ch : children) {
            double[] cp = apply(m, vec(ch.getAsJsonObject(), "position"));
            double dx = cp[0] - origin[0], dy = cp[1] - origin[1], dz = cp[2] - origin[2];
            if (Math.sqrt(dx * dx + dy * dy + dz * dz) > 0.5) {
                acc[0] += dx;
                acc[1] += dy;
                acc[2] += dz;
                count++;
            }
        }
        double[] dir;
        double len = Math.sqrt(acc[0] * acc[0] + acc[1] * acc[1] + acc[2] * acc[2]);
        if (count > 0 && len > 1e-6) {
            dir = new double[]{acc[0] / len, acc[1] / len, acc[2] / len};
        } else {
            dir = parentInfo != null ? parentInfo.dir : new double[]{0, 0, 1};
        }
        double along = 0;
        if (parentInfo != null) {
            along = parentInfo.along;
            for (int k = 0; k < 3; k++) {
                along += (origin[k] - parentInfo.origin[k]) * parentInfo.dir[k];
            }
        }
        String name = cube.get("name").getAsString();
        CubeInfo info = new CubeInfo(faces.size(), 0, origin, dir, along, name.toLowerCase().contains("membrane"));
        addFaces(cube, m, kx, faces, name, names);
        cubes.add(new CubeInfo(info.start, faces.size(), origin, dir, along, info.membrane));
        for (JsonElement ch : children) {
            walk(ch.getAsJsonObject(), m, info, kx, faces, cubes, names);
        }
    }

    private static void addFaces(JsonObject cube, double[][] m, double kx, List<Face> faces, String name, List<String> names) {
        double[] dim = vec(cube, "dimensions");
        double[] off = vec(cube, "offset");
        JsonArray tx = cube.getAsJsonArray("txOffset");
        double u = tx.get(0).getAsDouble();
        double v = tx.get(1).getAsDouble();
        double w = dim[0], h = dim[1], d = dim[2];
        double x0 = off[0], y0 = off[1], z0 = off[2];
        double x1 = x0 + w, y1 = y0 + h, z1 = z0 + d;
        if (cube.has("txMirror") && cube.get("txMirror").getAsBoolean()) {
            double t = x0;
            x0 = x1;
            x1 = t;
        }
        double[][] vtx = {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
        double f4 = u, f5 = u + d, f6 = u + d + w, f7 = u + d + w + w, f8 = u + d + w + d, f9 = u + d + w + d + w;
        double f10 = v, f11 = v + d, f12 = v + d + h;
        int[][] idx = {{5, 1, 2, 6}, {0, 4, 7, 3}, {5, 4, 0, 1}, {2, 3, 7, 6}, {1, 0, 3, 2}, {4, 5, 6, 7}};
        double[][] uv = {{f6, f11, f8, f12}, {f4, f11, f5, f12}, {f5, f10, f6, f11}, {f6, f11, f7, f10}, {f5, f11, f6, f12}, {f8, f11, f9, f12}};
        int nameIndex = names.indexOf(name);
        if (nameIndex < 0) {
            names.add(name);
            nameIndex = names.size() - 1;
        }
        // normal de cada face: direção local do eixo da face levada pela rotação do cubo (sem translação)
        double[][] localNormals = {{1, 0, 0}, {-1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
        boolean mirrored = cube.has("txMirror") && cube.get("txMirror").getAsBoolean();
        for (int f = 0; f < 6; f++) {
            double[][] corners = new double[4][];
            double[][] local = new double[4][];
            for (int k = 0; k < 4; k++) {
                local[k] = vtx[idx[f][k]];
                corners[k] = apply(m, local[k]);
            }
            double[] ln = localNormals[f];
            if (mirrored && f < 2) {
                ln = localNormals[1 - f];
            }
            double[] nrm = {m[0][0] * ln[0] + m[0][1] * ln[1] + m[0][2] * ln[2],
                    m[1][0] * ln[0] + m[1][1] * ln[1] + m[1][2] * ln[2],
                    m[2][0] * ln[0] + m[2][1] * ln[1] + m[2][2] * ln[2]};
            int dir = mirrored && f < 2 ? 1 - f : f;
            faces.add(new Face(uv[f][0] * kx, uv[f][1] * kx, uv[f][2] * kx, uv[f][3] * kx, corners, local, nameIndex, dir, nrm));
        }
    }

    private void rasterize(List<Face> faces, List<CubeInfo> cubes) {
        boolean[] covered = new boolean[width * height];
        for (CubeInfo cube : cubes) {
            for (int fi = cube.start; fi < cube.end; fi++) {
                Face f = faces.get(fi);
                double ua = Math.min(f.u0, f.u1), ub = Math.max(f.u0, f.u1);
                double va = Math.min(f.v0, f.v1), vb = Math.max(f.v0, f.v1);
                if (ub - ua < 1e-6 || vb - va < 1e-6) {
                    continue;
                }
                double[][] c = f.corners;
                for (int y = (int) Math.floor(va + 1e-6); y < (int) Math.ceil(vb - 1e-6); y++) {
                    for (int x = (int) Math.floor(ua + 1e-6); x < (int) Math.ceil(ub - 1e-6); x++) {
                        if (x < 0 || y < 0 || x >= width || y >= height) {
                            continue;
                        }
                        int i = y * width + x;
                        if (covered[i]) {
                            continue;
                        }
                        double s = (x + 0.5 - f.u0) / (f.u1 - f.u0);
                        double r = (y + 0.5 - f.v0) / (f.v1 - f.v0);
                        double a = 0;
                        for (int k = 0; k < 3; k++) {
                            double pk = c[1][k] * (1 - s) * (1 - r) + c[0][k] * s * (1 - r) + c[2][k] * (1 - s) * r + c[3][k] * s * r;
                            pos[i * 3 + k] = (float) pk;
                            a += (pk - cube.origin[k]) * cube.dir[k];
                        }
                        spine[i] = (float) (cube.along + a);
                        face[i] = f.nameIndex;
                        normal[i * 3] = (float) f.normal[0];
                        normal[i * 3 + 1] = (float) f.normal[1];
                        normal[i * 3 + 2] = (float) f.normal[2];
                        membrane[i] = cube.membrane;
                        covered[i] = true;
                    }
                }
            }
        }
        // texels sem face: copiam o vizinho coberto mais próximo (busca em largura)
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int i = 0; i < covered.length; i++) {
            if (covered[i]) {
                queue.add(i);
            }
        }
        int[] dx = {1, -1, 0, 0};
        int[] dy = {0, 0, 1, -1};
        while (!queue.isEmpty()) {
            int i = queue.poll();
            int x = i % width, y = i / width;
            for (int k = 0; k < 4; k++) {
                int nx = x + dx[k], ny = y + dy[k];
                if (nx < 0 || ny < 0 || nx >= width || ny >= height) {
                    continue;
                }
                int j = ny * width + nx;
                if (!covered[j]) {
                    System.arraycopy(pos, i * 3, pos, j * 3, 3);
                    System.arraycopy(normal, i * 3, normal, j * 3, 3);
                    spine[j] = spine[i];
                    face[j] = face[i];
                    membrane[j] = membrane[i];
                    covered[j] = true;
                    queue.add(j);
                }
            }
        }
    }

    /** Mede onde ficam a cabeça, a ponta da cauda e as pontas das asas. */
    private void measure() {
        double hz = 0, tz = 0, mx = 0;
        int hn = 0, tn = 0;
        String[] names = new String[faceNames.size()];
        for (int k = 0; k < names.length; k++) {
            names[k] = faceNames.get(k).toLowerCase();
        }
        for (int i = 0; i < face.length; i++) {
            if (face[i] < 0) {
                continue;
            }
            String nm = names[face[i]];
            float z = pos[i * 3 + 2];
            if (nm.equals("head") || nm.equals("headfront")) {
                hz += z;
                hn++;
            } else if (nm.equals("tail5") || nm.equals("club") || nm.equals("tail4")) {
                tz += z;
                tn++;
            }
            if (membrane[i]) {
                mx = Math.max(mx, Math.abs(pos[i * 3]));
            }
        }
        if (hn > 0) {
            headZ = (float) (hz / hn);
        }
        if (tn > 0) {
            tailZ = (float) (tz / tn);
        }
        if (mx > 1) {
            membraneMaxX = (float) mx;
        }
    }

    /** Primeira face com esse nome de cubo e direção, ou null. */
    public FaceRect rect(String cubeName, int dir) {
        for (FaceRect r : rects) {
            if (r.dir() == dir && r.name().equals(cubeName)) {
                return r;
            }
        }
        return null;
    }

    public String faceName(int texel) {
        int f = face[texel];
        return f >= 0 && f < faceNames.size() ? faceNames.get(f) : "";
    }
}
