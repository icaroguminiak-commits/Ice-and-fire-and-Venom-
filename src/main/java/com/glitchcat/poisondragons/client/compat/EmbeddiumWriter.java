package com.glitchcat.poisondragons.client.compat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.caffeinemc.mods.sodium.api.vertex.format.common.ModelVertex;
import org.lwjgl.system.MemoryStack;

/** Os blocos de vértices do {@link VertexSink} na API do Embeddium. Só é carregada com ele instalado. */
final class EmbeddiumWriter implements VertexSink.Writer {
    EmbeddiumWriter() {
        if (ModelVertex.STRIDE != VertexSink.STRIDE) {
            throw new LinkageError("formato de vértice diferente");
        }
    }

    @Override
    public boolean accepts(VertexConsumer out) {
        return VertexBufferWriter.tryOf(out) != null;
    }

    /** A pilha de memória da thread de render, guardada: achá-la a cada bloco custava uma busca em ThreadLocal. */
    private Thread owner;
    private MemoryStack stack;

    @Override
    public void push(VertexConsumer out, long vertices, int count) {
        Thread thread = Thread.currentThread();
        if (thread != this.owner) {
            this.owner = thread;
            this.stack = MemoryStack.stackGet();
        }
        VertexBufferWriter writer = (VertexBufferWriter) out;
        int chunk = VertexSink.chunk(this.stack.getPointer());
        for (int done = 0; done < count; done += chunk) {
            // um quadro por pedaço: o que o Embeddium reserva na pilha só volta quando o quadro fecha
            MemoryStack s = this.stack.push();
            try {
                writer.push(s, vertices + (long) done * VertexSink.STRIDE, Math.min(chunk, count - done), ModelVertex.FORMAT);
            } finally {
                s.pop();
            }
        }
    }
}
