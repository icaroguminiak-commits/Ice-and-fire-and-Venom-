package com.glitchcat.poisondragons.registry;

import com.glitchcat.poisondragons.block.BlockResidue;
import com.glitchcat.poisondragons.transcend.Ascension;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import com.github.alexthe666.iceandfire.block.BlockGoldPile;

import com.github.alexthe666.iceandfire.block.BlockFallingReturningState;
import com.github.alexthe666.iceandfire.block.BlockGeneric;
import com.github.alexthe666.iceandfire.block.BlockReturningState;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.DragonVariant;
import com.glitchcat.poisondragons.entity.ModDragon;
import net.minecraft.world.level.block.Block;
import com.glitchcat.poisondragons.block.BlockBlightedPath;
import com.glitchcat.poisondragons.bench.BlockGeneBench;
import com.glitchcat.poisondragons.block.BlockEchoPile;
import com.glitchcat.poisondragons.block.BlockNestPile;
import com.glitchcat.poisondragons.block.BlockVariantScales;
import com.glitchcat.poisondragons.block.BlockPoisonLily;
import com.glitchcat.poisondragons.forge.BlockElementForgeBrick;
import com.glitchcat.poisondragons.forge.BlockElementForgeCore;
import com.glitchcat.poisondragons.forge.BlockElementForgeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Blocos. Os NOMES são contrato (texturas, receitas, loot e geração de mundo usam).
 */
