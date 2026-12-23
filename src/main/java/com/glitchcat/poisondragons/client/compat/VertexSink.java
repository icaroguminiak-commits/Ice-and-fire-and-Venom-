package com.glitchcat.poisondragons.client.compat;

import com.glitchcat.poisondragons.PoisonDragons;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraftforge.fml.ModList;
import org.lwjgl.system.MemoryUtil;

/**
 * Entrega muitos vértices de uma vez. O caminho do jogo chama meia dúzia de métodos por vértice, e com shaders cada face
 * ainda calcula tangentes lendo o que acabou de ser escrito; com o Embeddium, os vértices vão em blocos já montados, que
 * ele e o Oculus convertem direto na memória. Sem o Embeddium (ou se a versão dele for outra), vale o caminho do jogo.
 * <p>
 * Uso: {@link #begin}, {@link #add} de quatro em quatro e {@link #end}. Só na thread de render.
 */
public final class VertexSink {
    /** Bytes por vértice: posição, cor, textura, overlay, luz e normal. */
    static final int STRIDE = 36;
    private static final int CAPACITY = 1024;

    /** Quem recebe os blocos. Fica numa classe à parte para o jogo só procurar as do Embeddium se ele existir. */
    interface Writer {
        /** Se {@code out} aceita blocos prontos. */
        boolean accepts(VertexConsumer out);

        void push(VertexConsumer out, long vertices, int count);
    }

    private static final Writer WRITER = writer();
    private static final VertexSink INSTANCE = new VertexSink();

    private final long memory = MemoryUtil.nmemAlloc((long) CAPACITY * STRIDE);
    private VertexConsumer out;
    private boolean blocks;
    private int count;
    private int light;
    private int overlay;

    private VertexSink() {
    }

    private static Writer writer() {
        if (!ModList.get().isLoaded("embeddium")) {
            return null;
        }
        try {
            return (Writer) Class.forName("com.glitchcat.poisondragons.client.compat.EmbeddiumWriter").getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException | LinkageError e) {
            PoisonDragons.LOGGER.warn("Envio rápido de vértices indisponível nesta versão do Embeddium: {}", e.toString());
            return null;
        }
    }

    /**
     * Quantos vértices mandar por vez ao Embeddium. Cada desvio do caminho (contorno de brilho, outro mod que duplica o
     * desenho, a conversão do Oculus) copia o bloco na pilha de memória da thread, que tem só 64 KB e pode já estar em uso
     * por outros mods (crash "Out of stack space"). O bloco usa no máximo um oitavo do que está livre, contando 64 bytes
     * por vértice convertido: com a pilha vazia, 128 vértices (4,5 KB).
     */
    public static int chunk(int freeBytes) {
        return Math.max(4, Math.min(128, freeBytes / 8 / 64) & ~3);
    }

    public static VertexSink begin(VertexConsumer out, int light, int overlay) {
        VertexSink sink = INSTANCE;
        sink.out = out;
        sink.blocks = WRITER != null && WRITER.accepts(out);
        sink.count = 0;
        sink.light = light;
        sink.overlay = overlay;
        return sink;
    }

    /** Cor no formato do vértice (ABGR). */
    public static int color(float r, float g, float b, float a) {
        return (int) (r * 255F) & 255 | ((int) (g * 255F) & 255) << 8 | ((int) (b * 255F) & 255) << 16 | ((int) (a * 255F) & 255) << 24;
    }

    /** Normal (já com comprimento 1) no formato do vértice. */
    public static int normal(float x, float y, float z) {
        return (int) (x * 127F) & 255 | ((int) (y * 127F) & 255) << 8 | ((int) (z * 127F) & 255) << 16;
    }

    public void add(float x, float y, float z, int color, float u, float v, int normal) {
        if (!blocks) {
            out.vertex(x, y, z, (color & 255) / 255F, (color >> 8 & 255) / 255F, (color >> 16 & 255) / 255F, (color >>> 24) / 255F,
                    u, v, overlay, light, (byte) normal / 127F, (byte) (normal >> 8) / 127F, (byte) (normal >> 16) / 127F);
            return;
        }
        long p = memory + (long) count * STRIDE;
        MemoryUtil.memPutFloat(p, x);
        MemoryUtil.memPutFloat(p + 4, y);
        MemoryUtil.memPutFloat(p + 8, z);
        MemoryUtil.memPutInt(p + 12, color);
        MemoryUtil.memPutFloat(p + 16, u);
        MemoryUtil.memPutFloat(p + 20, v);
        MemoryUtil.memPutInt(p + 24, overlay);
        MemoryUtil.memPutInt(p + 28, light);
        MemoryUtil.memPutInt(p + 32, normal);
        if (++count == CAPACITY) {
            flush();
        }
    }

    public void end() {
        flush();
        out = null;
    }

    private void flush() {
        if (count > 0) {
            WRITER.push(out, memory, count);
            count = 0;
        }
    }
}
