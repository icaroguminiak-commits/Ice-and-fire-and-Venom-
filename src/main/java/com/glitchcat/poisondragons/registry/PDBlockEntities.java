package com.glitchcat.poisondragons.registry;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.forge.TileEntityElementForge;
import com.glitchcat.poisondragons.forge.TileEntityElementForgeBrick;
import com.glitchcat.poisondragons.forge.TileEntityElementForgeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Block entities das forjas dracônicas. Um tipo serve às forjas de todos os dragões: o dragão vem do bloco
 * ({@code ElementForgeBlock}). Os nomes de registro são de quando só existia a de veneno e não mudam, porque estão
 * gravados nos mundos.
 * <ul>
 *     <li>núcleo (inventário, receitas, estrutura): blocos core e core_disabled;</li>
 *     <li>abertura que recebe o sopro ({@code IElementForgeInput});</li>
 *     <li>tijolo que repassa o inventário do núcleo (funis).</li>
 * </ul>
 */
public final class PDBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, PoisonDragons.MOD_ID);

    public static final RegistryObject<BlockEntityType<TileEntityElementForge>> DRAGONFORGE_CORE = register("dragonforge_poison_core",
            TileEntityElementForge::new, f -> Stream.of(f.core(), f.coreDisabled()));
    public static final RegistryObject<BlockEntityType<TileEntityElementForgeInput>> DRAGONFORGE_INPUT = register("dragonforge_poison_input",
            TileEntityElementForgeInput::new, f -> Stream.of(f.input()));
    public static final RegistryObject<BlockEntityType<TileEntityElementForgeBrick>> DRAGONFORGE_BRICK = register("dragonforge_poison_brick",
            TileEntityElementForgeBrick::new, f -> Stream.of(f.brick()));

    private PDBlockEntities() {
    }

    @SuppressWarnings("DataFlowIssue")
    private static <T extends BlockEntity> RegistryObject<BlockEntityType<T>> register(String name, BlockEntityType.BlockEntitySupplier<T> factory,
                                                                                       Function<PDBlocks.Forge, Stream<RegistryObject<Block>>> blocks) {
        return BLOCK_ENTITIES.register(name, () -> BlockEntityType.Builder.of(factory,
                PDBlocks.FORGES.values().stream().flatMap(blocks).map(RegistryObject::get).toArray(Block[]::new)).build(null));
    }
}
