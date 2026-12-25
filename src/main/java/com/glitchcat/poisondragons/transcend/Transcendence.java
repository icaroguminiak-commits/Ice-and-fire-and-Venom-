package com.glitchcat.poisondragons.transcend;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Transcender: um dragão de estágio 5 com 700 dias ou mais pode tentar virar a {@link Ascension forma} da espécie dele. A
 * chance é mínima (1 em 409.600 por tentativa, configurável), mas falhar não custa nada e, a cada 10 falhas do mesmo dragão,
 * a chance dele cresce 10,5% sobre a que já tinha ({@link #chanceAfter}). Quem consegue passa ao estágio 6,
 * cresce um pouco, e com 1.000 dias chega ao 7: +75% em tudo, e os dragões até o estágio 5 têm medo dele.
 * <p>
 * O estado fica no genoma ({@link DragonGenome#ascendedAt}), que já é salvo com o dragão e sincronizado; nunca passa aos
 * filhotes. {@code getDragonStage()} do Ice and Fire continua em 5: é índice de texturas, modelos e contas dele. Quem quer
 * o estágio de verdade usa {@link #stage}.
 */
public final class Transcendence {
    public static final int STAGE_READY = 5;
    /** Quanto o dragão cresce ao chegar ao estágio 6. */
    public static final float GROWTH = 0.15F;
    /** Em quanto tempo ele cresce (ticks). */
    public static final int GROWTH_TICKS = 200;
    private static final String TRIES = "PoisonDragonsTranscendTries";

    private Transcendence() {
    }

    /** A forma transcendida do dragão, ou null se ele não transcendeu. */
    @Nullable
    public static Ascension form(EntityDragonBase dragon) {
        DragonGenome g = DragonGenetics.genomeOf(dragon);
        return g == null ? null : g.ascension();
    }

    public static boolean isTranscended(EntityDragonBase dragon) {
        DragonGenome g = DragonGenetics.genomeOf(dragon);
        return g != null && g.ascendedAt > 0L;
    }

    /** Estágio de 1 a 7. */
    public static int stage(EntityDragonBase dragon) {
        if (!isTranscended(dragon)) {
            return dragon.getDragonStage();
        }
        return dragon.getAgeInDays() >= PDConfig.STAGE_SEVEN_DAYS.get() ? 7 : 6;
    }

    public static boolean isStageSeven(EntityDragonBase dragon) {
        return stage(dragon) == 7;
    }

    /** A chance inicial deste dragão, 1 em N, antes de qualquer falha: a categoria genética dele ajuda. */
    public static int oneIn(EntityDragonBase dragon) {
        DragonGenome g = DragonGenetics.genomeOf(dragon);
        int common = PDConfig.TRANSCEND_CHANCE.get();
        return g == null ? common : g.rank().transcendOneIn(common);
    }

    /** A chance (0 a 1) da próxima tentativa deste dragão, já contadas as falhas dele. Só o servidor sabe quantas foram. */
    public static double chance(EntityDragonBase dragon) {
        return chanceAfter(oneIn(dragon), tries(dragon), PDConfig.TRANSCEND_GROWTH_EVERY.get(), PDConfig.TRANSCEND_GROWTH_PERCENT.get());
    }

    /** Começa em 1 em {@code oneIn} e, a cada {@code every} falhas, cresce {@code percent}% sobre o valor que tinha. */
    public static double chanceAfter(int oneIn, int failures, int every, double percent) {
        return Math.min(1.0D, Math.pow(1.0D + percent / 100.0D, failures / every) / oneIn);
    }

    /** Multiplicador do tamanho: a categoria genética e o que ele cresce, aos poucos, depois de transcender. */
    public static float sizeFactor(EntityDragonBase dragon) {
        DragonGenome g = DragonGenetics.genomeOf(dragon);
        if (g == null) {
            return 1.0F;
        }
        float rank = g.rank().size;
        if (g.ascendedAt <= 0L) {
            return rank;
        }
        float t = Mth.clamp((dragon.level().getGameTime() - g.ascendedAt) / (float) GROWTH_TICKS, 0.0F, 1.0F);
        return rank * (1.0F + GROWTH * t * t * (3.0F - 2.0F * t));
    }

    // ------------------------------------------------------------------------------------------------ a tentativa

    /** Tem idade e estágio para tentar, e ainda não transcendeu. */
    public static boolean isReady(EntityDragonBase dragon) {
        return dragon.getDragonStage() >= STAGE_READY && dragon.getAgeInDays() >= PDConfig.TRANSCEND_DAYS.get()
                && dragon.isAlive() && !dragon.isModelDead() && !isTranscended(dragon)
                && Ascension.ofType(dragon.dragonType.getName()) != null;
    }

    /** O jogador pode pedir a este dragão que tente. */
    public static boolean canAttempt(Player player, EntityDragonBase dragon) {
        return isReady(dragon) && dragon.isTame() && player.getUUID().equals(dragon.getOwnerUUID());
    }

    public enum Result {
        SUCCESS, FAILED, RESTING, NOT_ALLOWED,
        /** Não houve tentativa: a tela só perguntou a chance. */
        ASKED
    }

    /** Uma tentativa (servidor): confere tudo de novo, sorteia e mostra o resultado no mundo. */
    public static Result attempt(Player player, EntityDragonBase dragon) {
        return attempt(player, dragon, chance(dragon));
    }

    /** Uma tentativa com a chance dada, de 0 a 1. */
    public static Result attempt(Player player, EntityDragonBase dragon, double chance) {
        if (!(dragon.level() instanceof ServerLevel level) || !canAttempt(player, dragon) || player.level() != level
                || player.distanceToSqr(dragon) > 64 * 64) {
            return Result.NOT_ALLOWED;
        }
        AscensionState state = AscensionState.of(dragon);
        long now = level.getGameTime();
        if (now < state.nextAttempt) {
            return Result.RESTING;
        }
        state.nextAttempt = now + PDConfig.TRANSCEND_COOLDOWN.get();
        CompoundTag data = dragon.getPersistentData();
        data.putInt(TRIES, data.getInt(TRIES) + 1);
        if (roll(dragon.getRandom(), chance)) {
            transcend(dragon);
            return Result.SUCCESS;
        }
        fizzle(level, dragon);
        return Result.FAILED;
    }

    /** Sorteia uma chance de 0 a 1. */
    public static boolean roll(RandomSource rand, double chance) {
        return rand.nextDouble() < chance;
    }

    /** Quantas vezes este dragão já tentou. */
    public static int tries(EntityDragonBase dragon) {
        return dragon.getPersistentData().getInt(TRIES);
    }

    /** Transcende já, sem sorteio nem requisitos (servidor). */
    public static void transcend(EntityDragonBase dragon) {
        Ascension form = Ascension.ofType(dragon.dragonType.getName());
        if (form == null || !(dragon.level() instanceof ServerLevel level) || isTranscended(dragon)) {
            return;
        }
        DragonGenome g = DragonGenetics.getOrCreate(dragon).copy();
        g.ascendedAt = Math.max(1L, level.getGameTime());
        g.ascendedVariant = g.shownVariant(dragon.getVariant());
        g.expressed = true;
        g.invalidate();
        DragonGenetics.set(dragon, g);
        dragon.getPersistentData().remove(TRIES);
        TranscendenceEvents.updateStats(dragon);
        dragon.setHealth(dragon.getMaxHealth());
        AscendedLook look = AscendedLook.of(form, g.ascendedVariant);
        celebrate(level, dragon, look);
        if (dragon.getOwner() instanceof Player owner) {
            Component name = dragon.hasCustomName() ? dragon.getDisplayName() : Component.translatable("poisondragons.transcend.your_dragon");
            owner.displayClientMessage(Component.translatable("poisondragons.transcend.success", name,
                    look.fullName().withStyle(ChatFormatting.BOLD)).withStyle(s -> s.withColor(look.color)), false);
        }
    }

    /** Volta à forma comum (comando de teste). */
    public static void revert(EntityDragonBase dragon) {
        if (dragon.level().isClientSide || !isTranscended(dragon)) {
            return;
        }
        DragonGenome g = DragonGenetics.getOrCreate(dragon).copy();
        g.ascendedAt = 0L;
        g.ascendedVariant = -1;
        g.invalidate();
        DragonGenetics.set(dragon, g);
        TranscendenceEvents.updateStats(dragon);
    }

    /** Não foi dessa vez: um redemoinho fraco nas cores da forma, que se apaga. */
    private static void fizzle(ServerLevel level, EntityDragonBase dragon) {
        Ascension form = Ascension.ofType(dragon.dragonType.getName());
        if (form == null) {
            return;
        }
        AscendedLook look = AscendedLook.of(form, DragonGenetics.getOrCreate(dragon).shownVariant(dragon.getVariant()));
        double r = dragon.getBbWidth() * 0.6D;
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5.0D;
            level.sendParticles(new CorruptionParticleOptions((float) a, 0.4F, 0.25F, look.tint(i * 0.2F), 0.2F),
                    dragon.getX() + Math.cos(a) * r, dragon.getY() + 0.4D, dragon.getZ() + Math.sin(a) * r, 0, 0.0D, 1.0D, 0.0D, 0.28D);
        }
        level.playSound(null, dragon.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.NEUTRAL, 1.0F, 0.7F);
    }

    private static void celebrate(ServerLevel level, EntityDragonBase dragon, AscendedLook look) {
        Vec3 mid = dragon.getBoundingBox().getCenter();
        double r = dragon.getBbWidth() * 0.75D;
        for (int i = 0; i < 90; i++) {
            // três fios subindo em espiral em volta do corpo
            level.sendParticles(new CorruptionParticleOptions(i * 0.42F, (float) (r * (0.5D + (i % 3) * 0.25D)), 0.35F, look.tint((i % 3) * 0.9F), 0.4F),
                    mid.x, dragon.getY() + (i / 90.0D) * dragon.getBbHeight(), mid.z, 0, 0.0D, 1.0D, 0.0D, 0.45D);
        }
        level.sendParticles(ParticleTypes.FLASH, mid.x, mid.y, mid.z, 3, 0.5D, 0.5D, 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.END_ROD, mid.x, mid.y, mid.z, 60, r, r * 0.6D, r, 0.25D);
        level.playSound(null, dragon.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.NEUTRAL, 2.0F, 1.3F);
        level.playSound(null, dragon.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.NEUTRAL, 2.0F, 0.6F);
        if (!dragon.isSleeping()) {
            dragon.setAnimation(EntityDragonBase.ANIMATION_EPIC_ROAR);
        }
    }
}
