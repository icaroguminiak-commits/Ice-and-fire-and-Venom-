package com.glitchcat.poisondragons.transcend;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.props.EntityDataProvider;
import com.glitchcat.poisondragons.PDConfig;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.UUID;

/** O medo que os dragões até o estágio 5 têm de um de estágio 7, menos os que são do mesmo dono. */
public final class Fear {
    public static final double RANGE = 48.0D;
    /** De quanto em quanto tempo o dragão de estágio 7 olha em volta. */
    static final int PERIOD = 20;
    /** Quanto dura o susto depois da última vez que o viu. */
    private static final int LASTS = 70;

    private Fear() {
    }

    public static boolean isAfraid(EntityDragonBase dragon) {
        AscensionState state = AscensionState.of(dragon);
        return state.terror != null && dragon.tickCount < state.fearedUntil && state.terror.isAlive() && !state.terror.isModelDead();
    }

    /** {@code terror} assusta {@code other}? */
    public static boolean scares(EntityDragonBase terror, EntityDragonBase other) {
        if (terror == other || !PDConfig.STAGE_SEVEN_FEAR.get() || other.isModelDead() || terror.isModelDead()
                || !Transcendence.isStageSeven(terror) || Transcendence.stage(other) > Transcendence.STAGE_READY) {
            return false;
        }
        UUID owner = terror.getOwnerUUID();
        return owner == null || !owner.equals(other.getOwnerUUID());
    }

    /** O dragão de estágio 7 se impõe a quem estiver por perto (servidor, a cada {@link #PERIOD} ticks). */
    static void radiate(EntityDragonBase terror) {
        for (EntityDragonBase other : terror.level().getEntitiesOfClass(EntityDragonBase.class, terror.getBoundingBox().inflate(RANGE))) {
            if (scares(terror, other)) {
                frighten(other, terror);
            }
        }
    }

    private static void frighten(EntityDragonBase dragon, EntityDragonBase terror) {
        AscensionState state = AscensionState.of(dragon);
        state.terror = terror;
        state.fearedUntil = dragon.tickCount + LASTS;
        if (dragon.getTarget() != null) {
            dragon.setTarget(null);
        }
        if (dragon.isSleeping()) {
            dragon.setInSittingPose(false); // e, enquanto durar o medo, não volta a dormir (EntityDragonBaseMixin)
        }
        if (dragon.getControllingPassenger() == null && dragon.burningTarget == null) {
            dragon.setBreathingFire(false);
        }
    }

    /** Preso por corrente. O {@code isChained()} do Ice and Fire responde ao contrário: diz que sim para quem está solto. */
    private static boolean chained(EntityDragonBase dragon) {
        return EntityDataProvider.getCapability(dragon).map(data -> !data.chainData.getChainedTo().isEmpty()).orElse(false);
    }

    /**
     * Fugir: a pé, para um ponto longe do dragão de estágio 7; voando, para o outro lado do céu. Dragões domesticados
     * sentados ou montados não saem do lugar, mas também não atacam (quem cuida disso é {@link TranscendenceEvents}).
     */
    static final class Flee extends Goal {
        private final EntityDragonBase dragon;
        private int repath;

        Flee(EntityDragonBase dragon) {
            this.dragon = dragon;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            return isAfraid(dragon) && !dragon.isModelDead() && !dragon.isOrderedToSit() && !dragon.isPassenger()
                    && dragon.getControllingPassenger() == null && !chained(dragon);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void tick() {
            EntityDragonBase terror = AscensionState.of(dragon).terror;
            boolean air = dragon.isFlying() || dragon.isHovering();
            // no chão, vai até o fim do caminho antes de escolher outro
            if (terror == null || --repath > 0 && (air || !dragon.getNavigation().isDone())) {
                return;
            }
            repath = air ? 10 : 30; // o jogo chama as vontades em ticks alternados
            if (air) {
                Vec3 away = dragon.position().subtract(terror.position());
                away = away.horizontalDistanceSqr() < 1.0D ? new Vec3(1.0D, 0.0D, 0.0D) : away.normalize();
                dragon.flightManager.setFlightTarget(dragon.position().add(away.x * 40.0D, 6.0D, away.z * 40.0D));
                return;
            }
            if (!this.run(terror, 24)) {
                this.run(terror, 10);
            }
        }

        private boolean run(EntityDragonBase terror, int range) {
            Vec3 to = LandRandomPos.getPosAway(dragon, range, 8, terror.position());
            return to != null && dragon.getNavigation().moveTo(to.x, to.y, to.z, 1.6D);
        }

        @Override
        public void stop() {
            dragon.getNavigation().stop();
        }
    }
}
