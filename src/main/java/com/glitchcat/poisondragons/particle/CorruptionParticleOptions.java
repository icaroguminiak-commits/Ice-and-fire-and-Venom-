package com.glitchcat.poisondragons.particle;

import com.glitchcat.poisondragons.registry.PDParticles;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Uma gota do jato de corrupção do dragão de bactéria. A posição de nascimento é um ponto do eixo do jato e a velocidade é
 * a do eixo; a partícula gira em volta dele.
 *
 * @param phase  ângulo inicial em volta do eixo (radianos); dois fios defasados de π formam a espiral dupla
 * @param radius distância do eixo (0 = núcleo: gota esticada na direção em que voa)
 * @param spin   quanto o ângulo anda por tique
 * @param tint   0 = rosa-choque, 1 = rosa pastel (bactéria); 2 a 4 = ectoplasma do dragão fantasma: azul, verde-piscina, púrpura;
 *               5 em diante = formas transcendidas (ver {@code Ascension#tint})
 *               -2 a 0 = ar do dragão dos ventos; {@link #VOID} a -3 = sopro do dragão do End
 * @param size   tamanho da gota
 */
public record CorruptionParticleOptions(float phase, float radius, float spin, float tint, float size) implements ParticleOptions {
    /** Primeira tinta do sopro do dragão do End; daí até duas unidades acima, do rosa aceso ao roxo escuro. */
    public static final float VOID = -5.0F;

    public static final Codec<CorruptionParticleOptions> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("phase").forGetter(CorruptionParticleOptions::phase),
            Codec.FLOAT.fieldOf("radius").forGetter(CorruptionParticleOptions::radius),
            Codec.FLOAT.fieldOf("spin").forGetter(CorruptionParticleOptions::spin),
            Codec.FLOAT.fieldOf("tint").forGetter(CorruptionParticleOptions::tint),
            Codec.FLOAT.fieldOf("size").forGetter(CorruptionParticleOptions::size)
    ).apply(i, CorruptionParticleOptions::new));

    @SuppressWarnings("deprecation")
    public static final ParticleOptions.Deserializer<CorruptionParticleOptions> DESERIALIZER = new ParticleOptions.Deserializer<>() {
        @Override
        public @NotNull CorruptionParticleOptions fromCommand(@NotNull ParticleType<CorruptionParticleOptions> type, @NotNull StringReader reader)
                throws CommandSyntaxException {
            float[] v = new float[5];
            for (int i = 0; i < v.length; i++) {
                reader.expect(' ');
                v[i] = reader.readFloat();
            }
            return new CorruptionParticleOptions(v[0], v[1], v[2], v[3], v[4]);
        }

        @Override
        public @NotNull CorruptionParticleOptions fromNetwork(@NotNull ParticleType<CorruptionParticleOptions> type, FriendlyByteBuf buf) {
            return new CorruptionParticleOptions(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
        }
    };

    /** Gota do núcleo do jato: no eixo, esticada. */
    public static CorruptionParticleOptions core(float tint, float size) {
        return new CorruptionParticleOptions(0.0F, 0.0F, 0.0F, tint, size);
    }

    @Override
    public @NotNull ParticleType<?> getType() {
        return PDParticles.CORRUPTION.get();
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeFloat(this.phase);
        buf.writeFloat(this.radius);
        buf.writeFloat(this.spin);
        buf.writeFloat(this.tint);
        buf.writeFloat(this.size);
    }

    @Override
    public @NotNull String writeToString() {
        return String.format(Locale.ROOT, "%s %.3f %.3f %.3f %.3f %.3f", ForgeRegistries.PARTICLE_TYPES.getKey(this.getType()),
                this.phase, this.radius, this.spin, this.tint, this.size);
    }
}
