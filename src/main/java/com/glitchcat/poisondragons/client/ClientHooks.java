package com.glitchcat.poisondragons.client;

import com.glitchcat.poisondragons.client.screen.DnaScreen;
import com.glitchcat.poisondragons.client.screen.LineageScreen;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/** Pontos de entrada do código comum para o cliente. Só chamar via {@code DistExecutor.unsafeRunWhenOn(Dist.CLIENT, ...)}. */
public final class ClientHooks {
    private ClientHooks() {
    }

    /** Abre a tela da Lente de Linhagem para um dragão ou ovo (usa o genoma sincronizado na entidade do cliente). */
    public static void openLineageScreen(Entity target) {
        Minecraft.getInstance().setScreen(new LineageScreen(target));
    }

    /** Abre a tela do Verificador de DNA ({@code partner} = último dragão examinado, guardado no item). */
    public static void openDnaScreen(DragonGenome genome, @Nullable Entity target, Component title, @Nullable CompoundTag partner, int samples) {
        Minecraft.getInstance().setScreen(new DnaScreen(genome, target, title, partner, samples));
    }
}
