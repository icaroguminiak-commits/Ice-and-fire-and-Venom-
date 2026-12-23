package com.glitchcat.poisondragons.client;

import net.minecraftforge.common.ForgeConfigSpec;

/** Opções só do cliente: {@code config/poisondragons-client.toml}. */
public final class PDClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue FAST_DRAGONS;

    public static final ForgeConfigSpec.BooleanValue SWORD_EFFECTS;
    public static final ForgeConfigSpec.BooleanValue GEAR_SHEEN;
    public static final ForgeConfigSpec.BooleanValue SWORD_AURA;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        FAST_DRAGONS = b.comment("Desenhar os dragões inteiros pela placa de vídeo (bem mais rápido, sobretudo com muitas mutações).",
                        "Desligue se os dragões aparecerem com defeito. Com um pacote de shaders ligado, não é usado.")
                .define("fastDragons", true);
        SWORD_EFFECTS = b.comment("Rastro, faíscas e golpe próprio (com o Player Animator) das espadas de dragão.")
                .define("swordEffects", true);
        GEAR_SHEEN = b.comment("Reflexo no aço dracônico e pulsar da armadura da Liga da Transcendência.")
                .define("gearSheen", true);
        SWORD_AURA = b.comment("Espadas elementais animadas na mão e no inventário (aura do elemento e balanço).")
                .define("swordAura", true);
        SPEC = b.build();
    }

    private PDClientConfig() {
    }
}
