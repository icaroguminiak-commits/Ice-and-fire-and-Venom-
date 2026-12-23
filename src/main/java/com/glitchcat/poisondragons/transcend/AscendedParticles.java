package com.glitchcat.poisondragons.transcend;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.entity.EntityElementalDragon;
import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
import com.glitchcat.poisondragons.registry.PDParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * As partículas dos sopros transcendidos. O jato de todas as formas é o mesmo do dragão de bactéria (núcleo esticado e fios
 * girando em volta), com as três cores da forma, o número de fios, o raio e o giro de cada uma, mais uma partícula do
 * próprio jogo que dá a textura do elemento.
 */
public final class AscendedParticles {
    /**
     * @param strands fios em volta do núcleo
     * @param radius  raio da hélice, em relação ao do dragão de bactéria
     * @param turn    quanto a hélice gira por tique
     * @param tight   ângulo por bloco: quanto maior, mais fechada a mola
     * @param core    gotas do núcleo, em relação às do dragão de bactéria
     * @param size    tamanho das gotas
     * @param extra   a partícula do jogo que acompanha
     * @param every   uma extra a cada tantos blocos de jato
     */
    private record Look(int strands, float radius, float turn, float tight, float core, float size, ParticleOptions extra, float every) {
    }

    private static Look look(Ascension form) {
        return switch (form) {
            case MAGMA -> new Look(2, 0.8F, 0.18F, 0.5F, 1.3F, 1.5F, ParticleTypes.LAVA, 4F);
            case PERMAFROST -> new Look(3, 1.1F, 0.12F, 0.7F, 1.2F, 1.3F, ParticleTypes.SNOWFLAKE, 1.2F);
            case STORM -> new Look(3, 1.6F, 0.55F, 0.45F, 1.2F, 1.4F, ParticleTypes.ELECTRIC_SPARK, 0.8F);
            case DECAY -> new Look(2, 1.3F, 0.1F, 0.35F, 1.3F, 1.7F, ParticleTypes.ASH, 0.8F);
            case ETHER -> new Look(4, 1.0F, -0.4F, 1.3F, 1.2F, 1.2F, ParticleTypes.WARPED_SPORE, 1.0F);
            case ABYSSAL -> new Look(3, 1.2F, 0.3F, 0.9F, 1.4F, 1.5F, ParticleTypes.NAUTILUS, 1.6F);
            case PHYREXIAN -> new Look(2, 0.7F, 0.24F, 0.6F, 1.5F, 1.4F, ParticleTypes.SQUID_INK, 3.5F);
            case TORNADO -> new Look(4, 1.9F, 0.7F, 0.55F, 1.0F, 1.35F, ParticleTypes.WHITE_ASH, 1.0F);
            case VOID -> new Look(5, 1.5F, 0.2F, 0.45F, 1.5F, 1.6F, ParticleTypes.SQUID_INK, 1.8F);
            case HOLLOW -> new Look(2, 0.6F, 0.8F, 1.6F, 1.8F, 1.4F, ParticleTypes.CRIMSON_SPORE, 1.6F);
        };
    }

    private AscendedParticles() {
    }

