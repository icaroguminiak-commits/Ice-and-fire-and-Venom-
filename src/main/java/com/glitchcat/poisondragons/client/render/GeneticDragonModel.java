package com.glitchcat.poisondragons.client.render;

import com.github.alexthe666.citadel.client.model.TabulaModel;
import com.github.alexthe666.iceandfire.client.model.animator.DragonTabulaModelAnimator;
import com.github.alexthe666.iceandfire.client.model.util.DragonAnimationsLibrary;
import com.github.alexthe666.iceandfire.client.model.util.EnumDragonModelTypes;
import com.github.alexthe666.iceandfire.client.model.util.EnumDragonPoses;
import com.github.alexthe666.iceandfire.client.model.util.IEnumDragonModelTypes;
import com.github.alexthe666.iceandfire.client.model.util.TabulaModelHandlerHelper;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityElementalDragon;
import com.glitchcat.poisondragons.entity.ModDragon;

/**
 * Os modelos dos dragões deste mod são os do Ice and Fire: as poses ("poison", "sculk") são referências às poses do raio
 * e do fogo na {@link DragonAnimationsLibrary}, e o animador é o mesmo deles, tipado para {@link EntityElementalDragon}.
 */
public enum GeneticDragonModel {
    POISON("poison", EnumDragonModelTypes.LIGHTNING_DRAGON_MODEL, "lightningdragon"),
    SCULK("sculk", EnumDragonModelTypes.FIRE_DRAGON_MODEL, "firedragon"),
    WATER("water", EnumDragonModelTypes.ICE_DRAGON_MODEL, "icedragon"),
    BACTERIA("bacteria", EnumDragonModelTypes.FIRE_DRAGON_MODEL, "firedragon"),
    GHOST("ghost", EnumDragonModelTypes.LIGHTNING_DRAGON_MODEL, "lightningdragon"),
    WIND("wind", EnumDragonModelTypes.LIGHTNING_DRAGON_MODEL, "lightningdragon"),
    END("end", EnumDragonModelTypes.FIRE_DRAGON_MODEL, "firedragon");

    private final IEnumDragonModelTypes poses;
    private final EnumDragonModelTypes source;
    private final String folder;
    private final String id;
    private boolean registered;

    GeneticDragonModel(String name, EnumDragonModelTypes source, String folder) {
        this.id = name;
        this.poses = () -> name;
        this.source = source;
        this.folder = folder;
    }

    public ModDragon dragon() {
        return ModDragon.of(this.id);
    }

    /** Registra as poses (preguiçoso: o Ice and Fire registra as dele no setup do cliente, antes dos renderizadores). */
    private synchronized void ensurePoses() {
        if (this.registered) {
            return;
        }
        for (EnumDragonPoses pose : EnumDragonPoses.values()) {
            DragonAnimationsLibrary.registerReference(pose, this.source, this.poses);
        }
        this.registered = true;
    }

    public TabulaModel create() {
        this.ensurePoses();
        try {
            return new TabulaModel(TabulaModelHandlerHelper.loadTabulaModel(
                    "/assets/iceandfire/models/tabula/" + this.folder + "/" + this.folder + "_ground"), new Animator(this.poses, this.source == EnumDragonModelTypes.ICE_DRAGON_MODEL));
        } catch (Exception e) {
            PoisonDragons.LOGGER.error("Não foi possível carregar o modelo {} do Ice and Fire", this.folder, e);
            throw new IllegalStateException(e);
        }
    }

    /** Igual aos animadores do Ice and Fire ({@code FireDragonTabulaModelAnimator}...), com as poses deste mod. */
    private static final class Animator extends DragonTabulaModelAnimator<EntityElementalDragon> {
        private final IEnumDragonModelTypes poses;

        Animator(IEnumDragonModelTypes poses, boolean swims) {
            super(DragonAnimationsLibrary.getModel(EnumDragonPoses.GROUND_POSE, poses));
            this.poses = poses;
            this.walkPoses = new TabulaModel[]{getModel(EnumDragonPoses.WALK1), getModel(EnumDragonPoses.WALK2),
                    getModel(EnumDragonPoses.WALK3), getModel(EnumDragonPoses.WALK4)};
            this.flyPoses = new TabulaModel[]{getModel(EnumDragonPoses.FLIGHT1), getModel(EnumDragonPoses.FLIGHT2),
                    getModel(EnumDragonPoses.FLIGHT3), getModel(EnumDragonPoses.FLIGHT4), getModel(EnumDragonPoses.FLIGHT5),
                    getModel(EnumDragonPoses.FLIGHT6)};
            // só o modelo do gelo tem poses de nado, e só o dragão de água nada (o animador as usa com swimProgress > 0)
            this.swimPoses = swims ? new TabulaModel[]{getModel(EnumDragonPoses.SWIM1), getModel(EnumDragonPoses.SWIM2),
                    getModel(EnumDragonPoses.SWIM3), getModel(EnumDragonPoses.SWIM4), getModel(EnumDragonPoses.SWIM5)} : this.walkPoses;
        }

        @Override
        protected TabulaModel getModel(EnumDragonPoses pose) {
            return DragonAnimationsLibrary.getModel(pose, this.poses);
        }
    }
}
