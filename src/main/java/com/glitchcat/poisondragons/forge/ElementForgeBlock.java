package com.glitchcat.poisondragons.forge;

import com.glitchcat.poisondragons.entity.ModDragon;
import net.minecraft.world.level.block.state.BlockState;

/** Bloco de uma das forjas dracônicas deste mod. O dragão diz com qual tijolo ele monta e qual sopro o alimenta. */
public interface ElementForgeBlock {
    ModDragon dragon();

    static ModDragon dragonOf(BlockState state) {
        return state.getBlock() instanceof ElementForgeBlock forge ? forge.dragon() : ModDragon.POISON;
    }
}