    /** Um tique do jato, da boca até {@code end} (cliente). */
    public static void jet(AscendedLook skin, EntityDragonBase dragon, Vec3 head, Vec3 end, boolean impact) {
        Vec3 path = end.subtract(head);
        double length = path.length();
        if (length < 0.01D) {
            return;
        }
        Look look = look(skin.form);
        Level level = dragon.level();
        RandomSource r = dragon.getRandom();
        Vec3 dir = path.scale(1.0D / length);
        double size = Mth.clamp(dragon.getRenderSize() * 0.06D, 0.2D, 2.2D);
        double speed = 1.05D;
        double detail = EntityElementalDragon.particleDetail.applyAsDouble(head);
        float swell = EntityElementalDragon.swell(detail);

        int core = EntityElementalDragon.detailed(Math.min(26, (int) (length * 1.4D * look.core)), detail);
        float coreSize = (float) (0.16D + 0.17D * size) * swell * look.size;
        for (int i = 0; i < core; i++) {
            double t = r.nextDouble();
            double jitter = (0.05D + 0.16D * t) * size; // abre em cone
            double v = speed * (0.85D + 0.3D * r.nextDouble());
            level.addParticle(CorruptionParticleOptions.core(skin.tint(r.nextFloat() * 1.1F), coreSize),
                    head.x + path.x * t + r.nextGaussian() * jitter, head.y + path.y * t + r.nextGaussian() * jitter,
                    head.z + path.z * t + r.nextGaussian() * jitter, dir.x * v, dir.y * v, dir.z * v);
        }

        // corpo do jato: poucas baforadas grandes, que crescem da boca para a ponta e dão volume
        int puffs = EntityElementalDragon.detailed(Math.min(12, (int) (length * 0.7D)), detail);
        for (int i = 0; i < puffs; i++) {
            float t = r.nextFloat();
            float wide = (float) (0.16D + 0.34D * size) * (0.45F + t) * swell * look.size;
            level.addParticle(new CorruptionParticleOptions(r.nextFloat() * Mth.TWO_PI, wide * 0.35F, 0.12F, skin.tint(0.7F + r.nextFloat() * 0.9F), wide),
                    head.x + path.x * t, head.y + path.y * t, head.z + path.z * t, dir.x * speed * 0.8D, dir.y * speed * 0.8D, dir.z * speed * 0.8D);
        }

        // hélice coerente (ver EntityBacteriaDragon): cada gota gira o quanto a hélice gira mais o quanto ela avança
        int strand = Math.max(look.strands, EntityElementalDragon.detailed(Math.min(42, (int) (length * 2.4D)), detail));
        float turn = dragon.tickCount * look.turn;
        float radius = (float) (0.35D + 0.5D * size) * look.radius;
        float strandSize = (float) (0.14D + 0.12D * size) * swell * look.size;
        double v = speed * 0.9D;
        float spin = look.turn + look.tight * (float) v;
        for (int i = 0; i < strand; i++) {
            int s = i % look.strands;
            float t = (i / look.strands + r.nextFloat()) / Math.max(1F, strand / (float) look.strands);
            float phase = turn + t * (float) length * look.tight + s * Mth.TWO_PI / look.strands;
            level.addParticle(new CorruptionParticleOptions(phase, radius * (0.45F + 0.9F * t), spin, skin.tint(1.0F + (s & 1) * 0.95F), strandSize),
                    head.x + path.x * t, head.y + path.y * t, head.z + path.z * t, dir.x * v, dir.y * v, dir.z * v);
        }

        int extra = EntityElementalDragon.detailed((int) Math.min(24.0D, length / look.every), detail);
        for (int i = 0; i < extra; i++) {
            double t = r.nextDouble();
            double spread = radius * 0.8D;
            level.addParticle(look.extra, head.x + path.x * t + r.nextGaussian() * spread, head.y + path.y * t + r.nextGaussian() * spread,
                    head.z + path.z * t + r.nextGaussian() * spread, dir.x * 0.3D, dir.y * 0.3D, dir.z * 0.3D);
        }
        if (impact) {
            splash(skin, level, r, end, EntityElementalDragon.detailed(14, detail), coreSize, 0.28D, dir.scale(-0.1D));
        }
    }

    /** Gotas saindo de um ponto para todo lado. */
    private static void splash(AscendedLook skin, Level level, RandomSource r, Vec3 at, int count, float size, double speed, Vec3 bias) {
        for (int i = 0; i < count; i++) {
            Vec3 out = direction(r).scale(speed * (0.5D + 0.7D * r.nextDouble())).add(bias);
            level.addParticle(CorruptionParticleOptions.core(skin.tint(r.nextFloat() * 2.0F), size), at.x, at.y, at.z, out.x, out.y, out.z);
        }
    }

    private static Vec3 direction(RandomSource r) {
        return new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize();
    }