public final class PDBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, PoisonDragons.MOD_ID);

    /** Bloco de escamas por variante: dragonscale_jade, dragonscale_peridot, ... */
    public static final Map<DragonVariant, RegistryObject<Block>> SCALE_BLOCKS = new LinkedHashMap<>();

    /** A forja dracônica de cada dragão deste mod (estrutura igual às do Ice and Fire) e o bloco do aço que ela faz. */
    public static final Map<ModDragon, Forge> FORGES = new EnumMap<>(ModDragon.class);

    static {
        for (ModDragon dragon : ModDragon.values()) {
            String forge = "dragonforge_" + dragon.id + "_";
            FORGES.put(dragon, new Forge(
                    register("dragonsteel_" + dragon.id + "_block", () -> BlockGeneric.builder(10.0F, 1000.0F, SoundType.METAL, MapColor.METAL, null, null, false)),
                    register(forge + "brick", () -> new BlockElementForgeBrick(dragon)),
                    register(forge + "input", () -> new BlockElementForgeInput(dragon)),
                    register(forge + "core", () -> new BlockElementForgeCore(dragon, true)),
                    register(forge + "core_disabled", () -> new BlockElementForgeCore(dragon, false))));
        }
    }

    // Blocos contaminados pelo sopro (equivalentes a charred/frozen/crackled do Ice and Fire)
    public static final RegistryObject<Block> BLIGHTED_DIRT = register("blighted_dirt",
            () -> BlockReturningState.builder(0.5F, 0.0F, SoundType.GRAVEL, MapColor.COLOR_LIGHT_GREEN, null, null, false, Blocks.DIRT.defaultBlockState()));
    public static final RegistryObject<Block> BLIGHTED_GRASS = register("blighted_grass",
            () -> BlockReturningState.builder(0.6F, 0.0F, SoundType.GRAVEL, MapColor.COLOR_LIGHT_GREEN, null, null, false, Blocks.GRASS_BLOCK.defaultBlockState()));
    public static final RegistryObject<Block> BLIGHTED_STONE = register("blighted_stone",
            () -> BlockReturningState.builder(1.5F, 1.0F, SoundType.STONE, MapColor.STONE, NoteBlockInstrument.BASEDRUM, null, false, Blocks.STONE.defaultBlockState()));
    public static final RegistryObject<Block> BLIGHTED_COBBLESTONE = register("blighted_cobblestone",
            () -> BlockReturningState.builder(2.0F, 2.0F, SoundType.STONE, MapColor.STONE, NoteBlockInstrument.BASEDRUM, null, false, Blocks.COBBLESTONE.defaultBlockState()));
    public static final RegistryObject<Block> BLIGHTED_GRAVEL = register("blighted_gravel",
            () -> new BlockFallingReturningState(0.6F, 0.0F, SoundType.GRAVEL, MapColor.COLOR_LIGHT_GREEN, Blocks.GRAVEL.defaultBlockState()));
    public static final RegistryObject<Block> BLIGHTED_DIRT_PATH = register("blighted_dirt_path", BlockBlightedPath::new);

    /** Flor dos pântanos; ingrediente do ensopado venenoso (comida de cruzamento), como fire/frost/lightning lily. */
    public static final RegistryObject<Block> POISON_LILY = register("poison_lily", BlockPoisonLily::new);

    /** Pilha de pepitas de esmeralda dos ninhos de veneno (mesmo bloco em camadas das pilhas de ouro do Ice and Fire). */
    public static final RegistryObject<Block> EMERALD_PILE = register("emerald_pile", BlockGoldPile::new);

    /** Pilha de lascas de eco dos ninhos de sculk. Brilha de leve, como o catalisador. */
    public static final RegistryObject<Block> ECHO_PILE = register("echo_pile", BlockEchoPile::new);

    /** Pilha de carvão dos ninhos de bactéria. */
    public static final RegistryObject<Block> COAL_PILE = register("coal_pile", () -> new BlockNestPile(SoundType.TUFF, 0));

    /** Pilha de ectoplasma dos ninhos de fantasma: acesa e pegajosa. */
    public static final RegistryObject<Block> ECTOPLASM_PILE = register("ectoplasm_pile", () -> new BlockNestPile(SoundType.HONEY_BLOCK, 9));

    /** Pilha de fragmentos de prismarinho dos ninhos de água: tilinta como cristal e brilha de leve. */
    public static final RegistryObject<Block> PRISMARINE_PILE = register("prismarine_pile", () -> new BlockNestPile(SoundType.AMETHYST, 3));

    /** Pilha de pepitas de ferro dos ninhos do dragão dos ventos. */
    public static final RegistryObject<Block> PEARL_PILE = register("pearl_pile", () -> new BlockNestPile(SoundType.GLASS, 4));
    public static final RegistryObject<Block> IRON_PILE = register("iron_pile", () -> new BlockNestPile(SoundType.CHAIN, 0));

    /** Bancada genética: injeta num ovo o gene de uma seringa cheia. */
    public static final RegistryObject<Block> GENE_BENCH = register("gene_bench", BlockGeneBench::new);

    /** Cristal de Ether: resíduo do sopro do Dragão de Ether; contamina quem encosta e some sozinho. Sem item. */
    public static final RegistryObject<Block> ETHER_CRYSTAL = register("ether_crystal", () -> new BlockResidue(residue(MapColor.EMERALD, SoundType.AMETHYST_CLUSTER)
            .strength(0.3F).lightLevel(s -> 9).noCollission(), Ascension.ETHER));
    /** Óleo reluzente: resíduo do sopro do Dragão Phyrexian; atola e põe marcadores. Sem item. */
    public static final RegistryObject<Block> OIL_SLICK = register("oil_slick", () -> new BlockResidue(residue(MapColor.COLOR_BLACK, SoundType.HONEY_BLOCK)
            .strength(0.1F).speedFactor(0.55F).jumpFactor(0.7F).noCollission(), Ascension.PHYREXIAN));

    private static BlockBehaviour.Properties residue(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).sound(sound).noOcclusion().noLootTable().replaceable().pushReaction(PushReaction.DESTROY);
    }

    static {
        for (DragonVariant v : DragonVariant.ALL) {
            SCALE_BLOCKS.put(v, register("dragonscale_" + v.id(), () -> new BlockVariantScales(v)));
        }
    }

    private PDBlocks() {
    }

    /** Blocos de uma forja: {@code dragonsteel_<dragão>_block} e {@code dragonforge_<dragão>_brick|input|core|core_disabled}. */
    public record Forge(RegistryObject<Block> steelBlock, RegistryObject<Block> brick, RegistryObject<Block> input,
                        RegistryObject<Block> core, RegistryObject<Block> coreDisabled) {
    }

    public static Forge forge(ModDragon dragon) {
        return FORGES.get(dragon);
    }

    /** O núcleo aceso não tem item: quebrado, devolve o apagado, como no Ice and Fire. */
    public static boolean hasItem(String name) {
        return !(name.startsWith("dragonforge_") && name.endsWith("_core")) && !name.equals("ether_crystal") && !name.equals("oil_slick");
    }

    public static RegistryObject<Block> register(String name, Supplier<? extends Block> block) {
        return BLOCKS.register(name, block);
    }
}