    /** Rastro do ataque carregado em voo. */
    static void trail(AscendedLook skin, EntityAscendedShot shot, Vec3 motion) {
        Vec3 at = shot.center();
        RandomSource r = shot.level().random;
        double detail = EntityElementalDragon.particleDetail.applyAsDouble(at);
        if (skin.form == Ascension.PERMAFROST) {
            // corre rente ao chão: neve e estilhaços saltando
            for (int i = 0; i < EntityElementalDragon.detailed(14, detail); i++) {
                shot.level().addParticle(CorruptionParticleOptions.core(skin.tint(r.nextFloat() * 1.6F), 0.26F), at.x + r.nextGaussian() * 1.1D, shot.getY() + 0.2D,
                        at.z + r.nextGaussian() * 1.1D, r.nextGaussian() * 0.05D, 0.25D + r.nextDouble() * 0.45D, r.nextGaussian() * 0.05D);
                shot.level().addParticle(ParticleTypes.SNOWFLAKE, at.x + r.nextGaussian(), shot.getY() + 0.3D, at.z + r.nextGaussian(), 0.0D, 0.15D, 0.0D);
            }
            return;
        }
        for (int i = 0; i < EntityElementalDragon.detailed(7, detail); i++) {
            Vec3 p = at.subtract(motion.scale(r.nextDouble())).add(direction(r).scale(0.35D));
            shot.level().addParticle(CorruptionParticleOptions.core(skin.tint(r.nextFloat() * 2.0F), 0.26F), p.x, p.y, p.z,
                    motion.x * 0.25D, motion.y * 0.25D, motion.z * 0.25D);
        }
        if (r.nextInt(2) == 0) {
            shot.level().addParticle(look(skin.form).extra, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
        }
    }

    /** Enquanto trabalha parado: a esfera de Ether e o redemoinho engolem, a nuvem gira. */
    static void hold(AscendedLook skin, EntityAscendedShot shot) {
        Vec3 at = shot.center();
        Level level = shot.level();
        RandomSource r = level.random;
        double detail = EntityElementalDragon.particleDetail.applyAsDouble(at);
        double radius = EntityAscendedShot.radius(skin.form);
        switch (skin.form) {
            case ETHER -> {
                for (int i = 0; i < EntityElementalDragon.detailed(18, detail); i++) {
                    Vec3 out = direction(r).scale(radius * (0.6D + 0.4D * r.nextDouble()));
                    level.addParticle(CorruptionParticleOptions.core(skin.tint(r.nextFloat() * 2.0F), 0.22F), at.x + out.x, at.y + out.y, at.z + out.z,
                            -out.x * 0.15D, -out.y * 0.15D, -out.z * 0.15D);
                }
            }
            case ABYSSAL -> {
                for (int i = 0; i < EntityElementalDragon.detailed(16, detail); i++) {
                    float a = r.nextFloat() * Mth.TWO_PI;
                    // anéis que descem girando e se fecham: a parede do redemoinho
                    float ring = (float) (radius * (0.25D + 0.65D * r.nextDouble()));
                    level.addParticle(new CorruptionParticleOptions(a, ring, 0.34F, skin.tint(r.nextFloat() * 1.7F), 0.32F), at.x,
                            at.y - 1.5D + ring * 0.45D, at.z, 0.0D, -0.04D, 0.0D);
                    level.addParticle(ParticleTypes.BUBBLE_POP, at.x + Mth.cos(a) * ring, at.y, at.z + Mth.sin(a) * ring, 0.0D, 0.05D, 0.0D);
                }
            }
            case TORNADO -> {
                // a parede do tornado: gotas que sobem girando, mais abertas quanto mais alto
                for (int i = 0; i < EntityElementalDragon.detailed(26, detail); i++) {
                    double up = r.nextDouble();
                    float ring = (float) (0.5D + radius * 0.62D * Math.pow(up, 1.4D));
                    level.addParticle(new CorruptionParticleOptions(r.nextFloat() * Mth.TWO_PI, ring, 0.62F - 0.3F * (float) up, skin.tint(r.nextFloat() * 2.0F), 0.3F + 0.35F * (float) up),
                            at.x, shot.getY() - 0.4D + up * EntityAscendedShot.FUNNEL, at.z, 0.0D, 0.12D, 0.0D);
                }
                // poeira levantada do chão, na base
                for (int i = 0; i < EntityElementalDragon.detailed(4, detail); i++) {
                    level.addParticle(new CorruptionParticleOptions(r.nextFloat() * Mth.TWO_PI, 1.2F + r.nextFloat() * 1.6F, 0.4F, skin.tint(1.2F + r.nextFloat()), 0.4F),
                            at.x, shot.getY() + 0.1D, at.z, 0.0D, 0.02D, 0.0D);
                }
            }
            case VOID -> {
                // gotas negras que sobem da poça, e umas poucas claras
                for (int i = 0; i < EntityElementalDragon.detailed(16, detail); i++) {
                    double a = r.nextDouble() * Math.PI * 2.0D, d = Math.sqrt(r.nextDouble()) * radius * 0.85D;
                    level.addParticle(CorruptionParticleOptions.core(skin.tint(i % 7 == 0 ? 0.1F : 1.2F + r.nextFloat() * 0.8F), 0.24F),
                            at.x + Math.cos(a) * d, shot.getY() + 0.1D, at.z + Math.sin(a) * d, 0.0D, 0.12D + r.nextDouble() * 0.3D, 0.0D);
                }
            }
            case STORM -> {
                for (int i = 0; i < EntityElementalDragon.detailed(8, detail); i++) {
                    float a = r.nextFloat() * Mth.TWO_PI;
                    level.addParticle(new CorruptionParticleOptions(a, 1.2F + r.nextFloat() * 1.4F, 0.3F, skin.tint(r.nextFloat() * 2.0F), 0.5F), at.x,
                            at.y + r.nextGaussian() * 0.4D, at.z, 0.0D, 0.01D, 0.0D);
                    level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x + r.nextGaussian() * 1.6D, at.y + r.nextGaussian() * 0.6D, at.z + r.nextGaussian() * 1.6D,
                            0.0D, -0.1D, 0.0D);
                }
            }
            default -> {
            }
        }
    }

    /** O estouro (cliente). */
    static void burst(AscendedLook skin, EntityAscendedShot shot) {
        Vec3 at = shot.center();
        Level level = shot.level();
        RandomSource r = level.random;
        double detail = EntityElementalDragon.particleDetail.applyAsDouble(at);
        splash(skin, level, r, at, EntityElementalDragon.detailed(90, detail), 0.4F, EntityAscendedShot.radius(skin.form) * 0.13D, Vec3.ZERO);
        ParticleOptions extra = look(skin.form).extra;
        for (int i = 0; i < EntityElementalDragon.detailed(30, detail); i++) {
            Vec3 out = direction(r).scale(1.5D * r.nextDouble());
            level.addParticle(extra, at.x + out.x, at.y + out.y, at.z + out.z, out.x * 0.2D, out.y * 0.2D + 0.1D, out.z * 0.2D);
        }
        if (skin.form == Ascension.MAGMA) {
            level.addParticle(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1.0D, 0.0D, 0.0D);
        }
        if (skin.form == Ascension.DECAY) {
            for (int i = 0; i < EntityElementalDragon.detailed(24, detail); i++) {
                level.addParticle(PDParticles.POISON_GAS.get(), at.x + r.nextGaussian() * 2.0D, at.y + r.nextGaussian(), at.z + r.nextGaussian() * 2.0D, 0.0D, 0.02D, 0.0D);
            }
        }
        if (skin.form == Ascension.VOID) {
            // o grito: sombras subindo numa coluna
            for (int i = 0; i < EntityElementalDragon.detailed(70, detail); i++) {
                level.addParticle(CorruptionParticleOptions.core(skin.tint(r.nextInt(5) == 0 ? 0.0F : 1.3F + r.nextFloat() * 0.6F), 0.5F),
                        at.x + r.nextGaussian() * 1.8D, at.y + r.nextDouble() * 3.0D, at.z + r.nextGaussian() * 1.8D, 0.0D, 0.7D + r.nextDouble() * 0.7D, 0.0D);
            }
            return;
        }
        level.addParticle(ParticleTypes.FLASH, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
    }

    /** Vazio espalhado em volta de um ponto (servidor). */
    static void shades(AscendedLook skin, ServerLevel level, Vec3 at, int count, double spread) {
        RandomSource r = level.random;
        for (int i = 0; i < count; i++) {
            level.sendParticles(CorruptionParticleOptions.core(skin.tint(i % 8 == 0 ? 0.0F : 1.0F + r.nextFloat()), 0.3F),
                    at.x + r.nextGaussian() * spread * 0.4D, at.y + r.nextGaussian() * spread * 0.4D, at.z + r.nextGaussian() * spread * 0.4D,
                    0, r.nextGaussian() * 0.3D, 1.0D, r.nextGaussian() * 0.3D, 0.18D);
        }
    }

    /** O rastro da sombra (cliente). */
    static void shadeTrail(EntityVoidShade shade) {
        RandomSource r = shade.getRandom();
        AscendedLook skin = shade.look();
        if (r.nextInt(2) == 0) {
            shade.level().addParticle(CorruptionParticleOptions.core(skin.tint(1.2F + r.nextFloat() * 0.7F), 0.12F * shade.size()), shade.getRandomX(0.5D),
                    shade.getY() + r.nextDouble() * shade.getBbHeight() * 0.7D, shade.getRandomZ(0.5D), 0.0D, 0.05D, 0.0D);
        }
    }

    /** Um arco elétrico quebrado entre dois pontos (servidor). */
    static void arc(AscendedLook skin, Level level, Vec3 from, Vec3 to) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        Vec3 path = to.subtract(from);
        int steps = Mth.clamp((int) (path.length() * 1.6D), 2, 26);
        RandomSource r = level.random;
        Vec3 last = from;
        for (int i = 1; i <= steps; i++) {
            Vec3 p = from.add(path.scale(i / (double) steps));
            if (i < steps) {
                p = p.add(r.nextGaussian() * 0.3D, r.nextGaussian() * 0.3D, r.nextGaussian() * 0.3D);
            }
            Vec3 seg = p.subtract(last);
            // count 0: os três números viram a velocidade; a gota esticada desenha o trecho do raio
            server.sendParticles(CorruptionParticleOptions.core(skin.tint(r.nextFloat()), 0.12F), last.x, last.y, last.z, 0, seg.x, seg.y, seg.z, 0.9D);
            last = p;
        }
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 8, 0.3D, 0.4D, 0.3D, 0.2D);
    }
}
