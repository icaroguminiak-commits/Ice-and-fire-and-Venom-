package com.glitchcat.poisondragons.gametest;

import net.minecraft.world.item.Items;
import net.minecraft.world.entity.decoration.ArmorStand;
import com.glitchcat.poisondragons.transcend.AscendedBreath;
import com.glitchcat.poisondragons.transcend.Ascension;
import net.minecraft.world.phys.Vec3;
import com.glitchcat.poisondragons.bond.Gesture;
import com.glitchcat.poisondragons.bond.AffectionBrain;
import com.glitchcat.poisondragons.bond.DragonBond;
import com.glitchcat.poisondragons.forge.BlockElementForgeInput;
import com.glitchcat.poisondragons.registry.SteelItems;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.github.alexthe666.iceandfire.entity.IafEntityRegistry;
import com.github.alexthe666.iceandfire.block.BlockGoldPile;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.ClientHooks;
import com.glitchcat.poisondragons.client.render.DragonRenderState;
import com.glitchcat.poisondragons.client.screen.DnaScreen;
import com.glitchcat.poisondragons.entity.EntityPoisonDragon;
import com.glitchcat.poisondragons.entity.EntityPoisonDragonEgg;
import com.glitchcat.poisondragons.entity.EntitySculkDragon;
import com.glitchcat.poisondragons.entity.EntitySculkDragonEgg;
import com.glitchcat.poisondragons.entity.PoisonVariant;
import com.glitchcat.poisondragons.entity.SculkVariant;
import com.glitchcat.poisondragons.genetics.BoneMaterial;
import com.glitchcat.poisondragons.genetics.Covering;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.DragonRank;
import com.glitchcat.poisondragons.genetics.HornShape;
import com.glitchcat.poisondragons.genetics.PatternType;
import com.glitchcat.poisondragons.genetics.Temperament;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import com.glitchcat.poisondragons.entity.WaterVariant;
import com.glitchcat.poisondragons.entity.EntityWaterDragon;
import com.glitchcat.poisondragons.entity.EntityWaterDragonEgg;
import com.glitchcat.poisondragons.entity.BacteriaVariant;
import com.glitchcat.poisondragons.entity.EntityBacteriaDragon;
import com.glitchcat.poisondragons.entity.EntityBacteriaDragonEgg;
import com.glitchcat.poisondragons.entity.GhostVariant;
import com.glitchcat.poisondragons.entity.EntityGhostDragon;
import com.glitchcat.poisondragons.entity.EntityGhostDragonEgg;
import com.glitchcat.poisondragons.entity.WindVariant;
import com.glitchcat.poisondragons.entity.EntityWindDragon;
import com.glitchcat.poisondragons.entity.EntityWindDragonEgg;
import com.glitchcat.poisondragons.entity.EndVariant;
import com.glitchcat.poisondragons.entity.EntityEndDragon;
import com.glitchcat.poisondragons.entity.EntityEndDragonEgg;

/**
 * Vitrine automática (só em desenvolvimento, {@code ./gradlew runClient -Pshowcase}): cria (se preciso) o mundo plano
 * "showcase", monta cada cena, tira screenshots em run/screenshots e fecha o jogo.
 * {@code POISONDRAGONS_VITRINE=nome1,nome2} roda só os passos com esses prefixos.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID, value = Dist.CLIENT)
public final class Showcase {
    private static final boolean ENABLED = Boolean.getBoolean("poisondragons.showcase");
    /** {@code POISONDRAGONS_VITRINE=mundo}: em vez do mundo plano, um mundo comum, para ver os ninhos nascerem sozinhos. */
    /** Só com o filtro "ruinas": gera um pedaço do mundo comum e confere os ninhos do dragão do End perto das estruturas. */
    private static final boolean RUINS = "ruinas".equals(System.getenv("POISONDRAGONS_VITRINE"));
    /** Só com o filtro "ninhos": nasce ninho de todos os dragões em cada bioma do pack, e o amuleto maior acha as cavernas. */
    private static final boolean NESTS = "ninhos".equals(System.getenv("POISONDRAGONS_VITRINE"));
    private static final boolean REAL_WORLD = RUINS || NESTS || "mundo".equals(System.getenv("POISONDRAGONS_VITRINE"));
    private static final String WORLD = RUINS ? "showcase_ruinas" : NESTS ? "showcase_ninhos" + System.currentTimeMillis() / 1000 : REAL_WORLD ? "showcase_mundo4" : "showcase";
    /** O servidor está ocupado gerando terreno: a vitrine espera. */
    private static volatile boolean busy;
    /** Cavernas de sculk achadas no mundo comum. */
    private static final List<BlockPos> caves = new ArrayList<>();
    private static final int START = 120;
    private static final int Y = 100;

    private record Step(String name, CameraType camera, boolean hud, int delay, Consumer<ServerPlayer> server,
                        Consumer<ServerPlayer> everyTick, Runnable client) {
    }

    private static final List<Step> STEPS = new ArrayList<>();
    private static int tick = -1;
    private static int stepStart = START;
    private static BlockPos nest = BlockPos.ZERO;
    private static int index = 0;
    private static boolean creatingWorld = false;

    private static final Consumer<ServerPlayer> NONE = p -> {
    };
    private static final Runnable NONE_C = () -> {
    };

    static {
        // As quatro variantes, do verde-claro ao amarelo
        step("variantes", null, false, 50, p -> {
            clear(p);
            look(p, 0F, 12F);
            for (PoisonVariant v : PoisonVariant.values()) {
                poison(p, v, -10.5 + v.ordinal() * 7, 16, 55, null);
            }
        }, NONE, NONE_C);
        step("variantes_perto", null, false, 40, p -> {
            clear(p);
            look(p, 0F, 18F);
            poison(p, PoisonVariant.JADE, -3.5, 9, 35, null);
            poison(p, PoisonVariant.SULFUR, 3.5, 9, 35, null);
        }, NONE, NONE_C);

        // Filhotes de cruzamento com desenhos diferentes
        step("desenhos", null, false, 50, p -> {
            clear(p);
            look(p, 0F, 16F);
            PatternType[] patterns = {PatternType.SPOTS, PatternType.STRIPES, PatternType.MARBLE,
                    PatternType.ROSETTES, PatternType.RETICULATED, PatternType.CHEVRONS};
            for (int i = 0; i < patterns.length; i++) {
                DragonGenome g = bred("poison", i % 4, (i + 1) % 4, 100 + i);
                g.pattern[0] = patterns[i];
                g.pattern[1] = patterns[i];
                g.contrast[0] = g.contrast[1] = 0.85f;
                g.density[0] = g.density[1] = 0.55f;
                g.invalidate();
                poison(p, PoisonVariant.byIndex(i), -12.5 + (i % 3) * 12.5, 12 + (i / 3) * 9, 30, g);
            }
        }, NONE, NONE_C);

        // Recessivos raros: albino, melânico e brilho (de noite)
        step("raros", null, false, 50, p -> {
            clear(p);
            run(p, "time set 18000");
            look(p, 0F, 14F);
            DragonGenome albino = bred("poison", 0, 1, 7);
            albino.albino[0] = albino.albino[1] = true;
            DragonGenome melanic = bred("poison", 2, 3, 8);
            melanic.melanistic[0] = melanic.melanistic[1] = true;
            DragonGenome glow = bred("poison", 1, 3, 9);
            glow.glow[0] = glow.glow[1] = true;
            glow.pattern[0] = glow.pattern[1] = PatternType.SPOTS;
            glow.contrast[0] = glow.contrast[1] = 0.9f;
            for (DragonGenome g : new DragonGenome[]{albino, melanic, glow}) {
                g.invalidate();
            }
            poison(p, PoisonVariant.JADE, -8.5, 12, 40, albino);
            poison(p, PoisonVariant.CHARTREUSE, 0.5, 12, 40, melanic);
            poison(p, PoisonVariant.PERIDOT, 9.5, 12, 40, glow);
        }, NONE, () -> {
        });

        // Dragões do Ice and Fire: selvagem (textura original) x filhote de cruzamento (procedural)
        step("nativos", null, false, 50, p -> {
            clear(p);
            run(p, "time set 6000");
            look(p, 0F, 14F);
            String[] types = {"fire", "ice", "lightning"};
            EntityType<?>[] entityTypes = {IafEntityRegistry.FIRE_DRAGON.get(), IafEntityRegistry.ICE_DRAGON.get(),
                    IafEntityRegistry.LIGHTNING_DRAGON.get()};
            for (int i = 0; i < 3; i++) {
                dragon(p, entityTypes[i], 0, -15.5 + i * 11, 10, 30, null);
                DragonGenome g = bred(types[i], 0, 2, 200 + i);
                g.pattern[0] = g.pattern[1] = i == 0 ? PatternType.STRIPES : i == 1 ? PatternType.SPOTS : PatternType.MARBLE;
                g.invalidate();
                dragon(p, entityTypes[i], 1, -10.5 + i * 11, 18, 30, g);
            }
        }, NONE, NONE_C);

        // O sopro venenoso sobre a grama
        step("sopro", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            run(p, "fill ~-12 " + (Y - 1) + " ~6 ~12 " + (Y - 1) + " ~30 minecraft:grass_block");
            look(p, 20F, 10F);
            EntityPoisonDragon d = poison(p, PoisonVariant.PERIDOT, -6.5, 10, 70, null);
            d.setYRot(150F);
            d.yBodyRot = 150F;
        }, p -> {
            ServerLevel level = p.serverLevel();
            for (EntityPoisonDragon d : level.getEntitiesOfClass(EntityPoisonDragon.class, p.getBoundingBox().inflate(40))) {
                d.setBreathingFire(true);
                d.stimulateFire(p.getX() + 2, Y, p.getZ() + 20, 1);
            }
        }, NONE_C);

        // Ovos das quatro variantes e um ovo de cruzamento
        step("ovos", null, false, 30, p -> {
            clear(p);
            run(p, "fill ~-6 " + (Y - 1) + " ~3 ~6 " + (Y - 1) + " ~6 minecraft:mud");
            look(p, 0F, 38F);
            for (PoisonVariant v : PoisonVariant.values()) {
                egg(p, v, -4.5 + v.ordinal() * 2.5, 4.5, null);
            }
            DragonGenome g = bred("poison", 0, 3, 55);
            g.pattern[0] = g.pattern[1] = PatternType.SPOTS;
            g.invalidate();
            egg(p, PoisonVariant.CHARTREUSE, 5.5, 4.5, g);
        }, NONE, NONE_C);

        // Tela da Lente de Linhagem (o dragão nasce num passo; a tela abre no seguinte, quando ele já existe no cliente)
        step("lente_dragao", null, false, 25, p -> {
            clear(p);
            look(p, 0F, 15F);
            DragonGenome g = bred("poison", 1, 3, 77);
            g.pattern[0] = PatternType.STRIPES;
            g.pattern[1] = PatternType.SOLID;
            g.glow[1] = true;
            g.motherName = "Vespa";
            g.fatherName = "Cicuta";
            g.invalidate();
            EntityPoisonDragon d = poison(p, PoisonVariant.PERIDOT, 0.5, 8, 35, g);
            d.setCustomName(Component.literal("Absinto"));
        }, NONE, NONE_C);
        step("lente", null, true, 20, NONE, NONE, () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.player != null) {
                for (Entity e : mc.level.getEntitiesOfClass(EntityPoisonDragon.class, mc.player.getBoundingBox().inflate(30))) {
                    ClientHooks.openLineageScreen(e);
                    break;
                }
            }
        });

        // Armadura de escamas e espada de aço dracônico de veneno
        step("armadura", CameraType.THIRD_PERSON_FRONT, false, 30, p -> {
            closeScreen();
            clear(p);
            PoisonVariant v = PoisonVariant.CHARTREUSE;
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(v).get()));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(v).get()));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(v).get()));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(v).get()));
            p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(PDItems.steel(ModDragon.POISON).sword().get()));
            p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(PDItems.DRAGONBONE_SWORD_POISON.get()));
            look(p, 180F, 10F);
        }, NONE, NONE_C);
        // Aço dracônico de cada dragão: o jogador vestido, o dragão vestido e a forja montada, acesa
        for (ModDragon steel : ModDragon.values()) {
            String id = steel == ModDragon.POISON ? "" : "_" + steel.id;
            SteelItems items = PDItems.steel(steel);
            step("armadura_aco" + id, CameraType.THIRD_PERSON_FRONT, false, 25, p -> {
                closeScreen();
                clear(p);
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(items.helmet().get()));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(items.chestplate().get()));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(items.leggings().get()));
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack(items.boots().get()));
                p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(items.sword().get()));
                p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(items.axe().get()));
                look(p, 180F, 10F);
            }, NONE, NONE_C);
            step("dragao_armadura" + id, CameraType.FIRST_PERSON, false, 40, p -> {
                clear(p);
                for (EquipmentSlot s : EquipmentSlot.values()) {
                    p.setItemSlot(s, ItemStack.EMPTY);
                }
                look(p, 0F, 14F);
                EntityDragonBase d = switch (steel) {
                    case SCULK -> dragon(p, PDEntities.SCULK_DRAGON.get(), 0, 0.5, 12, 60, null);
                    case WATER -> dragon(p, PDEntities.WATER_DRAGON.get(), 2, 0.5, 12, 60, null);
                    default -> poison(p, PoisonVariant.SULFUR, 0.5, 12, 60, null);
                };
                EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (int i = 0; i < slots.length; i++) {
                    d.setItemSlot(slots[i], new ItemStack(items.dragonArmor().get(i).get()));
                }
            }, NONE, NONE_C);
            step("forja" + id, CameraType.FIRST_PERSON, false, 30, p -> {
                clear(p);
                BlockPos core = BlockPos.containing(p.getX() - 1.5, Y + 1, p.getZ() + 5.5);
                // de nordeste, para ver a frente, a abertura acesa (leste) e o bloco de aço
                p.teleportTo(p.serverLevel(), 4.5, Y, 1.5, 45F, 10F);
                ForgeBuilder.build(p.serverLevel(), core, steel);
                p.serverLevel().setBlock(core.east(), p.serverLevel().getBlockState(core.east()).setValue(BlockElementForgeInput.ACTIVE, true), 3);
                // um bloco de aço e o lingote ao lado, para ver as texturas
                p.serverLevel().setBlock(core.offset(3, -1, 0), PDBlocks.forge(steel).steelBlock().get().defaultBlockState(), 3);
            }, NONE, NONE_C);
        }

        // ---------------------------------------------------------------- mutações (closes, rotação e câmera travadas)
        // Asas: 6 asas (pares de tamanhos diferentes) e 4 asas, pairando, vistas de cima
        for (int view = 0; view < 2; view++) {
            float yaw = view == 0 ? 15F : 120F; // por trás (visão de quem monta) e de lado
            shot(view == 0 ? "mut_asas6" : "mut_asas6_lado", 60, 55, p -> {
                aim(p, 6, 0.5, 3, 9);
                hover(mutant(p, PoisonVariant.PERIDOT, 0.5, 9, 25, 301, g -> {
                    g.wings[0] = g.wings[1] = 3;
                    g.wingSizeB[0] = g.wingSizeB[1] = 0.6F;
                    g.wingSizeC[0] = g.wingSizeC[1] = 0.2F;
                }), yaw);
            });
        }
        shot("mut_asas4", 60, 50, p -> {
            aim(p, 3, 0.5, 3, 10);
            hover(mutant(p, PoisonVariant.JADE, 0.5, 10, 25, 300, g -> {
                g.wings[0] = g.wings[1] = 2;
                g.wingSizeB[0] = g.wingSizeB[1] = 0.9F;
            }), 150F);
        });

        shot("mut_asas6_chao", 40, 45, p -> {
            aim(p, 2, 0.5, 1.5, 9);
            pose(mutant(p, PoisonVariant.SULFUR, 0.5, 9, 25, 302, g -> {
                g.wings[0] = g.wings[1] = 3;
                g.wingSizeB[0] = g.wingSizeB[1] = 0.7F;
                g.wingSizeC[0] = g.wingSizeC[1] = 0.3F;
            }), 140F);
        });

        // Patas: 8 no chão (de três quartos) e no ar (de lado), e 1 pata
        shot("mut_patas8", 40, 40, p -> {
            aim(p, 0, 0.5, 1, 7);
            pose(mutant(p, PoisonVariant.CHARTREUSE, 0.5, 7, 25, 312, g -> g.legs[0] = g.legs[1] = 8), 165F);
        });
        shot("mut_patas8_ar", 40, 40, p -> {
            aim(p, 0, 0.5, 2, 8);
            hover(mutant(p, PoisonVariant.CHARTREUSE, 0.5, 8, 25, 312, g -> g.legs[0] = g.legs[1] = 8), 90F);
        });
        shot("mut_patas1", 40, 40, p -> {
            aim(p, 0, 0.5, 1, 7);
            pose(mutant(p, PoisonVariant.JADE, 0.5, 7, 25, 310, g -> g.legs[0] = g.legs[1] = 1), 160F);
        });

        // 9 caudas (de costas, de cima) e 3 / 2 cabeças com temperamentos diferentes
        shot("mut_caudas9", 40, 45, p -> {
            aim(p, 4, 0.5, 1, 7);
            pose(mutant(p, PoisonVariant.CHARTREUSE, 0.5, 8, 25, 320, g -> g.tails[0] = g.tails[1] = 9), 20F);
        });
        shot("mut_cabecas3", 40, 35, p -> {
            aim(p, 2, 0.5, 1, 6);
            pose(mutant(p, PoisonVariant.SULFUR, 0.5, 8, 25, 322, g -> {
                g.heads[0] = g.heads[1] = 3;
                g.temperament[0] = Temperament.AGGRESSIVE;
                g.temperament[1] = Temperament.SLEEPY;
            }), 180F);
        });
        shot("mut_cabecas2", 40, 35, p -> {
            aim(p, 2, 0.5, 1, 6);
            pose(mutant(p, PoisonVariant.JADE, 0.5, 8, 25, 321, g -> {
                g.heads[0] = g.heads[1] = 2;
                g.temperament[0] = Temperament.PLAYFUL;
                g.temperament[1] = Temperament.CURIOUS;
            }), 160F);
        });

        // Chifres: um formato por foto, cabeça de perto
        for (HornShape h : HornShape.values()) {
            shot("mut_chifre_" + h.id, 25, 30, p -> {
                aim(p, 1.2, 0.5, 1, 5.5);
                pose(mutant(p, PoisonVariant.byIndex(h.ordinal()), 0.5, 7.5, 25, 330 + h.ordinal(), g -> {
                    g.hornShape[0] = g.hornShape[1] = h;
                    g.hornSize[0] = g.hornSize[1] = 0.9F;
                }), 155F);
            });
        }

        // Revestimento: pelagem, plumagem, penugem e cromado (de três quartos)
        shot("mut_pelagem", 50, 35, p -> {
            aim(p, 1.5, 0.5, 1, 8);
            pose(mutant(p, PoisonVariant.JADE, 0.5, 8, 30, 340, g -> {
                g.covering[0] = g.covering[1] = Covering.FUR;
                g.hornShape[0] = g.hornShape[1] = HornShape.ANTLER;
            }), 120F);
        });
        shot("mut_plumagem", 50, 35, p -> {
            aim(p, 1.5, 0.5, 1, 8);
            pose(mutant(p, PoisonVariant.PERIDOT, 0.5, 8, 30, 341, g -> g.covering[0] = g.covering[1] = Covering.FEATHERS), 120F);
        });
        shot("mut_penugem", 50, 35, p -> {
            aim(p, 1.5, 0.5, 1, 8);
            pose(mutant(p, PoisonVariant.CHARTREUSE, 0.5, 8, 30, 342, g -> {
                g.covering[0] = Covering.FUR;
                g.covering[1] = Covering.FEATHERS;
            }), 120F);
        });
        shot("mut_cromado", 50, 35, p -> {
            aim(p, 1.5, 0.5, 1, 8);
            pose(mutant(p, PoisonVariant.SULFUR, 0.5, 8, 30, 343, g -> g.chrome[0] = g.chrome[1] = true), 150F);
        });

        // Com -Pshaders: cromados (veneno e nativos) e sculk em cada pacote de run/shaderpacks
        for (String pack : shaderPacks()) {
            String id = pack.replace(".zip", "").replaceAll("[^A-Za-z0-9]+", "_").toLowerCase();
            for (int k = 0; k < 2; k++) {
                boolean close = k == 0;
                shot("pacote_" + id + (close ? "_perto" : "_nativos"), close ? 90 : 60, close ? 35 : 42, p -> {
                    if (close) {
                        p.getServer().execute(() -> Minecraft.getInstance().execute(() -> useShaderPack(pack)));
                    }
                    run(p, "time set 3000");
                    aim(p, 1.5, 0.5, 1, 8);
                    if (close) {
                        pose(mutant(p, PoisonVariant.JADE, 0.5, 8, 30, 343, g -> g.chrome[0] = g.chrome[1] = true), 150F);
                    } else {
                        pose(nativeMutant(p, 0, 4.5, 9, g -> g.chrome[0] = g.chrome[1] = true), 130F);
                        pose(nativeMutant(p, 1, -3.5, 9, g -> g.chrome[0] = g.chrome[1] = true), 220F);
                    }
                });
            }
        }

        // Luminosos (de noite): antenas e penas com pontas acesas (esquerda) e brilho fraco (direita)
        shot("mut_luz", 60, 45, p -> {
            run(p, "time set 18000");
            aim(p, 1.5, 0.5, 1, 8);
            pose(mutant(p, PoisonVariant.PERIDOT, 4, 8, 25, 350, g -> {
                g.luminous[0] = g.luminous[1] = true;
                g.hornShape[0] = g.hornShape[1] = HornShape.ANTENNAE;
                g.covering[0] = g.covering[1] = Covering.FEATHERS;
            }), 170F);
            pose(mutant(p, PoisonVariant.JADE, -3, 8, 25, 351, g -> {
                g.luminous[0] = true;
                g.luminous[1] = false;
            }), 190F);
        });

        // Ossos cristalizados: dois materiais por foto, de perto; depois misturados, luminosos (de noite) e metálicos
        BoneMaterial[] materials = BoneMaterial.values();
        HornShape[] boneHorns = {HornShape.CLASSIC, HornShape.GOAT, HornShape.ANTLER, HornShape.DEER, HornShape.SPIKES, HornShape.MOOSE};
        for (int n = 0; n < 6; n++) {
            int at = n;
            shot("ossos_" + materials[n * 2 + 1].id, 50, 40, p -> {
                run(p, "time set 6000");
                aim(p, 2.2, 0.5, 1, 7);
                for (int side = 0; side < 2; side++) {
                    BoneMaterial material = materials[at * 2 + 1 + side];
                    pose(mutant(p, PoisonVariant.values()[(at + side) % 4], side == 0 ? 3.4 : -2.6, 7.5, 18, 800 + at, g -> {
                        g.bones[0] = g.bones[1] = material;
                        g.hornShape[0] = g.hornShape[1] = boneHorns[at];
                    }), side == 0 ? 130F : 230F);
                }
            });
        }
        shot("ossos_netherite", 50, 40, p -> {
            aim(p, 2.2, 0.5, 1, 7);
            pose(mutant(p, PoisonVariant.SULFUR, 3.4, 7.5, 18, 810, g -> g.bones[0] = g.bones[1] = BoneMaterial.NETHERITE), 130F);
            pose(mutant(p, PoisonVariant.JADE, -2.6, 7.5, 18, 811, g -> {
                g.bones[0] = BoneMaterial.AMETHYST;
                g.bones[1] = BoneMaterial.GOLD;
            }), 230F);
        });
        for (int n = 0; n < 2; n++) {
            boolean night = n == 0;
            shot(night ? "ossos_noite" : "ossos_metal", 60, 40, p -> {
                run(p, night ? "time set 18000" : "time set 6000");
                aim(p, 2.2, 0.5, 1, 7);
                pose(mutant(p, PoisonVariant.PERIDOT, 3.4, 7.5, 18, 820, g -> {
                    g.bones[0] = g.bones[1] = BoneMaterial.CRYSTAL;
                    both(night ? g.glowingBones : g.metallicBones);
                }), 130F);
                pose(mutant(p, PoisonVariant.JADE, -2.6, 7.5, 18, 821, g -> {
                    g.bones[0] = g.bones[1] = night ? BoneMaterial.REDSTONE : BoneMaterial.LAPIS;
                    g.covering[0] = g.covering[1] = Covering.FUR;
                    both(night ? g.glowingBones : g.metallicBones);
                }), 230F);
            });
        }
        shot("ossos_sculk", 60, 40, p -> {
            run(p, "time set 6000");
            aim(p, 2.5, 0.5, 1, 8);
            DragonGenome g = WildGenomes.create("sculk", 0, net.minecraft.util.RandomSource.create(830));
            g.bones[0] = g.bones[1] = BoneMaterial.DIAMOND;
            g.invalidate();
            pose(dragon(p, PDEntities.SCULK_DRAGON.get(), 0, 0.5, 8, 25, g), 140F);
        });

        // Olhos: 1, 3, 4 e 5 olhos, de perto
        for (int count : new int[]{1, 3, 4, 5}) {
            shot("mut_olhos" + count, 35, 30, p -> {
                aim(p, 0.4, 0.5, 0.8, 3);
                pose(mutant(p, PoisonVariant.byIndex(count), 0.5, 5.2, 25, 350 + count, g -> g.eyes[0] = g.eyes[1] = count), 150F);
            });
        }

        // Um olho só, dos dois lados e de frente: só um lado do rosto tem olho
        for (int k = 0; k < 3; k++) {
            float yaw = new float[]{90F, -90F, 180F}[k];
            shot("mut_umolho_" + new String[]{"lado_a", "lado_b", "frente"}[k], 35, 32, p -> {
                aim(p, 0.4, 0.5, 0.8, 4);
                pose(mutant(p, PoisonVariant.JADE, yaw == 90F ? 2.4 : yaw == -90F ? -1.4 : 0.5, yaw == 180F ? 7 : 4.5, 25, 351,
                        g -> g.eyes[0] = g.eyes[1] = 1), yaw);
            });
        }

        // Caudas bifurcadas: 1, 2 e 3 divisões numa cauda, e 3 caudas bifurcadas com plumagem
        for (int forks = 1; forks <= 3; forks++) {
            int f = forks;
            shot("mut_bifurcada" + f, 45, 32, p -> {
                aim(p, 4, 0.5, 1, 6);
                pose(mutant(p, PoisonVariant.byIndex(f), 0.5, 9, 25, 400 + f, g -> g.forks[0] = g.forks[1] = f), 20F);
            });
        }
        shot("mut_bifurcada_penas", 45, 38, p -> {
            aim(p, 5, 0.5, 1, 6);
            pose(mutant(p, PoisonVariant.JADE, 0.5, 9, 25, 405, g -> {
                g.forks[0] = g.forks[1] = 2;
                g.tails[0] = g.tails[1] = 3;
                g.covering[0] = g.covering[1] = Covering.FEATHERS;
            }), 10F);
        });

        // Heterocromia (os dois lados do rosto) e olhos fluorescentes (de noite). Nunca no tick 44..49 do dragão: ele pisca
        for (int side = 0; side < 2; side++) {
            float yaw = side == 0 ? 120F : -120F;
            double x = side == 0 ? 2.2 : -1.2;
            shot("mut_heterocromia_" + (side == 0 ? "a" : "b"), 35, 30, p -> {
                aim(p, 0.4, 0.5, 0.8, 4);
                pose(mutant(p, PoisonVariant.PERIDOT, x, 5, 25, 410, g -> {
                    g.heterochromia[0] = g.heterochromia[1] = true;
                    g.eye[0] = 0x2F6BFF;
                    g.eye[1] = 0xFF8A1E;
                }), yaw);
            });
            shot("mut_olhos_neon_" + (side == 0 ? "a" : "b"), 60, 30, p -> {
                run(p, "time set 18000");
                aim(p, 0.4, 0.5, 0.8, 4);
                pose(mutant(p, PoisonVariant.JADE, x, 5, 25, 411, g -> {
                    g.fluorescentEyes[0] = g.fluorescentEyes[1] = true;
                    g.heterochromia[0] = g.heterochromia[1] = true;
                    g.eye[0] = 0x32FF6A;
                    g.eye[1] = 0xFF2FD0;
                }), yaw);
            });
        }
        shot("mut_olhos_neon_longe", 60, 35, p -> {
            run(p, "time set 18000");
            aim(p, 0.8, 0.5, 0.9, 8);
            pose(mutant(p, PoisonVariant.SULFUR, 0.5, 12, 25, 412, g -> {
                g.fluorescentEyes[0] = g.fluorescentEyes[1] = true;
                g.eyes[0] = g.eyes[1] = 5;
            }), 140F);
        });

        // Escamas de sculk num dragão de veneno (de dia e de noite) e sculk com pelagem e plumagem
        shot("mut_escamas_sculk", 50, 35, p -> {
            aim(p, 1.5, 0.5, 1, 8);
            pose(mutant(p, PoisonVariant.SULFUR, 0.5, 8, 30, 420, g -> g.covering[0] = g.covering[1] = Covering.SCULK), 120F);
        });
        shot("mut_escamas_sculk_noite", 50, 35, p -> {
            run(p, "time set 18000");
            aim(p, 1.5, 0.5, 1, 8);
            pose(mutant(p, PoisonVariant.JADE, 0.5, 8, 30, 421, g -> g.covering[0] = g.covering[1] = Covering.SCULK), 140F);
        });
        shot("mut_sculk_pelo_penas", 50, 45, p -> {
            aim(p, 2, 0.5, 1, 9);
            pose(mutant(p, PoisonVariant.PERIDOT, 4, 9, 25, 422, g -> {
                g.covering[0] = Covering.SCULK;
                g.covering[1] = Covering.FUR;
            }), 130F);
            pose(mutant(p, PoisonVariant.CHARTREUSE, -3, 9, 25, 423, g -> {
                g.covering[0] = Covering.SCULK;
                g.covering[1] = Covering.FEATHERS;
            }), 220F);
        });

        // Prognata: de lado e de três quartos
        for (int k = 0; k < 2; k++) {
            float yaw = k == 0 ? 90F : 150F;
            shot(k == 0 ? "mut_prognata_lado" : "mut_prognata", 35, 30, p -> {
                aim(p, 0.4, 0.5, 0.8, 4);
                pose(mutant(p, PoisonVariant.CHARTREUSE, yaw == 90F ? 2.4 : 0.5, yaw == 90F ? 4.5 : 5.2, 25, 430,
                        g -> g.prognathism[0] = g.prognathism[1] = true), yaw);
            });
        }

        // ---------------------------------------------------------------- dragão de sculk (Deep Dark)
        shot("sculk_variantes", 60, 60, p -> {
            aim(p, 3, 0.5, 1, 12);
            for (SculkVariant v : SculkVariant.values()) {
                pose(dragon(p, PDEntities.SCULK_DRAGON.get(), v.ordinal(), 10 - v.ordinal() * 6.2, 13, 25, null), 160F);
            }
        });
        shot("sculk_perto", 60, 40, p -> {
            aim(p, 1.5, 0.5, 1.2, 8);
            pose(dragon(p, PDEntities.SCULK_DRAGON.get(), SculkVariant.WARDEN.ordinal(), 0.5, 8, 40, null), 140F);
        });
        shot("sculk_rosto", 60, 30, p -> {
            aim(p, 1.0, 0.5, 1.4, 6);
            pose(dragon(p, PDEntities.SCULK_DRAGON.get(), SculkVariant.SCULK.ordinal(), 0.5, 8, 40, null), 170F);
        });
        shot("sculk_noite", 60, 42, p -> {
            run(p, "time set 18000");
            aim(p, 1.5, 0.5, 1.2, 8);
            pose(dragon(p, PDEntities.SCULK_DRAGON.get(), SculkVariant.SCULK.ordinal(), 3.5, 9, 40, null), 150F);
            pose(dragon(p, PDEntities.SCULK_DRAGON.get(), SculkVariant.ECHO.ordinal(), -3.5, 9, 40, null), 210F);
        });
        shot("sculk_voo", 60, 55, p -> {
            aim(p, 3, 0.5, 3, 10);
            hover(dragon(p, PDEntities.SCULK_DRAGON.get(), SculkVariant.DEEPSLATE.ordinal(), 0.5, 11, 40, null), 150F);
        });
        shot("sculk_morto", 60, 45, p -> {
            aim(p, 2, 0.5, 0.5, 8);
            EntityDragonBase corpse = dragon(p, PDEntities.SCULK_DRAGON.get(), 1, 3.5, 8, 35, null);
            corpse.setModelDead(true);
            pose(corpse, 150F);
            EntityDragonBase bones = dragon(p, PDEntities.SCULK_DRAGON.get(), 0, -3.5, 8, 35, null);
            bones.setModelDead(true);
            bones.setDeathStage((bones.getAgeInDays() / 5) / 2 + 1);
            pose(bones, 210F);
        });
        // Sculk cruzado com mutações que não são dele: 2 cabeças, chifres de veado, bifurcação e cromado
        shot("sculk_mutante", 60, 48, p -> {
            aim(p, 2.5, 0.5, 1.2, 10);
            DragonGenome g = bred("sculk", 2, 1, 440);
            g.heads[0] = g.heads[1] = 2;
            g.hornShape[0] = g.hornShape[1] = HornShape.DEER;
            g.forks[0] = g.forks[1] = 1;
            g.invalidate();
            pose(dragon(p, PDEntities.SCULK_DRAGON.get(), 2, 3.5, 10, 35, g), 150F);
            DragonGenome c = bred("sculk", 0, 3, 441);
            c.chrome[0] = c.chrome[1] = true;
            c.wings[0] = c.wings[1] = 2;
            c.invalidate();
            pose(dragon(p, PDEntities.SCULK_DRAGON.get(), 0, -3.5, 10, 35, c), 210F);
        });
        step("sculk_sopro", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            run(p, "time set 18000");
            run(p, "fill ~-12 " + (Y - 1) + " ~6 ~12 " + (Y - 1) + " ~30 minecraft:deepslate");
            look(p, 20F, 10F);
            EntityDragonBase d = dragon(p, PDEntities.SCULK_DRAGON.get(), 0, -6.5, 10, 70, null);
            d.setYRot(150F);
            d.yBodyRot = 150F;
        }, p -> {
            for (EntitySculkDragon d : p.serverLevel().getEntitiesOfClass(EntitySculkDragon.class, p.getBoundingBox().inflate(40))) {
                d.setBreathingFire(true);
                d.stimulateFire(p.getX() + 2, Y, p.getZ() + 20, 1);
            }
        }, NONE_C);
        step("sculk_ovos", null, false, 30, p -> {
            clear(p);
            run(p, "fill ~-6 " + (Y - 1) + " ~3 ~6 " + (Y - 1) + " ~6 minecraft:sculk");
            look(p, 0F, 38F);
            for (SculkVariant v : SculkVariant.values()) {
                EntitySculkDragonEgg egg = PDEntities.SCULK_DRAGON_EGG.get().create(p.serverLevel());
                egg.setVariant(v);
                egg.moveTo(-3.5 + v.ordinal() * 2.5, Y, 4.5, 0F, 0F);
                p.serverLevel().addFreshEntity(egg);
            }
            for (int i = 0; i < 8; i++) {
                p.serverLevel().setBlock(new BlockPos(-4 + i, Y, 6), PDBlocks.ECHO_PILE.get().defaultBlockState()
                        .setValue(BlockGoldPile.LAYERS, i + 1), 3);
            }
        }, NONE, NONE_C);
        for (SculkVariant v : SculkVariant.values()) {
            step("sculk_armadura_" + v.id(), CameraType.THIRD_PERSON_FRONT, false, 25, p -> {
                clear(p);
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(v).get()));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(v).get()));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(v).get()));
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(v).get()));
                p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(PDItems.DRAGONBONE_SWORD_SCULK.get()));
                look(p, 180F, 10F);
            }, NONE, NONE_C);
        }
        step("water_variantes", CameraType.FIRST_PERSON, false, 80, p -> {
            clear(p);
            run(p, "time set 6000");
            look(p, 0F, 5F);
            for (WaterVariant v : WaterVariant.values()) {
                pose(dragon(p, PDEntities.WATER_DRAGON.get(), v.ordinal(), -10.5 + v.ordinal() * 7, 18, 40, null), 160F);
            }
        }, NONE, NONE_C);
        // closes: chifres de coral, brânquias, barbicha de alga, corais e pepinos-do-mar no dorso
        shot("water_perto", 60, 40, p -> {
            aim(p, 1.5, 0.5, 1.2, 8);
            pose(dragon(p, PDEntities.WATER_DRAGON.get(), 1, 0.5, 8, 40, null), 140F);
        });
        shot("water_rosto", 60, 30, p -> {
            aim(p, 1.0, 0.5, 1.4, 6);
            pose(dragon(p, PDEntities.WATER_DRAGON.get(), 2, 0.5, 8, 40, null), 170F);
        });
        shot("water_dorso", 60, 45, p -> {
            aim(p, 5, 0.5, 0.5, 7);
            pose(dragon(p, PDEntities.WATER_DRAGON.get(), 3, 0.5, 8, 40, null), 100F);
        });
        shot("water_noite", 60, 42, p -> {
            run(p, "time set 18000");
            aim(p, 1.5, 0.5, 1.2, 8);
            pose(dragon(p, PDEntities.WATER_DRAGON.get(), 0, 3.5, 9, 40, null), 150F);
            pose(dragon(p, PDEntities.WATER_DRAGON.get(), 3, -3.5, 9, 40, null), 210F);
        });
        shot("water_nadando", 80, 50, p -> {
            run(p, "time set 6000");
            run(p, "fill -10 " + (Y - 4) + " 2 10 " + (Y - 1) + " 20 minecraft:water");
            aim(p, 2.5, 0.5, -1.5, 10);
            EntityDragonBase d = dragon(p, PDEntities.WATER_DRAGON.get(), 2, 0.5, 10, 40, null);
            d.setPos(d.getX(), Y - 2.5, d.getZ());
            pose(d, 150F);
        });
        step("water_sopro", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            look(p, 0F, 2F);
            // de lado, com o jato cruzando a foto
            pose(dragon(p, PDEntities.WATER_DRAGON.get(), 0, -11.5, 17, 70, null), -90F);
        }, p -> {
            for (EntityWaterDragon d : p.serverLevel().getEntitiesOfClass(EntityWaterDragon.class, p.getBoundingBox().inflate(40))) {
                d.setBreathingFire(true);
                d.stimulateFire(p.getX() + 14, Y, p.getZ() + 17, 1);
            }
        }, NONE_C);
        // crash de 21/12: dragão com contorno (efeito Brilho) e outro mod ocupando a pilha de memória da thread de render
        step("pilha_contorno", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            look(p, 0F, 8F);
            EntityType<?>[] types = {PDEntities.WATER_DRAGON.get(), PDEntities.BACTERIA_DRAGON.get(), PDEntities.GHOST_DRAGON.get(),
                    PDEntities.POISON_DRAGON.get()};
            for (int i = 0; i < types.length; i++) {
                EntityDragonBase d = pose(dragon(p, types[i], 0, -15 + i * 10, 22, 70, null), 160F);
                d.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 2000, 0, false, false));
            }
        }, NONE, () -> stackPressure = 30000);
        step("pilha_aperto", CameraType.FIRST_PERSON, false, 40, NONE, NONE, () -> stackPressure = 4000);
        step("pilha_fim", null, false, 2, NONE, NONE, () -> stackPressure = 0);
        step("water_ovos", null, false, 30, p -> {
            clear(p);
            look(p, 0F, 38F);
            for (WaterVariant v : WaterVariant.values()) {
                EntityWaterDragonEgg egg = PDEntities.WATER_DRAGON_EGG.get().create(p.serverLevel());
                egg.setVariant(v);
                egg.moveTo(-3.5 + v.ordinal() * 2.5, Y, 4.5, 0F, 0F);
                p.serverLevel().addFreshEntity(egg);
            }
        }, NONE, NONE_C);
        for (WaterVariant v : WaterVariant.values()) {
            step("water_armadura_" + v.id(), CameraType.THIRD_PERSON_FRONT, false, 25, p -> {
                clear(p);
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(v).get()));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(v).get()));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(v).get()));
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(v).get()));
                p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(PDItems.DRAGONBONE_SWORD_WATER.get()));
                look(p, 180F, 10F);
            }, NONE, NONE_C);
        }
        // a caverna dele, gerada num bloco maciço de pedra longe da origem e vista por dentro
        step("water_caverna_ida", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            camera = null;
            // longe das cavernas das rodadas anteriores: os ninhos guardam distância entre si
            nest = new BlockPos(8000 + (int) (System.currentTimeMillis() / 1000 % 20000) * 48, 0, 6000);
            p.teleportTo(p.serverLevel(), nest.getX() + 0.5, nest.getY(), nest.getZ(), 0F, 0F);
        }, NONE, NONE_C);
        step("water_caverna", CameraType.FIRST_PERSON, false, 100, p -> {
            int old = PDConfig.WATER_CAVE_CHANCE.get();
            PDConfig.WATER_CAVE_CHANCE.set(1);
            for (int y = nest.getY() - 42; y < nest.getY() + 48; y += 6) {
                run(p, "fill " + (nest.getX() - 34) + " " + y + " " + (nest.getZ() - 34) + " " + (nest.getX() + 34) + " " + (y + 5) + " "
                        + (nest.getZ() + 34) + " minecraft:stone");
            }
            run(p, "place feature poisondragons:water_dragon_cave " + nest.getX() + " " + nest.getY() + " " + nest.getZ());
            PDConfig.WATER_CAVE_CHANCE.set(old);
            List<EntityWaterDragon> found = p.serverLevel().getEntitiesOfClass(EntityWaterDragon.class, p.getBoundingBox().inflate(80));
            System.out.println("VITRINE caverna water: " + found.size() + " dragões, em " + nest);
            run(p, "effect give @s minecraft:night_vision 60 0 true");
            if (!found.isEmpty()) {
                found.get(0).setNoAi(true);
                nest = found.get(0).blockPosition();
            }
        }, p -> p.teleportTo(p.serverLevel(), nest.getX() - 6.5, nest.getY() + 4, nest.getZ() - 9.5, -35F, 12F), NONE_C);
        step("water_fim", null, false, 2, p -> run(p, "effect clear @s"), NONE, NONE_C);
        step("bacteria_variantes", CameraType.FIRST_PERSON, false, 80, p -> {
            clear(p);
            run(p, "time set 6000");
            look(p, 0F, 5F);
            for (BacteriaVariant v : BacteriaVariant.values()) {
                pose(dragon(p, PDEntities.BACTERIA_DRAGON.get(), v.ordinal(), -10.5 + v.ordinal() * 7, 18, 40, null), 160F);
            }
        }, NONE, NONE_C);
        // closes: algemas com correntes partidas, pústulas, veias e asas rasgadas
        shot("bacteria_perto", 60, 40, p -> {
            aim(p, 1.5, 0.5, 1.2, 8);
            pose(dragon(p, PDEntities.BACTERIA_DRAGON.get(), 0, 0.5, 8, 40, null), 140F);
        });
        shot("bacteria_dorso", 60, 45, p -> {
            aim(p, 5, 0.5, 0.5, 7);
            pose(dragon(p, PDEntities.BACTERIA_DRAGON.get(), 1, 0.5, 8, 40, null), 100F);
        });
        shot("bacteria_noite", 60, 42, p -> {
            run(p, "time set 18000");
            aim(p, 1.5, 0.5, 1.2, 8);
            pose(dragon(p, PDEntities.BACTERIA_DRAGON.get(), 2, 3.5, 9, 40, null), 150F);
            pose(dragon(p, PDEntities.BACTERIA_DRAGON.get(), 3, -3.5, 9, 40, null), 210F);
        });
        // dragão de veneno: veias de peçonha, musgo nas asas e cogumelos
        shot("veneno_perto", 60, 40, p -> {
            run(p, "time set 6000");
            aim(p, 1.5, 0.5, 1.2, 8);
            pose(dragon(p, PDEntities.POISON_DRAGON.get(), 0, 0.5, 8, 40, null), 140F);
        });
        shot("veneno_dorso", 60, 45, p -> {
            aim(p, 5, 0.5, 0.5, 7);
            pose(dragon(p, PDEntities.POISON_DRAGON.get(), 2, 0.5, 8, 40, null), 100F);
        });
        shot("veneno_noite", 60, 42, p -> {
            run(p, "time set 18000");
            aim(p, 1.5, 0.5, 1.2, 8);
            pose(dragon(p, PDEntities.POISON_DRAGON.get(), 1, 3.5, 9, 40, null), 150F);
            pose(dragon(p, PDEntities.POISON_DRAGON.get(), 3, -3.5, 9, 40, null), 210F);
        });
        step("bacteria_sopro", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            look(p, 0F, 2F);
            // de lado, com o jato cruzando a foto
            pose(dragon(p, PDEntities.BACTERIA_DRAGON.get(), 0, -11.5, 17, 70, null), -90F);
        }, p -> {
            for (EntityBacteriaDragon d : p.serverLevel().getEntitiesOfClass(EntityBacteriaDragon.class, p.getBoundingBox().inflate(40))) {
                d.setBreathingFire(true);
                d.stimulateFire(p.getX() + 14, Y, p.getZ() + 17, 1);
            }
        }, NONE_C);
        step("bacteria_ovos", null, false, 30, p -> {
            clear(p);
            look(p, 0F, 38F);
            for (BacteriaVariant v : BacteriaVariant.values()) {
                EntityBacteriaDragonEgg egg = PDEntities.BACTERIA_DRAGON_EGG.get().create(p.serverLevel());
                egg.setVariant(v);
                egg.moveTo(-3.5 + v.ordinal() * 2.5, Y, 4.5, 0F, 0F);
                p.serverLevel().addFreshEntity(egg);
            }
        }, NONE, NONE_C);
        for (BacteriaVariant v : BacteriaVariant.values()) {
            step("bacteria_armadura_" + v.id(), CameraType.THIRD_PERSON_FRONT, false, 25, p -> {
                clear(p);
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(v).get()));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(v).get()));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(v).get()));
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(v).get()));
                p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(PDItems.DRAGONBONE_SWORD_BACTERIA.get()));
                look(p, 180F, 10F);
            }, NONE, NONE_C);
        }
        // a caverna dele, gerada num bloco maciço de pedra longe da origem e vista por dentro
        step("bacteria_caverna_ida", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            camera = null;
            // longe das cavernas das rodadas anteriores: os ninhos guardam distância entre si
            nest = new BlockPos(8000 + (int) (System.currentTimeMillis() / 1000 % 20000) * 48, 0, 6000);
            p.teleportTo(p.serverLevel(), nest.getX() + 0.5, nest.getY(), nest.getZ(), 0F, 0F);
        }, NONE, NONE_C);
        step("bacteria_caverna", CameraType.FIRST_PERSON, false, 100, p -> {
            int old = PDConfig.BACTERIA_CAVE_CHANCE.get();
            PDConfig.BACTERIA_CAVE_CHANCE.set(1);
            for (int y = nest.getY() - 42; y < nest.getY() + 48; y += 6) {
                run(p, "fill " + (nest.getX() - 34) + " " + y + " " + (nest.getZ() - 34) + " " + (nest.getX() + 34) + " " + (y + 5) + " "
                        + (nest.getZ() + 34) + " minecraft:stone");
            }
            run(p, "place feature poisondragons:bacteria_dragon_cave " + nest.getX() + " " + nest.getY() + " " + nest.getZ());
            PDConfig.BACTERIA_CAVE_CHANCE.set(old);
            List<EntityBacteriaDragon> found = p.serverLevel().getEntitiesOfClass(EntityBacteriaDragon.class, p.getBoundingBox().inflate(80));
            System.out.println("VITRINE caverna bacteria: " + found.size() + " dragoes, " + count(p, nest, PDBlocks.COAL_PILE.get()) + " pilhas e "
                    + count(p, nest, net.minecraft.world.level.block.Blocks.CHEST) + " baus, em " + nest);
            run(p, "effect give @s minecraft:night_vision 60 0 true");
            if (!found.isEmpty()) {
                found.get(0).setNoAi(true);
                nest = found.get(0).blockPosition();
            }
        }, p -> p.teleportTo(p.serverLevel(), nest.getX() - 6.5, nest.getY() + 4, nest.getZ() - 9.5, -35F, 12F), NONE_C);
        step("bacteria_fim", null, false, 2, p -> run(p, "effect clear @s"), NONE, NONE_C);
        step("ghost_variantes", CameraType.FIRST_PERSON, false, 80, p -> {
            clear(p);
            run(p, "time set 6000");
            look(p, 0F, 5F);
            for (GhostVariant v : GhostVariant.values()) {
                pose(dragon(p, PDEntities.GHOST_DRAGON.get(), v.ordinal(), -10.5 + v.ordinal() * 7, 18, 40, null), 160F);
            }
        }, NONE, NONE_C);
        step("ghost_sopro", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            look(p, 0F, 2F);
            // de lado, com o jato cruzando a foto
            pose(dragon(p, PDEntities.GHOST_DRAGON.get(), 0, -11.5, 17, 70, null), -90F);
        }, p -> {
            for (EntityGhostDragon d : p.serverLevel().getEntitiesOfClass(EntityGhostDragon.class, p.getBoundingBox().inflate(40))) {
                d.setBreathingFire(true);
                d.stimulateFire(p.getX() + 14, Y, p.getZ() + 17, 1);
            }
        }, NONE_C);
        shot("ghost_perto", 60, 40, p -> {
            clear(p);
            aim(p, 1.5, 0.5, 1.2, 8);
            pose(dragon(p, PDEntities.GHOST_DRAGON.get(), 0, 0.5, 8, 40, null), 140F);
        });
        shot("ghost_dorso", 60, 45, p -> {
            aim(p, 5, 0.5, 0.5, 7);
            pose(dragon(p, PDEntities.GHOST_DRAGON.get(), 2, 0.5, 8, 40, null), 100F);
        });
        shot("ghost_noite", 60, 42, p -> {
            run(p, "time set 18000");
            aim(p, 1.5, 0.5, 1.2, 8);
            pose(dragon(p, PDEntities.GHOST_DRAGON.get(), 1, 3.5, 9, 40, null), 150F);
            pose(dragon(p, PDEntities.GHOST_DRAGON.get(), 3, -3.5, 9, 40, null), 210F);
        });
        step("ghost_ovos", null, false, 30, p -> {
            clear(p);
            look(p, 0F, 38F);
            for (GhostVariant v : GhostVariant.values()) {
                EntityGhostDragonEgg egg = PDEntities.GHOST_DRAGON_EGG.get().create(p.serverLevel());
                egg.setVariant(v);
                egg.moveTo(-3.5 + v.ordinal() * 2.5, Y, 4.5, 0F, 0F);
                p.serverLevel().addFreshEntity(egg);
            }
        }, NONE, NONE_C);
        for (GhostVariant v : GhostVariant.values()) {
            step("ghost_armadura_" + v.id(), CameraType.THIRD_PERSON_FRONT, false, 25, p -> {
                clear(p);
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(v).get()));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(v).get()));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(v).get()));
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(v).get()));
                p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(PDItems.DRAGONBONE_SWORD_GHOST.get()));
                look(p, 180F, 10F);
            }, NONE, NONE_C);
        }
        // a caverna dele, gerada num bloco maciço de pedra longe da origem e vista por dentro
        step("ghost_caverna_ida", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            camera = null;
            // longe das cavernas das rodadas anteriores: os ninhos guardam distância entre si
            nest = new BlockPos(8000 + (int) (System.currentTimeMillis() / 1000 % 20000) * 48, 0, 6000);
            p.teleportTo(p.serverLevel(), nest.getX() + 0.5, nest.getY(), nest.getZ(), 0F, 0F);
        }, NONE, NONE_C);
        step("ghost_caverna", CameraType.FIRST_PERSON, false, 100, p -> {
            int old = PDConfig.GHOST_CAVE_CHANCE.get();
            PDConfig.GHOST_CAVE_CHANCE.set(1);
            for (int y = nest.getY() - 42; y < nest.getY() + 48; y += 6) {
                run(p, "fill " + (nest.getX() - 34) + " " + y + " " + (nest.getZ() - 34) + " " + (nest.getX() + 34) + " " + (y + 5) + " "
                        + (nest.getZ() + 34) + " minecraft:stone");
            }
            run(p, "place feature poisondragons:ghost_dragon_cave " + nest.getX() + " " + nest.getY() + " " + nest.getZ());
            PDConfig.GHOST_CAVE_CHANCE.set(old);
            List<EntityGhostDragon> found = p.serverLevel().getEntitiesOfClass(EntityGhostDragon.class, p.getBoundingBox().inflate(80));
            System.out.println("VITRINE caverna ghost: " + found.size() + " dragoes, " + count(p, nest, PDBlocks.ECTOPLASM_PILE.get()) + " pilhas e "
                    + count(p, nest, net.minecraft.world.level.block.Blocks.CHEST) + " baus, em " + nest);
            run(p, "effect give @s minecraft:night_vision 60 0 true");
            if (!found.isEmpty()) {
                found.get(0).setNoAi(true);
                nest = found.get(0).blockPosition();
            }
        }, p -> p.teleportTo(p.serverLevel(), nest.getX() - 6.5, nest.getY() + 4, nest.getZ() - 9.5, -35F, 12F), NONE_C);
        step("ghost_fim", null, false, 2, p -> run(p, "effect clear @s"), NONE, NONE_C);
        // ---- formas transcendidas: corpo inteiro, rosto, sopro e ataque carregado
        for (Ascension form : Ascension.values()) {
            shot("forma_" + form.id, 70, 44, p -> {
                aim(p, 9, 0.5, 4.5, 34);
                pose(ascended(p, form, 0.5, 36, 125), 128F);
            });
        }
        // as quatro colorações de cada forma, da variante 0 à 3
        for (Ascension form : Ascension.values()) {
            shot("cores_" + form.id, 75, 50, p -> {
                aim(p, 9, 0.5, 3.5, 25);
                for (int v = 0; v < 4; v++) {
                    DragonGenome g = com.glitchcat.poisondragons.genetics.WildGenomes.create(form.type, v, net.minecraft.util.RandomSource.create(77 + v));
                    g.ascendedVariant = g.shownVariant(v);
                    if (g.ascendedVariant != v) {
                        System.out.println("VITRINE cor trocada: " + form + " " + v + " virou " + g.ascendedVariant);
                    }
                    g.ascendedAt = 1L;
                    g.expressed = true;
                    g.invalidate();
                    pose(dragon(p, ascendedType(form), v, 14 - v * 9, 25, 52, g), 150F);
                }
            });
        }
        // ---- ilustrações do bestiário: as quatro cores de cada espécie e as dez formas, de perfil, no preto e no branco
        for (int group = 0; group < 10; group++) {
            int k = group;
            String name = "livro_" + (k < 7 ? ModDragon.values()[k].id : "formas" + (k - 7));
            shot(name, 70, 60, p -> {
                aim(p, 6, 0.5, 3, 30);
                for (int i = 0; i < 4; i++) {
                    EntityDragonBase d;
                    if (k < 7) {
                        Ascension form = Ascension.values()[k + 3];
                        d = dragon(p, ascendedType(form), i, -18 + i * 12, 34, 60, null);
                    } else if ((k - 7) * 4 + i < Ascension.values().length) {
                        Ascension form = Ascension.values()[(k - 7) * 4 + i];
                        DragonGenome g = com.glitchcat.poisondragons.genetics.WildGenomes.create(form.type, 0, net.minecraft.util.RandomSource.create(77));
                        g.ascendedVariant = 0;
                        g.ascendedAt = 1L;
                        g.expressed = true;
                        g.invalidate();
                        d = dragon(p, ascendedType(form), 0, -18 + i * 12, 34, 60, g);
                    } else {
                        continue;
                    }
                    hover(d, 0F);
                }
            });
            step(name + "_preto", null, false, 6, NONE, NONE, () -> Minecraft.getInstance().setScreen(new BookPortraits(false, 2, 2)));
            step(name + "_white", null, false, 6, NONE, NONE, () -> Minecraft.getInstance().setScreen(new BookPortraits(true, 2, 2)));
            step(name + "_volta", null, false, 2, NONE, NONE, () -> Minecraft.getInstance().setScreen(null));
        }
        // ---- o bestiário do Ice and Fire com os capítulos do mod: índice e todas as páginas
        for (String lang : new String[]{"en_us", "pt_br"}) {
            for (int i = 2; i < 5; i++) {
                int page = i;
                step("bestiario_" + lang + "_indice_" + i, null, false, 5, NONE, NONE, () -> BookPages.open(null, page, lang));
            }
            for (com.glitchcat.poisondragons.registry.PDBestiary chapter : com.glitchcat.poisondragons.registry.PDBestiary.values()) {
                for (int i = 0; i <= chapter.lastPage; i++) {
                    int page = i;
                    step("bestiario_" + lang + "_" + chapter.name().toLowerCase(Locale.ROOT) + "_" + i, null, false, 5, NONE, NONE,
                            () -> BookPages.open(chapter, page, lang));
                }
            }
            step("bestiario_" + lang + "_volta", null, false, 2, NONE, NONE, BookPages::close);
        }
        shot("vazio_costas", 70, 50, p -> {
            aim(p, 7, 0.5, 2.5, 18);
            pose(ascended(p, Ascension.VOID, 0.5, 20, 60), 40F);
        });
        shot("vazio_voo", 70, 55, p -> {
            aim(p, 5, 0.5, 6, 26);
            hover(ascended(p, Ascension.VOID, 0.5, 28, 70), 150F);
        });
        shot("vazio_sombras", 40, 50, p -> {
            aim(p, 2, 0.5, 1.6, 6);
            EntityDragonBase d = ascended(p, Ascension.VOID, 0.5, 16, 40);
            pose(d, 150F);
            for (int i = 0; i < 3; i++) {
                com.glitchcat.poisondragons.transcend.EntityVoidShade v = com.glitchcat.poisondragons.transcend.EntityVoidShade.rise(d,
                        new Vec3(p.getX() + 2.6 - i * 2.4, Y + 0.3, p.getZ() + 6 + (i % 2)), 0.8F + 0.45F * i);
                if (v != null) {
                    v.setNoAi(true);
                    v.setYRot(180F);
                    v.yRotO = 180F;
                }
            }
        });
        shot("vazio_copia", 40, 50, p -> {
            aim(p, 2, 0.5, 1.2, 4);
            EntityDragonBase d = ascended(p, Ascension.VOID, 0.5, 18, 40);
            pose(d, 150F);
            for (int i = 0; i < 4; i++) {
                // quatro jogadores inventados: cada identidade tem uma skin padrão diferente (braços finos e largos)
                net.minecraftforge.common.util.FakePlayer dead = net.minecraftforge.common.util.FakePlayerFactory.get(p.serverLevel(),
                        new com.mojang.authlib.GameProfile(new java.util.UUID(11L * i + 3, 7L * i), "Dev" + i));
                dead.moveTo(p.getX() + 2.6 - i * 1.5, Y, p.getZ() + 4 + (i % 2) * 0.5, 180F, 0F);
                com.glitchcat.poisondragons.transcend.EntityVoidShade v = com.glitchcat.poisondragons.transcend.EntityVoidShade.riseFrom(d, dead);
                if (v != null) {
                    v.setNoAi(true);
                }
            }
        });
        shot("tornado_cauda", 70, 55, p -> {
            aim(p, 6, 0.5, 2.5, 20);
            pose(ascended(p, Ascension.TORNADO, 2, 22, 70), 40F);
        });
        shot("tornado_voo", 70, 55, p -> {
            aim(p, 5, 0.5, 6, 26);
            hover(ascended(p, Ascension.TORNADO, 0.5, 28, 70), 140F);
        });
        for (Ascension form : Ascension.values()) {
            shot("rosto_" + form.id, 70, 34, p -> {
                aim(p, 2.2, 0.5, 1.9, 6);
                pose(ascended(p, form, 3.4, 9.5, 45), 140F);
            });
        }
        for (Ascension form : Ascension.values()) {
            step("sopro_" + form.id, null, false, 80, p -> {
                clear(p);
                aim(p, 5, 0.5, 2.5, 18);
                pose(ascended(p, form, -11.5, 18, 70), -90F);
            }, p -> {
                holdPose(p);
                holdCamera(p);
                for (EntityDragonBase d : p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(40))) {
                    d.setBreathingFire(true);
                    d.stimulateFire(p.getX() + 13, Y, p.getZ() + 17.5, 1);
                }
            }, () -> zoom(62));
            int[] shotAt = {0};
            // a carga já no ponto em que mostra o que tem de próprio
            int wait = switch (form) {
                case STORM, TORNADO, VOID -> 40;
                case ETHER, ABYSSAL -> 22;
                case HOLLOW -> 4;
                case PERMAFROST -> 16;
                default -> 6;
            };
            step("carga_" + form.id, null, false, 80, p -> {
                clear(p);
                aim(p, 5, 0.5, 2.5, 18);
                pose(ascended(p, form, -11.5, 18, 70), -90F);
                shotAt[0] = 0;
            }, p -> {
                holdPose(p);
                holdCamera(p);
                if (++shotAt[0] == 78 - wait) {
                    for (EntityDragonBase d : p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(40))) {
                        Vec3 from = d.getHeadPosition();
                        AscendedBreath.charge(form, d, from, new Vec3(d.getX() + 21, Y + 0.6, d.getZ()).subtract(from).normalize());
                    }
                }
            }, () -> zoom(62));
        }
        // ---- bancada genética, pilhas novas, blocos que o sopro deixa, botão Transcender e a ficha da forma
        step("transc_blocos", null, false, 30, p -> {
            clear(p);
            aim(p, 2, 0.5, 0.2, 5);
            ServerLevel level = p.serverLevel();
            for (int i = 0; i < 8; i++) {
                level.setBlock(new BlockPos(-4 + i, Y, 7), PDBlocks.COAL_PILE.get().defaultBlockState().setValue(BlockGoldPile.LAYERS, i + 1), 3);
                level.setBlock(new BlockPos(-4 + i, Y, 5), PDBlocks.ECTOPLASM_PILE.get().defaultBlockState().setValue(BlockGoldPile.LAYERS, i + 1), 3);
                level.setBlock(new BlockPos(-4 + i, Y, 9), PDBlocks.PRISMARINE_PILE.get().defaultBlockState().setValue(BlockGoldPile.LAYERS, i + 1), 3);
                level.setBlock(new BlockPos(-4 + i, Y, 11), PDBlocks.IRON_PILE.get().defaultBlockState().setValue(BlockGoldPile.LAYERS, i + 1), 3);
            }
            level.setBlock(new BlockPos(2, Y, 3), PDBlocks.ETHER_CRYSTAL.get().defaultBlockState(), 3);
            level.setBlock(new BlockPos(1, Y, 3), PDBlocks.ETHER_CRYSTAL.get().defaultBlockState(), 3);
            level.setBlock(new BlockPos(-1, Y, 3), PDBlocks.OIL_SLICK.get().defaultBlockState(), 3);
            level.setBlock(new BlockPos(-2, Y, 3), PDBlocks.OIL_SLICK.get().defaultBlockState(), 3);
        }, Showcase::holdCamera, () -> zoom(60));
        step("transc_bancada", null, false, 30, p -> {
            clear(p);
            aim(p, 0.8, 0.5, 0.6, 3);
            net.minecraft.core.Direction[] facing = {net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.SOUTH};
            for (int i = 0; i < 3; i++) {
                p.serverLevel().setBlock(new BlockPos(2 - i * 2, Y, 3), PDBlocks.GENE_BENCH.get().defaultBlockState()
                        .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, facing[i]), 3);
            }
        }, Showcase::holdCamera, () -> zoom(60));
        step("transc_tela", null, true, 25, p -> bench(p, 1), NONE, NONE_C);
        step("transc_tela_risco", null, true, 25, p -> bench(p, 5), NONE, NONE_C);
        step("transc_tela_vazia", null, true, 25, p -> bench(p, -1), NONE, NONE_C);
        step("transc_dragao", null, true, 60, p -> {
            closeScreen();
            clear(p);
            EntityDragonBase d = dragon(p, PDEntities.BACTERIA_DRAGON.get(), 0, 0.5, 7, 700, bred("bacteria", 0, 1, 31));
            d.setCustomName(Component.literal("Rosa"));
            d.tame(p);
            d.getPersistentData().putInt("PoisonDragonsTranscendTries", 100);
        }, NONE, NONE_C);
        step("transc_botao", null, true, 25, p -> p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(60)).stream()
                .findFirst().ifPresent(d -> d.openInventory(p)), NONE, NONE_C);
        step("transc_falhou", null, true, 25, NONE, NONE, () -> {
            for (var w : Minecraft.getInstance().screen == null ? List.<net.minecraft.client.gui.components.events.GuiEventListener>of()
                    : Minecraft.getInstance().screen.children()) {
                if (w instanceof net.minecraft.client.gui.components.Button b && b.active && b.visible) {
                    b.onPress();
                    // com o foco do teclado, a dica com a chance de agora aparece sem o mouse
                    Minecraft.getInstance().setLastInputType(net.minecraft.client.InputType.KEYBOARD_TAB);
                    Minecraft.getInstance().screen.setFocused(b);
                    return;
                }
            }
        });
        step("transc_dragao7", null, true, 60, p -> {
            closeScreen();
            clear(p);
            EntityDragonBase d = ascended(p, Ascension.DECAY, 0.5, 7, 1010);
            d.setCustomName(Component.literal("Absinto"));
            d.tame(p);
        }, NONE, NONE_C);
        step("transc_botao7", null, true, 25, p -> p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(60)).stream()
                .findFirst().ifPresent(d -> d.openInventory(p)), NONE, NONE_C);
        step("transc_dna", null, true, 25, NONE, NONE, () -> {
            Minecraft.getInstance().setScreen(null);
            openDna(0);
        });
        step("transc_fim", null, false, 2, NONE, NONE, Showcase::closeScreen);
        // ---- colares, comidas lendárias e Liga da Transcendência
        step("colar_dragoes", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            look(p, 0F, 14F);
            EntityType<?>[] types = {com.github.alexthe666.iceandfire.entity.IafEntityRegistry.FIRE_DRAGON.get(), PDEntities.WATER_DRAGON.get(),
                    PDEntities.BACTERIA_DRAGON.get(), PDEntities.GHOST_DRAGON.get()};
            net.minecraft.world.item.Item[] collars = {PDItems.COLLAR_BELL.get(), PDItems.COLLAR_PENDANT.get(), PDItems.COLLAR_TOTEM.get(),
                    PDItems.COLLAR_BULWARK.get()};
            int[] colors = {0xB02E26, 0xF9FFFE, 0x1D1D21, 0x3C44AA};
            for (int i = 0; i < types.length; i++) {
                EntityDragonBase d = pose(dragon(p, types[i], 0, -13.5 + i * 9, 24, 45, null), 180F);
                com.glitchcat.poisondragons.collar.DragonCollar.set(d, collar(collars[i], colors[i], "sapphire"));
            }
        }, NONE, NONE_C);
        step("colar_perto", CameraType.FIRST_PERSON, false, 50, p -> {
            clear(p);
            look(p, 0F, 18F);
            EntityDragonBase a = pose(dragon(p, PDEntities.WATER_DRAGON.get(), 1, 0.5, 13, 45, null), 270F);
            com.glitchcat.poisondragons.collar.DragonCollar.set(a, collar(PDItems.COLLAR_PENDANT.get(), 0x8932B8, "emerald"));
        }, NONE, NONE_C);
        step("colar_lado", CameraType.FIRST_PERSON, false, 50, p -> {
            clear(p);
            look(p, 0F, 18F);
            EntityDragonBase b = pose(dragon(p, PDEntities.POISON_DRAGON.get(), 0, 0.5, 13, 45, null), 90F);
            com.glitchcat.poisondragons.collar.DragonCollar.set(b, collar(PDItems.COLLAR_BELL.get(), 0xB02E26, null));
        }, NONE, NONE_C);
        step("colar_frente", CameraType.FIRST_PERSON, false, 50, p -> {
            clear(p);
            look(p, 0F, 18F);
            EntityDragonBase a = pose(dragon(p, com.github.alexthe666.iceandfire.entity.IafEntityRegistry.ICE_DRAGON.get(), 0, -5, 17, 60, null), 180F);
            com.glitchcat.poisondragons.collar.DragonCollar.set(a, collar(PDItems.COLLAR_TOTEM.get(), 0x3C44AA, null));
            EntityDragonBase b = pose(dragon(p, PDEntities.BACTERIA_DRAGON.get(), 0, 5, 17, 60, null), 180F);
            com.glitchcat.poisondragons.collar.DragonCollar.set(b, collar(PDItems.COLLAR_VITALITY.get(), 0xF9FFFE, null));
        }, NONE, NONE_C);
        step("colar_tela_dragao", null, true, 40, p -> {
            clear(p);
            EntityDragonBase d = dragon(p, PDEntities.GHOST_DRAGON.get(), 0, 0.5, 7, 60, null);
            d.setCustomName(Component.literal("Sino"));
            d.tame(p);
        }, NONE, NONE_C);
        step("colar_tela_vazia", null, true, 25, p -> p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(60)).stream()
                .findFirst().ifPresent(d -> d.openInventory(p)), NONE, NONE_C);
        step("colar_tela", null, true, 25, p -> p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(60)).stream()
                .findFirst().ifPresent(d -> com.glitchcat.poisondragons.collar.DragonCollar.set(d, collar(PDItems.COLLAR_WIND.get(), 0x3AB3DA, null))),
                NONE, NONE_C);
        step("colar_itens", null, false, 10, p -> {
            closeScreenServer(p);
            clear(p);
            p.getInventory().clearContent();
            java.util.List<ItemStack> all = new java.util.ArrayList<>(java.util.List.of(new ItemStack(PDItems.MUTAGENIC_MEAL.get()),
                    new ItemStack(PDItems.CHIMERA_STEW.get()), new ItemStack(PDItems.HYDRA_FEAST.get())));
            net.minecraft.world.item.Item[] kinds = {PDItems.COLLAR.get(), PDItems.COLLAR_BELL.get(), PDItems.COLLAR_PENDANT.get(), PDItems.COLLAR_TOTEM.get(),
                    PDItems.COLLAR_BULWARK.get(), PDItems.COLLAR_FURY.get(), PDItems.COLLAR_VITALITY.get(), PDItems.COLLAR_WIND.get()};
            int[] colors = {com.glitchcat.poisondragons.collar.ItemDragonCollar.LEATHER, 0xB02E26, 0x3C44AA, 0xF9D849, 0x474F52, 0x1D1D21, 0xF38BAA, 0x3AB3DA};
            for (int i = 0; i < kinds.length; i++) {
                all.add(collar(kinds[i], colors[i], "amethyst"));
            }
            for (String part : new String[]{"blend", "ingot", "sword"}) {
                for (Ascension form : Ascension.values()) {
                    var a = PDItems.alloy(form);
                    all.add(new ItemStack(part.equals("blend") ? a.blend().get() : part.equals("ingot") ? a.ingot().get() : a.sword().get()));
                }
            }
            for (int i = 0; i < all.size() && i < 36; i++) {
                p.getInventory().setItem(i < 27 ? i + 9 : i - 27, all.get(i));
            }
        }, NONE, NONE_C);
        step("colar_itens_tela", null, true, 25, NONE, NONE,
                () -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
        step("colar_itens_fim", null, false, 2, p -> p.getInventory().clearContent(), NONE, Showcase::closeScreen);
        for (Ascension form : Ascension.values()) {
            step("liga_" + form.id, CameraType.THIRD_PERSON_FRONT, false, 25, p -> {
                clear(p);
                var a = PDItems.alloy(form);
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(a.helmet().get()));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(a.chestplate().get()));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(a.leggings().get()));
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack(a.boots().get()));
                p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(a.sword().get()));
                p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(a.pickaxe().get()));
                look(p, 180F, 10F);
            }, NONE, NONE_C);
        }
        step("liga_fim", null, false, 2, p -> {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                p.setItemSlot(slot, ItemStack.EMPTY);
            }
        }, NONE, NONE_C);
        // ---- equipamentos: rastros das espadas, brilho do aço, pulsar da Liga e acabamentos
        String[] swords = {"iceandfire:dragonbone_sword_fire", "iceandfire:dragonbone_sword_ice", "iceandfire:dragonbone_sword_lightning", "poisondragons:dragonbone_sword_poison",
                "poisondragons:dragonbone_sword_sculk", "poisondragons:dragonbone_sword_water", "poisondragons:dragonbone_sword_bacteria", "poisondragons:dragonbone_sword_ghost",
                "poisondragons:dragonbone_sword_wind", "poisondragons:dragonbone_sword_end", "poisondragons:transcendence_alloy_void_sword", "poisondragons:transcendence_alloy_magma_sword"};
        for (String id : swords) {
            for (CameraType cam : new CameraType[]{CameraType.THIRD_PERSON_FRONT, CameraType.FIRST_PERSON}) {
                if (cam == CameraType.FIRST_PERSON && !id.endsWith("water") && !id.endsWith("fire")) {
                    continue;
                }
                step("golpe_" + id.substring(id.indexOf(':') + 1) + (cam == CameraType.FIRST_PERSON ? "_1p" : ""), cam, false, 24, p -> {
                    clear(p);
                    for (EquipmentSlot slot : EquipmentSlot.values()) {
                        p.setItemSlot(slot, ItemStack.EMPTY);
                    }
                    p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation(id))));
                    look(p, 180F, 5F);
                }, NONE, NONE_C);
            }
        }
        step("trim_aco", CameraType.THIRD_PERSON_FRONT, false, 25, p -> trimmed(p, "poisondragons:dragonsteel_wind_", "minecraft:gold"), NONE, NONE_C);
        step("trim_escamas", CameraType.THIRD_PERSON_FRONT, false, 25, p -> trimmed(p, "poisondragons:armor_jade_", "minecraft:redstone"), NONE, NONE_C);
        step("trim_liga", CameraType.THIRD_PERSON_FRONT, false, 25, p -> trimmed(p, "poisondragons:transcendence_alloy_void_", "minecraft:diamond"), NONE, NONE_C);
        if (net.minecraftforge.fml.ModList.get().isLoaded("additionaltrims")) {
            step("trim_blaze", CameraType.THIRD_PERSON_FRONT, false, 25, p -> trimmed(p, "poisondragons:dragonsteel_wind_", "additionaltrims:blaze"), NONE, NONE_C);
        }
        for (String moment : new String[]{"parado", "golpe"}) {
            step((moment.equals("golpe") ? "golpe_" : "") + "montado", CameraType.THIRD_PERSON_FRONT, false, 40, p -> {
                clear(p);
                EntityDragonBase d = ascended(p, Ascension.VOID, 0, 0, 60);
                d.setTame(true);
                d.setOwnerUUID(p.getUUID());
                d.setNoAi(true);
                p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(gear("dragonbone_sword_end")));
                p.startRiding(d, true);
            }, NONE, NONE_C);
        }
        step("montado_fim", null, false, 2, p -> p.stopRiding(), NONE, NONE_C);
        // as espadas vivas: todas no inventário, em quatro momentos, e na mão
        step("espadas", null, false, 10, p -> {
            clear(p);
            p.getInventory().clearContent();
            int i = 9;
            for (String s : new String[]{"dragonbone_sword_%", "dragonsteel_%_sword"}) {
                for (String e : new String[]{"fire", "ice", "lightning", "poison", "sculk", "water", "bacteria", "ghost", "wind", "end"}) {
                    boolean theirs = e.equals("fire") || e.equals("ice") || e.equals("lightning");
                    p.getInventory().setItem(i++, new ItemStack(theirs
                            ? net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("iceandfire", s.replace("%", e))) : gear(s.replace("%", e))));
                }
            }
            i = 0;
            for (Ascension f : Ascension.values()) {
                p.getInventory().setItem(i == 9 ? 29 : i, new ItemStack(gear("transcendence_alloy_" + f.id + "_sword")));
                i++;
            }
        }, NONE, NONE_C);
        for (int k = 0; k < 3; k++) {
            step("espadas_tela" + k, null, true, 17, NONE, NONE, () -> {
                if (!(Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen)) {
                    Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player));
                }
            });
        }
        step("espadas_fecha", null, false, 2, p -> p.getInventory().clearContent(), NONE, Showcase::closeScreen);
        for (String s : new String[]{"iceandfire:dragonbone_sword_fire", "iceandfire:dragonsteel_lightning_sword", "poisondragons:dragonbone_sword_water",
                "poisondragons:dragonsteel_ghost_sword", "poisondragons:transcendence_alloy_void_sword", "poisondragons:transcendence_alloy_tornado_sword"}) {
            for (CameraType view : new CameraType[]{CameraType.FIRST_PERSON, CameraType.THIRD_PERSON_FRONT}) {
                step("espadas_mao_" + s.substring(s.lastIndexOf(':') + 1) + (view == CameraType.FIRST_PERSON ? "_1" : "_3"), view, true, 25, p -> {
                    clear(p);
                    look(p, 0F, 5F);
                    p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(s))));
                }, NONE, NONE_C);
            }
        }
        step("gear_itens", null, false, 10, p -> {
            clear(p);
            p.getInventory().clearContent();
            int i = 9;
            for (String s : new String[]{"dragonbone_sword_", "dragonsteel_%_sword", "dragonsteel_%_pickaxe"}) {
                for (String e : new String[]{"poison", "sculk", "water", "bacteria", "ghost", "wind", "end"}) {
                    p.getInventory().setItem(i++, new ItemStack(gear(s.contains("%") ? s.replace("%", e) : s + e)));
                }
                i += 2;
            }
            i = 0;
            for (String piece : new String[]{"helmet", "chestplate", "leggings", "boots"}) {
                p.getInventory().setItem(i++, trim(p, new ItemStack(gear("dragonsteel_wind_" + piece)), "minecraft:gold"));
                p.getInventory().setItem(i++, trim(p, new ItemStack(gear("dragonsteel_wind_" + piece)),
                        net.minecraftforge.fml.ModList.get().isLoaded("additionaltrims") ? "additionaltrims:blaze" : "minecraft:diamond"));
            }
        }, NONE, NONE_C);
        step("gear_itens_tela", null, true, 25, NONE, NONE,
                () -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
        step("gear_itens_fim", null, false, 2, p -> p.getInventory().clearContent(), NONE, Showcase::closeScreen);
        // ---- o corte de faces miúdas tira alguma coisa da imagem? O jogo pausa e a mesma cena é fotografada com e sem ele
        for (int far : new int[]{0, 1}) {
            step("qualidade" + far + "_monta", null, false, 60, p -> {
                clear(p);
                aim(p, 4, 0.5, 2.5, 16 + far * 18);
                double z = 14 + far * 22;
                pose(dragon(p, PDEntities.GHOST_DRAGON.get(), 1, -7 - far * 3, z, 60, bred("ghost", 1, 2, 5)), 150F);
                pose(dragon(p, PDEntities.BACTERIA_DRAGON.get(), 0, 0.5, z + 2, 60, bred("bacteria", 0, 1, 7)), 130F);
                pose(ascended(p, Ascension.PHYREXIAN, 8 + far * 3, z, 60), 120F);
            }, NONE, NONE_C);
            for (String way : new String[]{"com", "sem", "com2"}) {
                step("qualidade" + far + "_" + way, null, false, 40, NONE, NONE, () -> {
                    keepSmallFaces(way.equals("sem"));
                    if (!(Minecraft.getInstance().screen instanceof Frozen)) {
                        Minecraft.getInstance().setScreen(new Frozen());
                    }
                });
            }
            step("qualidade" + far + "_fim", null, false, 5, NONE, NONE, Showcase::closeScreen);
        }
        // ---- com shaders, a pose feita na placa de vídeo tem de dar a mesma imagem que a da CPU
        for (int part = 0; part < 2; part++) {
            int scene = part;
            step("igual" + part + "_monta", null, false, 60, p -> {
                clear(p);
                aim(p, 4, 0.5, 2.5, 15);
                if (scene == 0) {
                    pose(mutant(p, PoisonVariant.byIndex(1), -6, 13, 60, 41, g -> {
                        both(g.chrome);
                        g.heads[0] = g.heads[1] = 3;
                    }), 150F);
                    pose(mutant(p, PoisonVariant.byIndex(2), 1, 15, 60, 42, g -> {
                        g.bones[0] = g.bones[1] = BoneMaterial.DIAMOND;
                        both(g.metallicBones);
                        both(g.luminous);
                        g.wings[0] = g.wings[1] = 2;
                        g.covering[0] = g.covering[1] = Covering.FUR;
                    }), 140F);
                    pose(ascended(p, Ascension.VOID, 8, 14, 60), 120F);
                } else {
                    pose(dragon(p, PDEntities.GHOST_DRAGON.get(), 1, -7, 14, 60, bred("ghost", 1, 2, 5)), 150F);
                    pose(dragon(p, PDEntities.WIND_DRAGON.get(), 0, 0.5, 15, 60, bred("wind", 0, 1, 7)), 130F);
                    EntityDragonBase d = dragon(p, PDEntities.POISON_DRAGON.get(), 0, 8, 14, 60, bred("poison", 0, 1, 3));
                    pose(d, 120F);
                }
            }, NONE, NONE_C);
            for (String way : new String[]{"gpu", "cpu", "gpu2"}) {
                step("igual" + part + "_" + way, null, false, 40, NONE, NONE, () -> {
                    com.glitchcat.poisondragons.client.render.mutation.DragonSkinner.off = way.equals("cpu");
                    if (!(Minecraft.getInstance().screen instanceof Frozen)) {
                        Minecraft.getInstance().setScreen(new Frozen());
                    }
                });
            }
            step("igual" + part + "_fim", null, false, 5, NONE, NONE, Showcase::closeScreen);
        }
        step("wind_variantes", CameraType.FIRST_PERSON, false, 80, p -> {
            clear(p);
            run(p, "time set 6000");
            look(p, 0F, 5F);
            for (WindVariant v : WindVariant.values()) {
                pose(dragon(p, PDEntities.WIND_DRAGON.get(), v.ordinal(), -10.5 + v.ordinal() * 7, 18, 40, null), 160F);
            }
        }, NONE, NONE_C);
        step("wind_sopro", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            look(p, 0F, 2F);
            // de lado, com o jato cruzando a foto
            pose(dragon(p, PDEntities.WIND_DRAGON.get(), 0, -11.5, 17, 70, null), -90F);
        }, p -> {
            for (EntityWindDragon d : p.serverLevel().getEntitiesOfClass(EntityWindDragon.class, p.getBoundingBox().inflate(40))) {
                d.setBreathingFire(true);
                d.stimulateFire(p.getX() + 14, Y, p.getZ() + 17, 1);
            }
        }, NONE_C);
        shot("wind_perto", 60, 40, p -> {
            aim(p, 1.8, 0.5, 1.7, 8);
            pose(dragon(p, PDEntities.WIND_DRAGON.get(), 0, 1.5, 9.5, 40, null), 145F);
        });
        shot("wind_perfil", 60, 48, p -> {
            aim(p, 4, 0.5, 2.2, 18);
            pose(dragon(p, PDEntities.WIND_DRAGON.get(), 0, 0.5, 19, 60, null), 100F);
        });
        shot("wind_dorso", 60, 50, p -> {
            aim(p, 7, 0.5, 1.5, 12);
            pose(dragon(p, PDEntities.WIND_DRAGON.get(), 1, 0.5, 13, 45, null), 50F);
        });
        shot("wind_voo", 60, 55, p -> {
            aim(p, 5, 0.5, 5.5, 24);
            hover(dragon(p, PDEntities.WIND_DRAGON.get(), 2, 0.5, 25, 60, null), 150F);
        });
        shot("categoria_olhos", 60, 55, p -> {
            run(p, "time set 18000");
            aim(p, 1.4, 0.5, 1.6, 10);
            DragonRank[] ranks = {DragonRank.ALPHA, DragonRank.TAU, DragonRank.GAMMA, DragonRank.OMEGA};
            for (int i = 0; i < 4; i++) {
                pose(ranked(p, IafEntityRegistry.FIRE_DRAGON.get(), ranks[i], false, -6.2 + i * 4.5, 11.5, 35), 165F);
            }
        });
        shot("categoria_perto", 60, 34, p -> {
            aim(p, 2.0, 0.5, 1.9, 7);
            pose(ranked(p, IafEntityRegistry.FIRE_DRAGON.get(), DragonRank.OMEGA, false, 3, 10, 45), 140F);
        });
        for (DragonRank rank : new DragonRank[]{DragonRank.NONE, DragonRank.TAU, DragonRank.OMEGA}) {
            shot("categoria_corpo_" + rank.id, 60, 50, p -> {
                aim(p, 5, 0.5, 2.6, 22);
                pose(ranked(p, IafEntityRegistry.ICE_DRAGON.get(), rank, false, 0.5, 23, 60), 75F);
            });
        }
        shot("tita_voo", 60, 62, p -> {
            aim(p, 5, 0.5, 6, 30);
            hover(ranked(p, IafEntityRegistry.FIRE_DRAGON.get(), DragonRank.NONE, false, 13, 32, 60), 175F);
            hover(ranked(p, IafEntityRegistry.FIRE_DRAGON.get(), DragonRank.NONE, true, -12, 32, 60), 185F);
        });
        shot("tita_chao", 60, 50, p -> {
            aim(p, 5, 0.5, 2.6, 22);
            pose(ranked(p, IafEntityRegistry.FIRE_DRAGON.get(), DragonRank.OMEGA, true, 0.5, 23, 60), 130F);
        });
        step("wind_ovos", null, false, 30, p -> {
            clear(p);
            look(p, 0F, 38F);
            for (WindVariant v : WindVariant.values()) {
                EntityWindDragonEgg egg = PDEntities.WIND_DRAGON_EGG.get().create(p.serverLevel());
                egg.setVariant(v);
                egg.moveTo(-3.5 + v.ordinal() * 2.5, Y, 4.5, 0F, 0F);
                p.serverLevel().addFreshEntity(egg);
            }
        }, NONE, NONE_C);
        for (WindVariant v : WindVariant.values()) {
            step("wind_armadura_" + v.id(), CameraType.THIRD_PERSON_FRONT, false, 25, p -> {
                clear(p);
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(v).get()));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(v).get()));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(v).get()));
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(v).get()));
                p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(PDItems.DRAGONBONE_SWORD_WIND.get()));
                look(p, 180F, 10F);
            }, NONE, NONE_C);
        }
        // a caverna dele, gerada num bloco maciço de pedra longe da origem e vista por dentro
        step("wind_caverna_ida", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            camera = null;
            // longe das cavernas das rodadas anteriores: os ninhos guardam distância entre si
            nest = new BlockPos(8000 + (int) (System.currentTimeMillis() / 1000 % 20000) * 48, 0, 6000);
            p.teleportTo(p.serverLevel(), nest.getX() + 0.5, nest.getY(), nest.getZ(), 0F, 0F);
        }, NONE, NONE_C);
        step("wind_caverna", CameraType.FIRST_PERSON, false, 100, p -> {
            int old = PDConfig.WIND_CAVE_CHANCE.get();
            PDConfig.WIND_CAVE_CHANCE.set(1);
            for (int y = nest.getY() - 42; y < nest.getY() + 48; y += 6) {
                run(p, "fill " + (nest.getX() - 34) + " " + y + " " + (nest.getZ() - 34) + " " + (nest.getX() + 34) + " " + (y + 5) + " "
                        + (nest.getZ() + 34) + " minecraft:stone");
            }
            run(p, "place feature poisondragons:wind_dragon_cave " + nest.getX() + " " + nest.getY() + " " + nest.getZ());
            PDConfig.WIND_CAVE_CHANCE.set(old);
            List<EntityWindDragon> found = p.serverLevel().getEntitiesOfClass(EntityWindDragon.class, p.getBoundingBox().inflate(80));
            System.out.println("VITRINE caverna wind: " + found.size() + " dragões, em " + nest);
            run(p, "effect give @s minecraft:night_vision 60 0 true");
            if (!found.isEmpty()) {
                found.get(0).setNoAi(true);
                nest = found.get(0).blockPosition();
            }
        }, p -> p.teleportTo(p.serverLevel(), nest.getX() - 6.5, nest.getY() + 4, nest.getZ() - 9.5, -35F, 12F), NONE_C);
        step("wind_fim", null, false, 2, p -> run(p, "effect clear @s"), NONE, NONE_C);
        step("end_variantes", CameraType.FIRST_PERSON, false, 80, p -> {
            clear(p);
            run(p, "time set 6000");
            look(p, 0F, 5F);
            for (EndVariant v : EndVariant.values()) {
                pose(dragon(p, PDEntities.END_DRAGON.get(), v.ordinal(), -10.5 + v.ordinal() * 7, 18, 40, null), 160F);
            }
        }, NONE, NONE_C);
        step("end_sopro", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            look(p, 0F, 2F);
            // de lado, com o jato cruzando a foto
            pose(dragon(p, PDEntities.END_DRAGON.get(), 0, -11.5, 17, 70, null), -90F);
        }, p -> {
            for (EntityEndDragon d : p.serverLevel().getEntitiesOfClass(EntityEndDragon.class, p.getBoundingBox().inflate(40))) {
                d.setBreathingFire(true);
                d.stimulateFire(p.getX() + 14, Y, p.getZ() + 17, 1);
            }
        }, NONE_C);
        shot("end_perto", 60, 40, p -> {
            aim(p, 1.8, 0.5, 1.7, 8);
            pose(dragon(p, PDEntities.END_DRAGON.get(), 0, 1.5, 9.5, 40, null), 145F);
        });
        shot("end_peito", 60, 46, p -> {
            aim(p, 0.6, 4.5, 4.6, 15);
            hover(dragon(p, PDEntities.END_DRAGON.get(), 3, 0.5, 15, 60, null), 150F);
        });
        shot("end_perfil", 60, 48, p -> {
            aim(p, 4, 0.5, 2.2, 18);
            pose(dragon(p, PDEntities.END_DRAGON.get(), 0, 0.5, 19, 60, null), 100F);
        });
        shot("end_dorso", 60, 50, p -> {
            aim(p, 7, 0.5, 1.5, 12);
            pose(dragon(p, PDEntities.END_DRAGON.get(), 2, 0.5, 13, 45, null), 50F);
        });
        shot("end_voo", 60, 55, p -> {
            aim(p, 5, 0.5, 5.5, 24);
            hover(dragon(p, PDEntities.END_DRAGON.get(), 0, 0.5, 25, 60, null), 150F);
        });
        shot("end_noite", 60, 55, p -> {
            run(p, "time set 18000");
            aim(p, 5, 0.5, 5.5, 24);
            hover(dragon(p, PDEntities.END_DRAGON.get(), 1, 0.5, 25, 60, null), 175F);
        });
        // a bola estourada e a nuvem que fica
        step("end_nuvem", CameraType.FIRST_PERSON, false, 30, p -> {
            clear(p);
            run(p, "time set 6000");
            look(p, 0F, 14F);
            EntityDragonBase d = dragon(p, PDEntities.END_DRAGON.get(), 0, -9.5, 17, 70, null);
            pose(d, -90F);
            com.glitchcat.poisondragons.entity.EndBreathEffects.charge(p.serverLevel(), new Vec3(-2, Y + 3, 13), new Vec3(0.7, -0.35, 0).normalize(), d);
        }, NONE, NONE_C);
        // o amuleto na segunda mão: o contorno atravessa a parede
        step("amuleto_contorno", CameraType.FIRST_PERSON, true, 50, p -> {
            clear(p);
            run(p, "time set 6000");
            look(p, 0F, 2F);
            run(p, "fill -8 " + Y + " 9 8 " + (Y + 3) + " 9 minecraft:stone_bricks");
            pose(dragon(p, PDEntities.END_DRAGON.get(), 0, 0.5, 24, 110, null), 120F);
            p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(PDItems.WYRMSEEKER_AMULET.get()));
        }, NONE, NONE_C);
        step("amuleto_colar", CameraType.THIRD_PERSON_FRONT, false, 30, p -> {
            clear(p);
            run(p, "fill -8 " + Y + " 9 8 " + (Y + 3) + " 9 minecraft:air");
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                p.setItemSlot(slot, ItemStack.EMPTY);
            }
            look(p, 180F, 10F);
            top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p).ifPresent(c -> c.setEquippedCurio("necklace", 0, new ItemStack(PDItems.WYRMSEEKER_AMULET.get())));
        }, NONE, NONE_C);
        step("end_ovos", null, false, 30, p -> {
            clear(p);
            look(p, 0F, 38F);
            for (EndVariant v : EndVariant.values()) {
                EntityEndDragonEgg egg = PDEntities.END_DRAGON_EGG.get().create(p.serverLevel());
                egg.setVariant(v);
                egg.moveTo(-3.5 + v.ordinal() * 2.5, Y, 4.5, 0F, 0F);
                p.serverLevel().addFreshEntity(egg);
            }
        }, NONE, NONE_C);
        for (EndVariant v : EndVariant.values()) {
            step("end_armadura_" + v.id(), CameraType.THIRD_PERSON_FRONT, false, 25, p -> {
                clear(p);
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(v).get()));
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(v).get()));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(v).get()));
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(v).get()));
                p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(PDItems.DRAGONBONE_SWORD_END.get()));
                look(p, 180F, 10F);
            }, NONE, NONE_C);
        }
        // a caverna dele, gerada num bloco maciço de pedra longe da origem e vista por dentro
        step("end_caverna_ida", CameraType.FIRST_PERSON, false, 60, p -> {
            clear(p);
            camera = null;
            // longe das cavernas das rodadas anteriores: os ninhos guardam distância entre si
            nest = new BlockPos(8000 + (int) (System.currentTimeMillis() / 1000 % 20000) * 48, 0, 6000);
            p.teleportTo(p.serverLevel(), nest.getX() + 0.5, nest.getY(), nest.getZ(), 0F, 0F);
        }, NONE, NONE_C);
        step("end_caverna", CameraType.FIRST_PERSON, false, 100, p -> {
            int old = PDConfig.END_CAVE_CHANCE.get();
            PDConfig.END_CAVE_CHANCE.set(1);
            for (int y = nest.getY() - 42; y < nest.getY() + 48; y += 6) {
                run(p, "fill " + (nest.getX() - 34) + " " + y + " " + (nest.getZ() - 34) + " " + (nest.getX() + 34) + " " + (y + 5) + " "
                        + (nest.getZ() + 34) + " minecraft:stone");
            }
            run(p, "place feature poisondragons:end_dragon_cave " + nest.getX() + " " + nest.getY() + " " + nest.getZ());
            PDConfig.END_CAVE_CHANCE.set(old);
            List<EntityEndDragon> found = p.serverLevel().getEntitiesOfClass(EntityEndDragon.class, p.getBoundingBox().inflate(80));
            System.out.println("VITRINE caverna end: " + found.size() + " dragões, em " + nest);
            run(p, "effect give @s minecraft:night_vision 60 0 true");
            if (!found.isEmpty()) {
                found.get(0).setNoAi(true);
                nest = found.get(0).blockPosition();
            }
        }, p -> p.teleportTo(p.serverLevel(), nest.getX() - 6.5, nest.getY() + 4, nest.getZ() - 9.5, -35F, 12F), NONE_C);
        step("end_fim", null, false, 2, p -> run(p, "effect clear @s"), NONE, NONE_C);
        // Mundo comum (só com o filtro "mundo"): gera as Deep Dark mais próximas e procura as cavernas que nasceram nelas
        if (RUINS) {
            step("ruinas_procura", CameraType.FIRST_PERSON, false, 5, p -> {
                busy = true;
                PDConfig.END_CAVE_CHANCE.set(1);
                PDConfig.END_ROOST.chance().set(1);
                NestSurvey.listen();
                p.setGameMode(GameType.SPECTATOR);
                surveyRuins(p.serverLevel(), 0, new ArrayList<>(), new ArrayList<>());
            }, NONE, NONE_C);
            for (int i = 0; i < 3; i++) {
                int n = i;
                step("ruinas_ninho" + i, CameraType.FIRST_PERSON, false, 200, p -> {
                    if (n < caves.size()) {
                        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20000));
                        p.teleportTo(p.serverLevel(), caves.get(n).getX() + 0.5, caves.get(n).getY() + 6, caves.get(n).getZ() + 0.5, 90F * n, 15F);
                    }
                }, NONE, NONE_C);
            }
        }
        if (NESTS) {
            step("ninhos_procura", CameraType.FIRST_PERSON, false, 5, p -> {
                busy = true;
                p.setGameMode(GameType.CREATIVE);
                p.setInvulnerable(true);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                NestSurvey.start(p, caves, () -> busy = false);
            }, NONE, NONE_C);
            for (int i = 0; i < 12; i++) {
                int n = i;
                step("ninhos_foto" + i, CameraType.FIRST_PERSON, false, 130, p -> {
                    p.setGameMode(GameType.SPECTATOR);
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20000));
                    if (n < caves.size()) {
                        ServerLevel level = NestSurvey.LEVELS.get(n);
                        BlockPos at = caves.get(n);
                        p.teleportTo(level, at.getX() + 0.5, at.getY() + 20, at.getZ() - 27, 0F, 38F);
                    }
                }, NONE, NONE_C);
            }
        }
        if (REAL_WORLD && !RUINS && !NESTS) {
            step("mundo_deepdark", CameraType.FIRST_PERSON, false, 5, p -> {
                busy = true;
                surveyDeepDark(p.serverLevel(), 0, 0);
            }, NONE, NONE_C);
            for (int i = 0; i < 8; i++) {
                int n = i;
                step("mundo_caverna" + i, CameraType.FIRST_PERSON, false, 160, p -> {
                    if (n < caves.size()) {
                        nest = caves.get(n);
                        p.setGameMode(GameType.SPECTATOR);
                        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20000));
                        // o dragão fica no centro da caverna: a câmera olha dele para a parede
                        BlockPos at = nest.offset(8 - Math.floorMod(nest.getX(), 16), 8, 8 - Math.floorMod(nest.getZ(), 16));
                        p.teleportTo(p.serverLevel(), at.getX(), at.getY(), at.getZ(), 90F * n, 15F);
                    }
                }, NONE, NONE_C);
                step("mundo_caverna" + i + "_fim", CameraType.FIRST_PERSON, false, 60, p -> {
                    if (n < caves.size()) {
                        List<EntityDragonBase> found = p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(64));
                        System.out.println("VITRINE ninho natural em " + nest.toShortString() + ": " + found.stream().map(d ->
                                d.getType().toShortString() + " estágio " + d.getDragonStage() + (d.isSleeping() ? " dormindo" : "")
                                        + " em " + d.blockPosition().toShortString()).toList());
                        found.stream().findFirst().ifPresent(d -> p.teleportTo(p.serverLevel(), d.getX() + 16, d.getY() + 7, d.getZ() + 10, 122F, 18F));
                    }
                }, NONE, NONE_C);
            }
        }

        // A caverna do dragão de sculk, gerada num bloco maciço de ardósia longe da origem e vista por dentro
        step("sculk_caverna_ida", CameraType.FIRST_PERSON, false, 60, p -> {
            for (EquipmentSlot s : EquipmentSlot.values()) {
                p.setItemSlot(s, ItemStack.EMPTY);
            }
            camera = null;
            // longe das cavernas das rodadas anteriores: os ninhos guardam distância entre si
            nest = new BlockPos(8000 + (int) (System.currentTimeMillis() / 1000 % 20000) * 48, 40, 3000);
            p.teleportTo(p.serverLevel(), nest.getX() + 0.5, nest.getY(), nest.getZ(), 0F, 0F);
        }, NONE, NONE_C);
        step("sculk_caverna", CameraType.FIRST_PERSON, false, 100, p -> {
            int old = PDConfig.SCULK_CAVE_CHANCE.get();
            PDConfig.SCULK_CAVE_CHANCE.set(1);
            for (int dy = -28; dy < 28; dy += 7) {
                run(p, "fill " + (nest.getX() - 34) + " " + (nest.getY() + dy) + " " + (nest.getZ() - 34) + " " + (nest.getX() + 34) + " "
                        + (nest.getY() + dy + 5) + " " + (nest.getZ() + 34) + " minecraft:deepslate");
                run(p, "fill " + (nest.getX() - 34) + " " + (nest.getY() + dy + 6) + " " + (nest.getZ() - 34) + " " + (nest.getX() + 34) + " "
                        + (nest.getY() + dy + 6) + " " + (nest.getZ() + 34) + " minecraft:deepslate");
            }
            run(p, "place feature poisondragons:sculk_dragon_cave " + nest.getX() + " " + nest.getY() + " " + nest.getZ());
            PDConfig.SCULK_CAVE_CHANCE.set(old);
            List<EntitySculkDragon> found = p.serverLevel().getEntitiesOfClass(EntitySculkDragon.class, p.getBoundingBox().inflate(60));
            System.out.println("VITRINE caverna de sculk: " + found.size() + " dragões, em " + nest);
            run(p, "effect give @s minecraft:night_vision 60 0 true");
            if (!found.isEmpty()) {
                EntitySculkDragon d = found.get(0);
                d.setNoAi(true);
                d.setInSittingPose(false);
                nest = d.blockPosition();
            }
        }, p -> p.teleportTo(p.serverLevel(), nest.getX() - 6.5, nest.getY() + 4, nest.getZ() - 9.5, -35F, 12F), NONE_C);
        step("sculk_caverna_chao", CameraType.FIRST_PERSON, false, 20, NONE,
                p -> p.teleportTo(p.serverLevel(), nest.getX() + 7.5, nest.getY() + 5, nest.getZ() + 7.5, 140F, 35F), NONE_C);
        step("sculk_fim", null, false, 2, p -> run(p, "effect clear @s"), NONE, NONE_C);

        // Cores novas em degradê e os desenhos novos (malhado, ocelos, veios)
        PatternType[] newPatterns = {PatternType.PIEBALD, PatternType.OCELLI, PatternType.VEINS};
        int[] gradients = {0xD0306A, 0x3A7BE0, 0xF08A24};
        for (int i = 0; i < 3; i++) {
            int k = i;
            shot("mut_cores_" + newPatterns[i].id, 40, 35, p -> {
                aim(p, 2, 0.5, 1, 8);
                pose(mutant(p, PoisonVariant.byIndex(k), 0.5, 8, 30, 360 + k, g -> {
                    g.pattern[0] = g.pattern[1] = newPatterns[k];
                    g.contrast[0] = g.contrast[1] = 0.85F;
                    g.gradient[0] = g.gradient[1] = gradients[k];
                    g.gradientStrength[0] = g.gradientStrength[1] = 0.85F;
                }), 110F);
            });
        }

        // Nativos de cruzamento também mudam: fogo de 2 cabeças com pelo, gelo com penas e 4 asas, raio de 3 caudas cromado
        shot("mut_nativos", 60, 50, p -> {
            aim(p, 3, 0.5, 1, 12);
            EntityType<?>[] types = {IafEntityRegistry.FIRE_DRAGON.get(), IafEntityRegistry.ICE_DRAGON.get(),
                    IafEntityRegistry.LIGHTNING_DRAGON.get()};
            String[] names = {"fire", "ice", "lightning"};
            for (int i = 0; i < 3; i++) {
                DragonGenome g = bred(names[i], 0, 1, 380 + i);
                if (i == 0) {
                    g.heads[0] = g.heads[1] = 2;
                    g.covering[0] = g.covering[1] = Covering.FUR;
                } else if (i == 1) {
                    g.covering[0] = g.covering[1] = Covering.FEATHERS;
                    g.wings[0] = g.wings[1] = 2;
                    g.eyes[0] = g.eyes[1] = 4;
                } else {
                    g.tails[0] = g.tails[1] = 3;
                    g.chrome[0] = g.chrome[1] = true;
                }
                g.invalidate();
                pose(dragon(p, types[i], 0, 6.5 - i * 6, 12, 25, g), 160F);
            }
        });

        // Todas as mutações nos três tipos nativos do Ice and Fire
        String[] nativeNames = {"fire", "ice", "lightning"};
        for (int i = 0; i < 3; i++) {
            int k = i;
            String n = nativeNames[i];
            nativeShot(k, n + "_asas_patas_caudas", 3, 8, 45, 130F, g -> {
                g.wings[0] = g.wings[1] = 3;
                g.legs[0] = g.legs[1] = 8;
                g.tails[0] = g.tails[1] = 5;
            });
            nativeShot(k, n + "_cabecas_galhada_pelo", 2, 8, 32, 165F, g -> {
                g.heads[0] = g.heads[1] = 3;
                g.hornShape[0] = g.hornShape[1] = HornShape.ANTLER;
                g.covering[0] = g.covering[1] = Covering.FUR;
            });
            nativeShot(k, n + "_duas_cabecas_uma_pata", 2, 8, 35, 160F, g -> {
                g.heads[0] = g.heads[1] = 2;
                g.legs[0] = g.legs[1] = 1;
                g.hornShape[0] = g.hornShape[1] = HornShape.GOAT;
            });
            for (int eyes : new int[]{1, 3, 4, 5}) {
                HornShape h = eyes == 1 ? HornShape.MOOSE : eyes == 3 ? HornShape.SPIKES : eyes == 4 ? HornShape.DEER : HornShape.ANTENNAE;
                shot("nativo_" + n + "_olhos" + eyes, 30, 30, p -> {
                    aim(p, 0.6, -0.4, 0.9, 3);
                    pose(nativeMutant(p, k, 0.5, 5.2, g -> {
                        g.eyes[0] = g.eyes[1] = eyes;
                        g.hornShape[0] = g.hornShape[1] = h;
                    }), 150F);
                });
            }
            nativeShot(k, n + "_bifurcada_sculk", 4, 8, 45, 30F, g -> {
                g.forks[0] = g.forks[1] = 2;
                g.covering[0] = g.covering[1] = Covering.SCULK;
            });
            shot("nativo_" + n + "_prognata", 30, 30, p -> {
                aim(p, 0.6, -0.4, 0.9, 3);
                pose(nativeMutant(p, k, 0.5, 5.2, g -> {
                    g.prognathism[0] = g.prognathism[1] = true;
                    g.fluorescentEyes[0] = g.fluorescentEyes[1] = true;
                    g.heterochromia[0] = g.heterochromia[1] = true;
                }), 150F);
            });
            nativeShot(k, n + "_cromado", 2, 8, 35, 140F, g -> g.chrome[0] = g.chrome[1] = true);
            nativeShot(k, n + "_penas_degrade_luz", 2, 8, 35, 120F, g -> {
                g.covering[0] = g.covering[1] = Covering.FEATHERS;
                g.gradient[0] = g.gradient[1] = 0x3AD0C0;
                g.gradientStrength[0] = g.gradientStrength[1] = 0.9F;
                g.luminous[0] = g.luminous[1] = true;
            });
            nativeShot(k, n + "_malhado", 2, 8, 35, 120F, g -> {
                g.pattern[0] = g.pattern[1] = PatternType.PIEBALD;
                g.contrast[0] = g.contrast[1] = 0.9F;
            });
            shot("nativo_" + n + "_morto", 45, 32, p -> {
                aim(p, 1.5, 0.5, 0.3, 5);
                EntityDragonBase d = nativeMutant(p, k, 2.5, 7, g -> g.eyes[0] = g.eyes[1] = 5);
                d.setModelDead(true);
                pose(d, 150F);
            });
        }

        // Cores: oito irmãos do mesmo casal (chance de mutação alta para caber na foto), por tipo
        String[] familyNames = {"fire", "ice", "lightning", "poison"};
        for (int i = 0; i < 4; i++) {
            int k = i;
            shot("cores_irmaos_" + familyNames[i], 70, 50, p -> {
                aim(p, 5, 0.5, 0.5, 10);
                EntityType<?>[] familyTypes = {IafEntityRegistry.FIRE_DRAGON.get(), IafEntityRegistry.ICE_DRAGON.get(),
                        IafEntityRegistry.LIGHTNING_DRAGON.get(), PDEntities.POISON_DRAGON.get()};
                RandomSource r = RandomSource.create(500 + k);
                DragonGenome mother = WildGenomes.create(familyNames[k], 0, r);
                DragonGenome father = WildGenomes.create(familyNames[k], 1, r);
                for (int c = 0; c < 8; c++) {
                    DragonGenome g = DragonGenome.cross(mother, father, r, 0.35, 0.0);
                    pose(dragon(p, familyTypes[k], 0, 6.5 - (c % 4) * 4, 8 + (c / 4) * 5, 12, g), 140F);
                }
            });
        }

        // Dragão morto fecha os olhos (veneno comum e mutante de cinco olhos)
        shot("morte", 50, 35, p -> {
            aim(p, 2, 0.5, 0.3, 7);
            EntityDragonBase a = poison(p, PoisonVariant.JADE, 2.8, 8, 25, null);
            EntityDragonBase b = mutant(p, PoisonVariant.SULFUR, -2, 8, 25, 370, g -> g.eyes[0] = g.eyes[1] = 5);
            a.setModelDead(true);
            b.setModelDead(true);
            pose(a, 150F);
            pose(b, 210F);
        });

        // Verificador de DNA: um filhote mutante (com pais registrados) e um parceiro lembrado
        step("dna_dragao", null, false, 25, p -> {
            clear(p);
            look(p, 0F, 15F);
            RandomSource r = RandomSource.create(4242);
            DragonGenome mother = WildGenomes.create("poison", 1, r);
            DragonGenome father = WildGenomes.create("poison", 3, r);
            mother.covering[1] = Covering.FUR;
            father.covering[0] = Covering.FUR;
            mother.legs[1] = 4;
            father.wings[1] = 2;
            mother.hornShape[0] = HornShape.ANTLER;
            father.temperament[0] = Temperament.PLAYFUL;
            mother.luminous[0] = true;
            DragonGenome child = DragonGenome.cross(mother, father, r, 0.08, 0.3);
            child.covering[0] = child.covering[1] = Covering.FUR;
            child.motherName = "Vespa";
            child.fatherName = "Cicuta";
            child.seed = 4242L * 7919L;
            child.invalidate();
            EntityDragonBase d = dragon(p, PDEntities.POISON_DRAGON.get(), 1, -3.5, 9, 35, child);
            d.setCustomName(Component.literal("Absinto"));
            DragonGenome partner = bred("poison", 2, 0, 4343);
            partner.heads[1] = 2;
            partner.chrome[0] = true;
            partner.invalidate();
            EntityDragonBase mate = dragon(p, PDEntities.POISON_DRAGON.get(), 0, 4.5, 9, 35, partner);
            mate.setGender(!d.isMale());
            mate.setCustomName(Component.literal("Beladona"));
            d.tame(p);
            DragonBond.of(d).add(0.01F);
            DragonBond.of(d).set(72F);
        }, NONE, NONE_C);
        step("dna_resumo", null, true, 20, NONE, NONE, () -> openDna(0));
        step("dna_genes", null, true, 15, NONE, NONE, () -> openDna(1));
        step("dna_genes_fim", null, true, 15, NONE, NONE, () -> {
            if (Minecraft.getInstance().screen instanceof DnaScreen s) {
                s.setScroll(1000);
            }
        });
        step("dna_cruzamento", null, true, 15, NONE, NONE, () -> openDna(2));
        step("dna_lente", null, true, 20, NONE, NONE, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.level.getEntitiesOfClass(EntityDragonBase.class, mc.player.getBoundingBox().inflate(40)).stream().filter(EntityDragonBase::isTame)
                    .findFirst().ifPresent(d -> mc.setScreen(new com.glitchcat.poisondragons.client.screen.LineageScreen(d)));
        });

        // Carinhos: cada um com uma espécie, e um boneco no lugar do dono
        carinho("carinho_cabeca", IafEntityRegistry.FIRE_DRAGON, Gesture.NUZZLE, 34, false, 3);
        carinho("carinho_lambida", PDEntities.BACTERIA_DRAGON, Gesture.LICK, 26, false, 3);
        carinho("carinho_presente", PDEntities.WATER_DRAGON, Gesture.CARRY, 40, false, 3);
        carinho("carinho_entrega", PDEntities.WATER_DRAGON, Gesture.GIFT, 15, false, 3);
        carinho("carinho_guarda", PDEntities.SCULK_DRAGON, Gesture.GUARD, 95, false, 5);
        carinho("carinho_deitado", IafEntityRegistry.ICE_DRAGON, Gesture.CURL, 100, true, 7);
        carinho("carinho_brincar", IafEntityRegistry.LIGHTNING_DRAGON, Gesture.PLAY, 43, false, 4);
        carinho("carinho_volta", PDEntities.GHOST_DRAGON, Gesture.GREET, 20, false, 4);
        carinho("carinho_bufa", PDEntities.POISON_DRAGON, Gesture.HUFF, 20, false, 4);
        carinho("carinho_mao", PDEntities.BACTERIA_DRAGON, Gesture.PURR, 24, false, 3);
        carinho("aninhar_gola", PDEntities.WATER_DRAGON, Gesture.SCRUFF, 24, false, 4);
        for (int look = 0; look < 8; look++) {
            int body = look / 2; // cada corpo de dragão do Ice and Fire, e um deste mod
            // no ninho, com alguém na cama: de lado e de cima
            boolean above = look % 2 == 1;
            step("aninhar_ninho" + (above ? "_cima" : "") + "_" + body, null, false, 130, p -> {
                clear(p);
                aim(p, above ? 11 : 4, 0.5, 1.0, above ? 11 : 12);
                for (int x = -4; x <= 4; x++) {
                    for (int z = -4; z <= 4; z++) {
                        if (x * x + z * z <= 17) {
                            p.serverLevel().setBlockAndUpdate(new BlockPos(x, Y - 1, 12 + z), com.github.alexthe666.iceandfire.block.IafBlockRegistry.NEST.get().defaultBlockState());
                        }
                    }
                }
                run(p, "setblock 0 " + Y + " 12 minecraft:red_bed[part=foot,facing=east]");
                run(p, "setblock 1 " + Y + " 12 minecraft:red_bed[part=head,facing=east]");
                net.minecraft.world.entity.npc.Villager sleeper = EntityType.VILLAGER.create(p.serverLevel());
                sleeper.setNoAi(true);
                sleeper.moveTo(1.5, Y + 0.6, 12.5, 0F, 0F);
                p.serverLevel().addFreshEntity(sleeper);
                sleeper.startSleeping(new BlockPos(1, Y, 12));
                EntityDragonBase d = dragon(p, body == 0 ? IafEntityRegistry.FIRE_DRAGON.get() : body == 1 ? IafEntityRegistry.ICE_DRAGON.get()
                        : body == 2 ? IafEntityRegistry.LIGHTNING_DRAGON.get() : PDEntities.BACTERIA_DRAGON.get(), 0, 1, 12, 62, null);
                d.moveTo(1.0, Y, 12.5 + AffectionBrain.reach(d, Gesture.SNUGGLE), 90F, 0F);
                pose(d, 90F);
            }, p -> {
                holdPose(p);
                holdCamera(p);
                for (EntityDragonBase d : p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(40))) {
                    if (d.tickCount == 40) {
                        DragonBond.of(d).show(Gesture.SNUGGLE, p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, d.getBoundingBox().inflate(20)).get(0), ItemStack.EMPTY);
                    }
                }
            }, () -> zoom(60));
        }
        for (int air = 0; air < 2; air++) {
            // um jogador na boca, no chão e no ar, de lado
            boolean flying = air == 1;
            step("aninhar_leva_" + (flying ? "voo" : "chao"), null, false, 130, p -> {
                clear(p);
                List.copyOf(p.serverLevel().players()).stream().filter(o -> o != p).forEach(o -> o.serverLevel().removePlayerImmediately(o, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED));
                aim(p, 3, 0.5, flying ? 4.5 : 2.5, 11);
                EntityDragonBase d = dragon(p, PDEntities.WATER_DRAGON.get(), 2, -3, 13, 62, null);
                net.minecraftforge.common.util.FakePlayer owner = new net.minecraftforge.common.util.FakePlayer(p.serverLevel(),
                        new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "GlitchCat"));
                if (owner.connection.connection.channel() == null) {
                    // outros mods do pack mandam pacotes a todo jogador que entra: este ganha um canal que não leva a nada
                    new io.netty.channel.embedded.EmbeddedChannel(owner.connection.connection);
                }
                owner.moveTo(3, Y, 13, -90F, 0F);
                owner.setYHeadRot(-90F);
                p.connection.send(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(owner)));
                p.serverLevel().addNewPlayer(owner);
                d.tame(owner);
                owner.startRiding(d, true);
                if (flying) {
                    hover(d, -125F);
                } else {
                    pose(d, -125F);
                }
            }, p -> {
                p.serverLevel().players().stream().filter(o -> o != p).forEach(o -> {
                    o.setYRot(-125F); // sem ninguém no comando dela, a pose do dragão segue a de quem está nele
                    o.yRotO = -125F;
                    o.setYHeadRot(-125F);
                    o.yBodyRot = -125F;
                });
                holdPose(p);
                holdCamera(p);
                for (EntityDragonBase d : p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(40))) {
                    if (d.tickCount == 40 && d.getFirstPassenger() instanceof net.minecraft.world.entity.LivingEntity owner) {
                        DragonBond.of(d).show(Gesture.HAUL, owner, ItemStack.EMPTY);
                    }
                }
            }, () -> zoom(65));
        }
        carinho("carinho_chuva", PDEntities.WATER_DRAGON, Gesture.SHELTER, 50, true, 5);

        // Kit de esmeralda: armadura no estilo do jogo, espada e arco
        step("esmeralda", CameraType.THIRD_PERSON_FRONT, false, 30, p -> {
            closeScreen();
            clear(p);
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.EMERALD_HELMET.get()));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.EMERALD_CHESTPLATE.get()));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.EMERALD_LEGGINGS.get()));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.EMERALD_BOOTS.get()));
            p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(PDItems.EMERALD_SWORD.get()));
            p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(PDItems.EMERALD_BOW.get()));
            look(p, 180F, 10F);
        }, NONE, NONE_C);
        step("esmeralda_costas", CameraType.THIRD_PERSON_BACK, false, 20, p -> look(p, 200F, 20F), NONE, NONE_C);

        // Pilhas de pepitas de esmeralda (1 a 8 camadas), como nos ninhos de veneno
        step("pilhas", CameraType.FIRST_PERSON, false, 30, p -> {
            for (EquipmentSlot s : EquipmentSlot.values()) {
                p.setItemSlot(s, ItemStack.EMPTY);
            }
            clear(p);
            look(p, 0F, 35F);
            ServerLevel level = p.serverLevel();
            for (int i = 0; i < 8; i++) {
                for (int dz = 0; dz < 2; dz++) {
                    level.setBlock(new BlockPos(-4 + i, Y, 4 + dz), PDBlocks.EMERALD_PILE.get().defaultBlockState()
                            .setValue(BlockGoldPile.LAYERS, Math.max(1, i + 1 - dz * 2)), 3);
                }
            }
        }, NONE, NONE_C);

        // Um poleiro de verdade, gerado longe da origem (o mod não gera ninhos perto do ponto inicial)
        step("ninho_ida", null, false, 100, p -> {
            camera = null;
            nest = new BlockPos(3000 + (int) (p.serverLevel().getGameTime() % 4000), -60, 3000);
            p.teleportTo(p.serverLevel(), nest.getX() + 0.5, 0, nest.getZ() - 8, 0F, 60F);
        }, NONE, NONE_C);
        step("ninho", null, false, 80, p -> {
            for (int i = 0; i < 5 && countPiles(p) == 0; i++) {
                run(p, "place feature poisondragons:poison_dragon_roost " + nest.getX() + " " + nest.getY() + " " + nest.getZ());
            }
            System.out.println("VITRINE ninho: " + countPiles(p) + " pilhas de esmeralda em " + nest);
        }, p -> p.teleportTo(p.serverLevel(), nest.getX() + 0.5, nest.getY() + 12, nest.getZ() - 17, 0F, 38F), NONE_C);

        for (String id : new String[]{"poison", "sculk", "water", "bacteria", "ghost", "wind", "end"}) {
            step("poleiro_" + id + "_ida", null, false, 30, p -> {
                camera = null;
                nest = new BlockPos(9000 + (int) (System.currentTimeMillis() / 1000 % 20000) * 80 + 8, -60, 9008);
                p.teleportTo(p.serverLevel(), nest.getX() + 0.5, -30, nest.getZ() - 8, 0F, 60F);
            }, NONE, NONE_C);
            step("poleiro_" + id, null, false, 60, p -> {
                run(p, "place feature poisondragons:" + id + "_dragon_roost " + nest.getX() + " " + nest.getY() + " " + nest.getZ());
                System.out.println("VITRINE poleiro " + id + ": " + p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(60)).stream()
                        .map(d -> d.getType().toShortString() + " estágio " + d.getDragonStage()).toList());
            }, p -> p.teleportTo(p.serverLevel(), nest.getX() + 0.5, nest.getY() + 15, nest.getZ() - 23, 0F, 35F), NONE_C);
        }

        // Primeiro o chão vazio: mede o jogo sem dragões (e dá tempo de o pacote de shaders carregar)
        shot("medida_vazia", 360, 70, p -> aim(p, 10, 0.5, 0, 16));
        // Medição de desempenho (não é foto de conferência): 16 dragões muito mutantes / 16 de cor comum na tela
        shot("medida_mutantes", 260, 70, p -> {
            aim(p, 10, 0.5, 0, 16);
            for (int i = 0; i < 16; i++) {
                int k = i;
                pose(mutant(p, PoisonVariant.byIndex(i), 12.5 - (i % 4) * 8, 8 + (i / 4) * 7, 25, 700 + i, g -> {
                    g.wings[0] = g.wings[1] = 3;
                    g.legs[0] = g.legs[1] = 8;
                    g.tails[0] = g.tails[1] = 9;
                    g.heads[0] = g.heads[1] = 3;
                    g.covering[0] = g.covering[1] = (k & 1) == 0 ? Covering.FUR : Covering.FEATHERS;
                    g.hornShape[0] = g.hornShape[1] = HornShape.ANTLER;
                    g.luminous[0] = true;
                    g.chrome[0] = g.chrome[1] = k % 4 == 0;
                }), 150F + i * 5);
            }
        });
        shot("medida_comuns", 260, 70, p -> {
            aim(p, 10, 0.5, 0, 16);
            for (int i = 0; i < 16; i++) {
                pose(mutant(p, PoisonVariant.byIndex(i), 12.5 - (i % 4) * 8, 8 + (i / 4) * 7, 25, 740 + i, g -> {
                }), 150F + i * 5);
            }
        });

        shot("medida_um", 260, 60, p -> {
            aim(p, 3, 0.5, 0, 12);
            pose(mutant(p, PoisonVariant.SULFUR, 0.5, 14, 25, 700, g -> {
                g.wings[0] = g.wings[1] = 3;
                g.legs[0] = g.legs[1] = 8;
                g.tails[0] = g.tails[1] = 9;
                g.heads[0] = g.heads[1] = 3;
                g.covering[0] = g.covering[1] = Covering.FUR;
                g.hornShape[0] = g.hornShape[1] = HornShape.ANTLER;
                g.luminous[0] = g.luminous[1] = true;
            }), 150F);
        });
        shot("medida_sculk", 260, 70, p -> {
            aim(p, 10, 0.5, 0, 16);
            for (int i = 0; i < 16; i++) {
                pose(dragon(p, PDEntities.SCULK_DRAGON.get(), i % 4, 12.5 - (i % 4) * 8, 8 + (i / 4) * 7, 25, null), 150F + i * 5);
            }
        });
        // 16 dragões de água (corais, brânquias, alga, pepinos) e 16 com ossos cristalizados, metálicos ou luminosos
        shot("medida_agua", 260, 70, p -> {
            aim(p, 10, 0.5, 0, 16);
            for (int i = 0; i < 16; i++) {
                pose(dragon(p, PDEntities.WATER_DRAGON.get(), i % 4, 12.5 - (i % 4) * 8, 8 + (i / 4) * 7, 25, null), 150F + i * 5);
            }
        });
        shot("medida_ossos", 260, 70, p -> {
            aim(p, 10, 0.5, 0, 16);
            BoneMaterial[] bones = BoneMaterial.values();
            for (int i = 0; i < 16; i++) {
                int k = i;
                pose(mutant(p, PoisonVariant.byIndex(i), 12.5 - (i % 4) * 8, 8 + (i / 4) * 7, 25, 760 + i, g -> {
                    g.bones[0] = g.bones[1] = bones[1 + k % (bones.length - 1)];
                    g.wings[0] = g.wings[1] = 2;
                    g.tails[0] = g.tails[1] = 5;
                    if ((k & 1) == 0) {
                        both(g.glowingBones);
                    } else {
                        both(g.metallicBones);
                    }
                }), 150F + i * 5);
            }
        });

        // dragão de bactéria: parados, um só de perto e quatro soprando sem parar (partículas)
        shot("medida_bacteria", 260, 70, p -> {
            aim(p, 10, 0.5, 0, 16);
            for (int i = 0; i < 16; i++) {
                pose(dragon(p, PDEntities.BACTERIA_DRAGON.get(), i % 4, 12.5 - (i % 4) * 8, 8 + (i / 4) * 7, 25, null), 150F + i * 5);
            }
        });
        shot("medida_bacteria_um", 260, 60, p -> {
            aim(p, 3, 0.5, 0, 12);
            pose(dragon(p, PDEntities.BACTERIA_DRAGON.get(), 0, 0.5, 16, 80, null), 150F);
        });
        step("medida_bacteria_sopro", null, false, 260, p -> {
            clear(p);
            aim(p, 6, 0.5, 0, 12);
            for (int i = 0; i < 4; i++) {
                pose(dragon(p, PDEntities.BACTERIA_DRAGON.get(), i, -11.5, 10 + i * 7, 60, null), -90F);
            }
        }, p -> {
            holdPose(p);
            holdCamera(p);
            for (EntityBacteriaDragon d : p.serverLevel().getEntitiesOfClass(EntityBacteriaDragon.class, p.getBoundingBox().inflate(60))) {
                d.setBreathingFire(true);
                d.stimulateFire(d.getX() + 24, Y, d.getZ(), 1);
            }
        }, () -> zoom(70));

        shot("medida_fantasma", 260, 70, p -> {
            aim(p, 10, 0.5, 0, 16);
            for (int i = 0; i < 16; i++) {
                pose(dragon(p, PDEntities.GHOST_DRAGON.get(), i % 4, 12.5 - (i % 4) * 8, 8 + (i / 4) * 7, 25, null), 150F + i * 5);
            }
        });

        shot("medida_vento", 260, 70, p -> {
            aim(p, 10, 0.5, 0, 16);
            for (int i = 0; i < 16; i++) {
                pose(dragon(p, PDEntities.WIND_DRAGON.get(), i % 4, 12.5 - (i % 4) * 8, 8 + (i / 4) * 7, 25, null), 150F + i * 5);
            }
        });
        shot("medida_end", 260, 70, p -> {
            aim(p, 10, 0.5, 0, 16);
            for (int i = 0; i < 16; i++) {
                pose(dragon(p, PDEntities.END_DRAGON.get(), i % 4, 12.5 - (i % 4) * 8, 8 + (i / 4) * 7, 25, null), 150F + i * 5);
            }
        });
        step("medida_end_sopro", null, false, 260, p -> {
            clear(p);
            aim(p, 6, 0.5, 0, 12);
            for (int i = 0; i < 4; i++) {
                pose(dragon(p, PDEntities.END_DRAGON.get(), i, -11.5, 10 + i * 7, 60, null), -90F);
            }
        }, p -> {
            holdPose(p);
            holdCamera(p);
            for (EntityEndDragon d : p.serverLevel().getEntitiesOfClass(EntityEndDragon.class, p.getBoundingBox().inflate(60))) {
                d.setBreathingFire(true);
                d.stimulateFire(d.getX() + 24, Y, d.getZ(), 1);
            }
        }, () -> zoom(70));
        shot("medida_tornado", 260, 70, p -> {
            aim(p, 10, 0.5, 0, 16);
            for (int i = 0; i < 16; i++) {
                pose(ascended(p, Ascension.TORNADO, 12.5 - (i % 4) * 8, 8 + (i / 4) * 7, 25), 150F + i * 5);
            }
        });
        shot("medida_omega", 260, 70, p -> {
            aim(p, 10, 0.5, 0, 16);
            for (int i = 0; i < 16; i++) {
                pose(ranked(p, IafEntityRegistry.FIRE_DRAGON.get(), DragonRank.OMEGA, true, 12.5 - (i % 4) * 8, 8 + (i / 4) * 7, 25), 150F + i * 5);
            }
        });
        step("medida_vento_sopro", null, false, 260, p -> {
            clear(p);
            aim(p, 6, 0.5, 0, 12);
            for (int i = 0; i < 4; i++) {
                pose(i < 2 ? dragon(p, PDEntities.WIND_DRAGON.get(), i, -11.5, 10 + i * 7, 60, null) : ascended(p, Ascension.TORNADO, -11.5, 10 + i * 7, 60), -90F);
            }
        }, p -> {
            holdPose(p);
            holdCamera(p);
            for (EntityWindDragon d : p.serverLevel().getEntitiesOfClass(EntityWindDragon.class, p.getBoundingBox().inflate(60))) {
                d.setBreathingFire(true);
                d.stimulateFire(d.getX() + 24, Y, d.getZ(), 1);
            }
        }, () -> zoom(70));
        step("medida_transc_sopro", null, false, 260, p -> {
            clear(p);
            aim(p, 6, 0.5, 0, 12);
            Ascension[] four = {Ascension.ETHER, Ascension.ABYSSAL, Ascension.PHYREXIAN, Ascension.STORM};
            for (int i = 0; i < 4; i++) {
                pose(ascended(p, four[i], -11.5, 10 + i * 7, 60), -90F);
            }
        }, p -> {
            holdPose(p);
            holdCamera(p);
            for (EntityDragonBase d : p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(60))) {
                d.setBreathingFire(true);
                d.stimulateFire(d.getX() + 24, Y, d.getZ(), 1);
            }
        }, () -> zoom(70));
        shot("medida_transcendidos", 260, 70, p -> {
            aim(p, 10, 0.5, 0, 16);
            for (int i = 0; i < 16; i++) {
                EntityDragonBase d = ascended(p, Ascension.byIndex(i), 12.5 - (i % 4) * 8, 8 + (i / 4) * 7, 25);
                DragonGenome g = DragonGenetics.get(d).orElseThrow().copy();
                g.ascendedVariant = i % 4; // dezesseis colorações de uma vez: o pior caso das folhas
                g.invalidate();
                DragonGenetics.set(d, g);
                pose(d, 150F + i * 5);
            }
        });

        // Todos os itens do mod
        step("itens", null, false, 10, p -> clear(p), NONE, () -> Minecraft.getInstance().setScreen(new IconGrid()));
    }

    private Showcase() {
    }

    // ------------------------------------------------------------------------------------------------ cenas

    private static DragonGenome bred(String type, int variantA, int variantB, long seed) {
        RandomSource r = RandomSource.create(seed);
        DragonGenome g = DragonGenome.cross(WildGenomes.create(type, variantA, r), WildGenomes.create(type, variantB, r), r, 0.0);
        g.seed = seed * 7919L;
        g.expressed = true;
        g.invalidate();
        return g;
    }

    private static EntityDragonBase ranked(ServerPlayer p, EntityType<?> type, DragonRank rank, boolean titan, double x, double z, int ageDays) {
        EntityDragonBase probe = (EntityDragonBase) type.create(p.serverLevel());
        DragonGenome g = bred(probe.dragonType.getName(), 0, 0, 77);
        g.rank[0] = g.rank[1] = rank;
        g.titanWings[0] = g.titanWings[1] = titan;
        g.invalidate();
        return dragon(p, type, 0, x, z, ageDays, g);
    }

    /** Dragão de veneno de cruzamento com mudanças no genoma (sem mutações aleatórias). */
    private static EntityDragonBase mutant(ServerPlayer p, PoisonVariant v, double x, double z, int ageDays, long seed,
                                           Consumer<DragonGenome> change) {
        DragonGenome g = bred("poison", v.ordinal(), (v.ordinal() + 1) % 4, seed);
        change.accept(g);
        g.invalidate();
        return dragon(p, PDEntities.POISON_DRAGON.get(), v.ordinal(), x, z, ageDays, g);
    }

    /** Um dragão já transcendido, de cruzamento, sem mutações. */
    private static EntityDragonBase ascended(ServerPlayer p, Ascension form, double x, double z, int ageDays) {
        DragonGenome g = bred(form.type, 0, 1, 900 + form.ordinal());
        g.ascendedAt = 1L;
        g.invalidate();
        return dragon(p, ascendedType(form), 0, x, z, ageDays, g);
    }

    private static EntityType<?> ascendedType(Ascension form) {
        return switch (form) {
            case MAGMA -> IafEntityRegistry.FIRE_DRAGON.get();
            case PERMAFROST -> IafEntityRegistry.ICE_DRAGON.get();
            case STORM -> IafEntityRegistry.LIGHTNING_DRAGON.get();
            case DECAY -> PDEntities.POISON_DRAGON.get();
            case ETHER -> PDEntities.SCULK_DRAGON.get();
            case ABYSSAL -> PDEntities.WATER_DRAGON.get();
            case PHYREXIAN -> PDEntities.BACTERIA_DRAGON.get();
            case HOLLOW -> PDEntities.GHOST_DRAGON.get();
            case TORNADO -> PDEntities.WIND_DRAGON.get();
            case VOID -> PDEntities.END_DRAGON.get();
        };
    }

    private static final String POSE_YAW = "pd_showcase_yaw";

    /** Trava a rotação do dragão (o Ice and Fire vira o corpo sozinho mesmo sem IA); reaplicada a cada tick. */
    /** Um colar tingido (e, no de pingente, com a pedra). */
    private static net.minecraft.world.item.Item gear(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(com.glitchcat.poisondragons.PoisonDragons.id(id));
    }

    private static ItemStack trim(ServerPlayer p, ItemStack stack, String material) {
        var materials = p.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.TRIM_MATERIAL);
        var patterns = p.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.TRIM_PATTERN);
        net.minecraft.world.item.armortrim.ArmorTrim.setTrim(p.level().registryAccess(), stack, new net.minecraft.world.item.armortrim.ArmorTrim(
                materials.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.TRIM_MATERIAL, new net.minecraft.resources.ResourceLocation(material))),
                patterns.getHolderOrThrow(net.minecraft.world.item.armortrim.TrimPatterns.SILENCE)));
        return stack;
    }

    private static void trimmed(ServerPlayer p, String prefix, String material) {
        clear(p);
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
        p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        for (int i = 0; i < 4; i++) {
            p.setItemSlot(slots[i], trim(p, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation(prefix + pieces[i]))), material));
        }
        look(p, 180F, 10F);
    }

    private static ItemStack collar(net.minecraft.world.item.Item item, int color, String gem) {
        ItemStack c = new ItemStack(item);
        ((com.glitchcat.poisondragons.collar.ItemDragonCollar) item).setColor(c, color);
        if (gem != null && item == PDItems.COLLAR_PENDANT.get()) {
            c.getOrCreateTag().putString(com.glitchcat.poisondragons.collar.ItemDragonCollar.GEM, gem);
        }
        return c;
    }

    private static void closeScreenServer(ServerPlayer p) {
        p.closeContainer();
    }

    private static EntityDragonBase pose(EntityDragonBase d, float yaw) {
        d.getPersistentData().putFloat(POSE_YAW, yaw);
        turn(d, yaw);
        return d;
    }

    private static void hover(EntityDragonBase d, float yaw) {
        d.setNoGravity(true);
        d.setPos(d.getX(), Y + 1.5, d.getZ());
        d.setHovering(true);
        d.getPersistentData().putBoolean("pd_showcase_hover", true);
        pose(d, yaw);
    }

    /** Câmera: {@code height} blocos acima do chão da cena, mirando em (x, Y + y, z). */
    private static double[] camera;

    private static void aim(ServerPlayer p, double height, double x, double y, double z) {
        double dx = x - 0.5, dy = y - (height + p.getEyeHeight()), dz = z - 0.5;
        camera = new double[]{Y + height, Math.toDegrees(Math.atan2(-dx, dz)), -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)))};
        holdCamera(p);
    }

    private static void holdCamera(ServerPlayer p) {
        if (camera != null) {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), 0.5, camera[0], 0.5, (float) camera[1], (float) camera[2]);
        }
    }

    /** Cena de close: limpa, monta e trava poses e câmera; {@code fov} aproxima. */
    /**
     * Um dragão fazendo carinho num boneco, de perfil.
     *
     * @param at     quantos ticks depois do começo do gesto sai a foto
     * @param beside o boneco fica ao lado do corpo, e não na frente da cabeça
     */
    private static void carinho(String name, Supplier<? extends EntityType<? extends EntityDragonBase>> type, Gesture gesture, int at, boolean beside, int height) {
        int delay = 110;
        step(name, null, false, delay, p -> {
            closeScreen();
            clear(p);
            aim(p, height, 0.5, 1.6, 11);
            // ao lado: de frente para a câmera, com o dono à esquerda da foto; senão, de perfil
            EntityDragonBase d = pose(dragon(p, type.get(), 0, beside ? -2.0 : -3.0, beside ? 13 : 11, 62, null), beside ? 180F : -90F);
            ArmorStand owner = EntityType.ARMOR_STAND.create(p.serverLevel());
            // a mão alcança 3 blocos: no carinho do dono ele está mais perto do que o focinho esticado
            double gap = gesture == Gesture.PURR ? 0.5 * d.getRenderSize() : AffectionBrain.reach(d, gesture);
            owner.moveTo(beside ? -2.0 + gap : -3.0 + gap, Y, beside ? 13 : 11, beside ? 180F : 90F, 0F);
            owner.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.PLAYER_HEAD));
            owner.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.EMERALD_CHESTPLATE.get()));
            owner.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.EMERALD_LEGGINGS.get()));
            owner.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.EMERALD_BOOTS.get()));
            p.serverLevel().addFreshEntity(owner);
            d.getPersistentData().putLong("pd_gesture_at", p.serverLevel().getGameTime() + delay - at);
        }, p -> {
            holdPose(p);
            holdCamera(p);
            for (EntityDragonBase d : p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(40))) {
                if (d.getPersistentData().getLong("pd_gesture_at") == p.serverLevel().getGameTime()) {
                    ArmorStand owner = p.serverLevel().getEntitiesOfClass(ArmorStand.class, d.getBoundingBox().inflate(12)).get(0);
                    DragonBond.of(d).show(gesture, owner, gesture == Gesture.GIFT || gesture == Gesture.CARRY ? new ItemStack(Items.NAUTILUS_SHELL) : ItemStack.EMPTY);
                }
            }
        }, () -> zoom(55));
    }

    private static void shot(String name, int delay, int fov, Consumer<ServerPlayer> scene) {
        step(name, null, false, delay, p -> {
            clear(p);
            scene.accept(p);
        }, p -> {
            holdPose(p);
            holdCamera(p);
        }, () -> zoom(fov));
    }

    private static BlockPos region;
    private static int deepDarkChunks;

    /** Gera e examina 25x25 chunks em volta de cada Deep Dark, uma fileira por tick: parado demais, o cliente desconecta. */
    private static void surveyDeepDark(ServerLevel level, int index, int row) {
        // três Deep Dark e depois três biomas do dragão de veneno
        boolean poison = index >= 3;
        var biomes = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME,
                PoisonDragons.id(poison ? "has_poison_dragon_nests" : "has_sculk_dragon_nests"));
        var pile = poison ? PDBlocks.EMERALD_PILE.get() : PDBlocks.ECHO_PILE.get();
        if (row == 0) {
            var at = level.findClosestBiome3d(b -> b.is(biomes), new BlockPos(1500 + index * 2500, poison ? 70 : -34, 1500 + index % 2 * 2500), 3200, 32, 64);
            region = at == null ? BlockPos.ZERO : at.getFirst();
        }
        int x = (region.getX() >> 4) - 12 + row;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int z = (region.getZ() >> 4) - 12; z <= (region.getZ() >> 4) + 12; z++) {
            var chunk = level.getChunk(x, z);
            if (chunk.getNoiseBiome((x << 2) + 2, poison ? 70 >> 2 : -34 >> 2, (z << 2) + 2).is(biomes)) {
                deepDarkChunks++;
            }
            for (int y = -62; y < (poison ? 110 : 10); y++) {
                for (int k = 0; k < 256; k++) {
                    pos.set((x << 4) + (k & 15), y, (z << 4) + (k >> 4));
                    if (chunk.getBlockState(pos).is(pile)
                            && caves.stream().noneMatch(c -> Math.abs(c.getX() - pos.getX()) + Math.abs(c.getZ() - pos.getZ()) < 120)) {
                        caves.add(pos.immutable());
                    }
                }
            }
        }
        boolean last = row == 24;
        if (last) {
            System.out.println("VITRINE região " + index + " em " + region.toShortString() + ": " + deepDarkChunks
                    + " chunks do bioma certo até agora, ninhos: " + caves);
        }
        if (last && index == 5) {
            busy = false;
            return;
        }
        MinecraftServer server = level.getServer();
        server.tell(new net.minecraft.server.TickTask(server.getTickCount() + 1,
                () -> surveyDeepDark(level, last ? index + 1 : index, last ? 0 : row + 1)));
    }

    /** Uma fileira de chunks por vez; no fim, mede cada bloco de ninho contra as peças de todas as estruturas. */
    private static void surveyRuins(ServerLevel level, int row, List<BlockPos> blocks, List<net.minecraft.world.level.levelgen.structure.StructureStart> starts) {
        // longe do ponto inicial, onde o Ice and Fire não deixa nascer ninho
        int side = 44, from = 110;
        for (int z = from; z < from + side; z++) {
            var chunk = level.getChunk(from + row, z);
            starts.addAll(chunk.getAllStarts().values().stream().filter(net.minecraft.world.level.levelgen.structure.StructureStart::isValid).toList());
            for (int s = 0; s < chunk.getSectionsCount(); s++) {
                var section = chunk.getSection(s);
                if (section.hasOnlyAir() || !section.maybeHas(b -> b.is(net.minecraft.world.level.block.Blocks.END_STONE) || b.is(PDBlocks.PEARL_PILE.get()))) {
                    continue;
                }
                for (int k = 0; k < 4096; k++) {
                    var b = section.getBlockState(k & 15, k >> 8, k >> 4 & 15);
                    if (b.is(net.minecraft.world.level.block.Blocks.END_STONE) || b.is(PDBlocks.PEARL_PILE.get())) {
                        BlockPos at = new BlockPos((from + row << 4) + (k & 15), (chunk.getSectionYFromSectionIndex(s) << 4) + (k >> 8), (z << 4) + (k >> 4 & 15));
                        blocks.add(at);
                        if (b.is(PDBlocks.PEARL_PILE.get()) && caves.stream().noneMatch(c -> Math.abs(c.getX() - at.getX()) + Math.abs(c.getZ() - at.getZ()) < 90)) {
                            caves.add(at);
                        }
                    }
                }
            }
        }
        if (row + 1 < side) {
            MinecraftServer server = level.getServer();
            server.tell(new net.minecraft.server.TickTask(server.getTickCount() + 1, () -> surveyRuins(level, row + 1, blocks, starts)));
            return;
        }
        var registry = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        int own = starts.size();
        for (int x = from - 9; x < from + side + 9; x++) {
            for (int z = from - 9; z < from + side + 9; z++) {
                if (x < from || z < from || x >= from + side || z >= from + side) {
                    var edge = level.getChunk(x, z, net.minecraft.world.level.chunk.ChunkStatus.STRUCTURE_STARTS, true);
                    starts.addAll(edge.getAllStarts().values().stream().filter(net.minecraft.world.level.levelgen.structure.StructureStart::isValid).toList());
                }
            }
        }
        int inside = 0;
        for (BlockPos at : blocks) {
            for (var start : starts) {
                if (start.getPieces().stream().anyMatch(piece -> piece.getBoundingBox().isInside(at))) {
                    inside++;
                    break;
                }
            }
        }
        System.out.println("VITRINE ruínas: " + side * side + " chunks, " + own + " estruturas ("
                + starts.subList(0, own).stream().filter(st -> com.glitchcat.poisondragons.world.AbandonedPlaces.isAbandoned(registry, st.getStructure(), st)).count()
                + " abandonadas), " + caves.size() + " ninhos, " + blocks.size() + " blocos de ninho, " + inside + " dentro de alguma estrutura; dragões: " + NestSurvey.tally());
        for (BlockPos cave : caves) {
            String near = "nenhuma";
            double best = Double.MAX_VALUE;
            for (var st : starts) {
                double d = com.glitchcat.poisondragons.world.AbandonedPlaces.distance(new net.minecraft.world.level.ChunkPos(cave), st.getPieces().stream().map(q -> q.getBoundingBox()).toList());
                if (d < best && com.glitchcat.poisondragons.world.AbandonedPlaces.isAbandoned(registry, st.getStructure(), st)) {
                    best = d;
                    near = registry.getKey(st.getStructure()) + " a " + (int) d + " blocos";
                }
            }
            System.out.println("VITRINE ninho do End em " + cave.toShortString() + ": " + near);
        }
        busy = false;
    }

    private static List<String> shaderPacks() {
        List<String> out = new ArrayList<>();
        java.io.File[] files = new java.io.File("shaderpacks").listFiles((dir, name) -> name.endsWith(".zip"));
        if (net.minecraftforge.fml.ModList.get().isLoaded("oculus") && files != null) {
            for (java.io.File f : files) {
                out.add(f.getName());
            }
        }
        java.util.Collections.sort(out);
        return out;
    }

    /** Troca o pacote de shaders do Oculus (por reflexão: ele não é dependência de compilação). */
    private static void useShaderPack(String pack) {
        try {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            Object config = iris.getMethod("getIrisConfig").invoke(null);
            config.getClass().getMethod("setShaderPackName", String.class).invoke(config, pack);
            config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, true);
            config.getClass().getMethod("save").invoke(config); // o reload relê o arquivo
            iris.getMethod("reload").invoke(null);
            System.out.println("VITRINE pacote de shaders: " + iris.getMethod("getCurrentPackName").invoke(null));
        } catch (ReflectiveOperationException e) {
            System.out.println("VITRINE FALHA ao trocar o pacote: " + e);
        }
    }

    private static void both(boolean[] gene) {
        gene[0] = gene[1] = true;
    }

    private static EntityDragonBase nativeMutant(ServerPlayer p, int species, double x, double z, Consumer<DragonGenome> change) {
        EntityType<?>[] types = {IafEntityRegistry.FIRE_DRAGON.get(), IafEntityRegistry.ICE_DRAGON.get(),
                IafEntityRegistry.LIGHTNING_DRAGON.get()};
        DragonGenome g = bred(new String[]{"fire", "ice", "lightning"}[species], 0, 1, 390 + species);
        change.accept(g);
        g.invalidate();
        return dragon(p, types[species], 0, x, z, 25, g);
    }

    private static void nativeShot(int species, String name, double height, double z, int fov, float yaw, Consumer<DragonGenome> change) {
        shot("nativo_" + name, 45, fov, p -> {
            aim(p, height, 0.5, 1, z);
            pose(nativeMutant(p, species, 0.5, z, change), yaw);
        });
    }

    private static final java.util.Set<Integer> TEXTURED = new java.util.HashSet<>();

    /** Um dragão que já mostrou a textura procedural não pode voltar à original (piscada, morte, crescimento). */
    private static void watchTextures(Minecraft mc) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof EntityDragonBase d) || d.isSkeletal()) {
                continue;
            }
            DragonGenome g = DragonGenetics.get(d).orElse(null);
            if (g == null || !g.expressed) {
                continue;
            }
            DragonRenderState state = DragonRenderState.of(d);
            boolean ready = state != null && state.textures(d) != null;
            if (ready) {
                if (TEXTURED.add(d.getId())) {
                    System.out.println("VITRINE textura: " + d.dragonType.getName() + " pronta em " + d.tickCount + " ticks");
                }
            } else if (TEXTURED.contains(d.getId())) {
                System.out.println("VITRINE FALHA: " + d.dragonType.getName() + " ficou sem textura, olhos fechados=" + DragonRenderState.eyesClosed(d));
            }
        }
    }

    private static void holdPose(ServerPlayer p) {
        for (EntityDragonBase d : p.serverLevel().getEntitiesOfClass(EntityDragonBase.class, p.getBoundingBox().inflate(40))) {
            if (d.getPersistentData().contains(POSE_YAW)) {
                turn(d, d.getPersistentData().getFloat(POSE_YAW));
            }
            if (d.getPersistentData().getBoolean("pd_showcase_hover")) {
                d.setHovering(true);
                d.setDeltaMovement(0, 0, 0);
                d.setPos(d.getX(), Y + 2.5, d.getZ());
            }
        }
    }

    private static void turn(EntityDragonBase d, float yaw) {
        d.setYRot(yaw);
        d.yBodyRot = yaw;
        d.yHeadRot = yaw;
        d.yRotO = yaw;
        d.yBodyRotO = yaw;
    }

    /** Abre a bancada genética com um ovo que já levou {@code done} incisões (−1: vazia) e uma seringa cheia. */
    private static void bench(ServerPlayer p, int done) {
        BlockPos pos = new BlockPos(0, Y, 3);
        p.openMenu(p.serverLevel().getBlockState(pos).getMenuProvider(p.serverLevel(), pos));
        if (done < 0 || !(p.containerMenu instanceof com.glitchcat.poisondragons.bench.GeneBenchMenu menu)) {
            return;
        }
        var rand = net.minecraft.util.RandomSource.create(5);
        ItemStack egg = new ItemStack(PDItems.EGGS.values().iterator().next().get());
        var sample = new com.glitchcat.poisondragons.genetics.GeneSampling.Sample(com.glitchcat.poisondragons.genetics.GeneTable.byId("wings"),
                bred("water", 1, 2, 77), "Maré");
        for (int i = 0; i < done; i++) {
            ItemStack before = egg.copy();
            if (!com.glitchcat.poisondragons.bench.EggSurgery.inject(egg, sample, rand)) {
                egg = before;
            }
        }
        ItemStack syringe = new ItemStack(PDItems.GENE_SAMPLE.get());
        syringe.getOrCreateTag().put(com.glitchcat.poisondragons.item.ItemGeneSyringe.SAMPLE, sample.save());
        menu.slots.get(0).set(egg);
        menu.slots.get(1).set(syringe);
        menu.broadcastChanges();
    }

    /** Abre o Verificador de DNA no dragão "Absinto" (lembrando a "Beladona") e vai para a aba pedida. */
    private static void openDna(int tab) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (mc.screen instanceof DnaScreen s) {
            s.setTab(tab);
            return;
        }
        Entity target = null;
        Entity mate = null;
        for (Entity e : mc.level.getEntitiesOfClass(EntityPoisonDragon.class, mc.player.getBoundingBox().inflate(30))) {
            String name = e.hasCustomName() ? e.getCustomName().getString() : "";
            if (name.equals("Absinto")) {
                target = e;
            } else if (name.equals("Beladona")) {
                mate = e;
            }
        }
        if (target == null) {
            return;
        }
        // no jogo o servidor manda o genoma completo (OpenDnaPacket): o cliente não guarda os genes dos pais
        Entity onServer = mc.getSingleplayerServer() == null ? null : mc.getSingleplayerServer().overworld().getEntity(target.getUUID());
        DragonGenome genome = onServer == null ? null : DragonGenetics.get(onServer).orElse(null);
        if (genome == null) {
            return;
        }
        CompoundTag partner = null;
        if (mate instanceof EntityDragonBase m) {
            DragonGenome mg = DragonGenetics.get(m).orElse(null);
            if (mg != null) {
                partner = new CompoundTag();
                partner.put("Genes", mg.saveGenes());
                partner.putUUID("Id", m.getUUID());
                partner.putString("Name", m.getCustomName().getString());
                partner.putBoolean("Male", m.isMale());
            }
        }
        ClientHooks.openDnaScreen(genome, target, target.getCustomName(), partner, 2);
        if (mc.screen instanceof DnaScreen s) {
            s.setTab(tab);
        }
    }

    private static EntityPoisonDragon poison(ServerPlayer p, PoisonVariant v, double x, double z, int ageDays, DragonGenome genome) {
        return (EntityPoisonDragon) dragon(p, PDEntities.POISON_DRAGON.get(), v.ordinal(), x, z, ageDays, genome);
    }

    private static EntityDragonBase dragon(ServerPlayer p, EntityType<?> type, int variant, double x, double z, int ageDays, DragonGenome genome) {
        ServerLevel level = p.serverLevel();
        EntityDragonBase d = (EntityDragonBase) type.create(level);
        d.setVariant(variant);
        d.setGender(variant % 2 == 0);
        d.growDragon(ageDays);
        d.setAgingDisabled(true);
        d.setNoAi(true);
        d.moveTo(x, Y, z, 180F, 0F);
        d.setYRot(180F);
        d.yBodyRot = 180F;
        d.yHeadRot = 180F;
        if (genome != null) {
            DragonGenetics.set(d, genome);
        }
        level.addFreshEntity(d);
        if (genome != null) {
            DragonGenetics.set(d, genome);
        }
        return d;
    }

    private static void egg(ServerPlayer p, PoisonVariant v, double x, double z, DragonGenome genome) {
        ServerLevel level = p.serverLevel();
        EntityPoisonDragonEgg egg = PDEntities.POISON_DRAGON_EGG.get().create(level);
        egg.setVariant(v);
        egg.moveTo(x, Y, z, 0F, 0F);
        level.addFreshEntity(egg);
        if (genome != null) {
            DragonGenetics.set(egg, genome);
        }
    }


    private static int countPiles(ServerPlayer p) {
        int n = 0;
        for (BlockPos b : BlockPos.betweenClosed(nest.offset(-20, -12, -20), nest.offset(20, 8, 20))) {
            if (p.serverLevel().getBlockState(b).is(PDBlocks.EMERALD_PILE.get())) {
                n++;
            }
        }
        return n;
    }

    private static void clear(ServerPlayer p) {
        camera = null;
        run(p, "kill @e[type=!player]");
        // o /fill aceita até 32768 blocos por vez
        run(p, "fill -30 " + Y + " -30 30 " + (Y + 6) + " 40 air");
        run(p, "fill -30 " + (Y - 1) + " -30 30 " + (Y - 1) + " 40 minecraft:smooth_stone");
        run(p, "time set 6000");
        p.teleportTo(p.serverLevel(), 0.5, Y, 0.5, 0F, 0F);
    }

    private static void look(ServerPlayer p, float yaw, float pitch) {
        p.teleportTo(p.serverLevel(), 0.5, Y, 0.5, yaw, pitch);
    }

    private static void run(ServerPlayer p, String command) {
        MinecraftServer server = p.getServer();
        if (server != null) {
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput().withPermission(4), command);
        }
    }

    /** Campo de visão da câmera (70 = normal); menor aproxima. */
    private static void zoom(int fov) {
        Minecraft.getInstance().options.fov().set(fov);
    }

    private static void closeScreen() {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(null));
    }

    // ------------------------------------------------------------------------------------------------ motor

    private static void step(String name, CameraType camera, boolean hud, int delay, Consumer<ServerPlayer> server,
                             Consumer<ServerPlayer> everyTick, Runnable client) {
        String filter = System.getenv("POISONDRAGONS_VITRINE");
        if (filter != null && !filter.isBlank()) {
            boolean match = false;
            for (String f : filter.split(",")) {
                match |= name.startsWith(f.trim());
            }
            if (!match) {
                return;
            }
        }
        STEPS.add(new Step(name, camera, hud, delay, server, everyTick, client));
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            return;
        }
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (p != null) {
                action.accept(p);
            }
        });
    }

    /** Na tela inicial: abre o mundo plano "showcase", criando-o na primeira vez. */
    private static void createWorldIfNeeded(Minecraft mc) {
        // POISONDRAGONS_CPU=1: fotografa o caminho de reserva, para comparar
        com.glitchcat.poisondragons.client.PDClientConfig.FAST_DRAGONS.set(System.getenv("POISONDRAGONS_CPU") == null);
        if (creatingWorld || !(mc.screen instanceof TitleScreen)) {
            return;
        }
        creatingWorld = true;
        if (mc.getLevelSource().levelExists(WORLD)) {
            mc.createWorldOpenFlows().loadLevel(mc.screen, WORLD);
            return;
        }
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules,
                WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261121L, REAL_WORLD, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(REAL_WORLD ? WorldPresets.NORMAL : WorldPresets.FLAT).value().createWorldDimensions());
    }

    /** Bytes da pilha de memória ocupados enquanto um dragão é desenhado, como faria outro mod na mesma cadeia. */
    private static int stackPressure;
    private static boolean pressing;
    private static boolean loggedFree;

    @SubscribeEvent
    public static void onRenderDragonPre(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
        if (stackPressure > 0 && event.getEntity() instanceof EntityDragonBase && !pressing) {
            // deixa exatamente stackPressure bytes livres, sobre o que já estiver ocupado
            org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackGet().push();
            int free = stack.getPointer();
            if (!loggedFree) {
                loggedFree = true;
                System.out.println("VITRINE pilha: " + free + " bytes livres antes do dragão; ficam " + stackPressure);
            }
            if (free > stackPressure) {
                stack.nmalloc(free - stackPressure);
            }
            pressing = true;
        }
    }

    @SubscribeEvent
    public static void onRenderDragonPost(net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> event) {
        if (pressing && event.getEntity() instanceof EntityDragonBase) {
            org.lwjgl.system.MemoryStack.stackGet().pop();
            pressing = false;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            createWorldIfNeeded(mc);
            if (mc.screen != null) {
                // "configurações experimentais" / backups: segue em frente
                for (var w : mc.screen.children()) {
                    if (w instanceof net.minecraft.client.gui.components.Button b
                            && b.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                            && (tc.getKey().equals("selectWorld.backupJoinSkipButton") || tc.getKey().equals("gui.proceed"))) {
                        b.onPress();
                        return;
                    }
                }
            }
            return;
        }
        if (busy) {
            return;
        }
        tick++;
        // a janela perdeu o foco: sem isto o menu de pausa cobre as fotos e para o servidor
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) {
            mc.setScreen(null);
        }
        // quem paira na vitrine fica com as asas abertas, no meio da batida
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof EntityDragonBase d && DragonBond.of(d).playing != null) {
                d.setNoAi(false); // idem: para sentar e respirar durante o carinho
            }
            if (e instanceof EntityDragonBase d && camera != null && d.getY() > Y + 1) {
                d.setNoAi(false); // só no cliente: sem IA o Ice and Fire não anima o modelo
                d.hoverProgress = 20F;
                d.flightCycle = 14;
            }
        }
        watchTextures(mc);
        if (tick == 40) {
            mc.options.pauseOnLostFocus = false;
            server(mc, p -> {
                run(p, "gamemode survival");
                run(p, "gamerule doDaylightCycle false");
                run(p, "gamerule doMobSpawning false");
                run(p, "gamerule mobGriefing true");
                run(p, "weather clear");
                p.getAbilities().invulnerable = true;
                p.getAbilities().mayfly = true;
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                clear(p);
            });
        }
        if (tick < START) {
            return;
        }
        if (index >= STEPS.size()) {
            if (tick == stepStart + 10) {
                mc.stop();
            }
            return;
        }
        Step step = STEPS.get(index);
        int phase = tick - stepStart;
        if (phase == 0) {
            mc.options.setCameraType(step.camera() != null ? step.camera() : CameraType.FIRST_PERSON);
            mc.options.fov().set(70);
            mc.options.hideGui = !step.hud();
            server(mc, step.server());
            step.client().run();
        } else if (phase < step.delay()) {
            server(mc, step.everyTick());
        }
        if (step.name().startsWith("golpe_") && phase == step.delay() - 4) {
            mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
        if (phase == step.delay()) {
            Screenshot.grab(mc.gameDirectory, "poisondragons_" + String.format("%02d", index) + "_" + step.name() + ".png",
                    mc.getMainRenderTarget(), c -> {
                    });
        }
        if (phase >= step.delay() + 2) {
            index++;
            stepStart = tick + 1;
        }
    }

    // ------------------------------------------------------------------------------------------------ medição

    private static final int MEASURE_AFTER = 120;
    private static long frameStart;
    private static long allocStart;
    private static int frames;
    private static long cpuNanos;
    private static long allocBytes;
    private static long windowStart;

    /** POISONDRAGONS_PERFIL=1: de 4 em 4 ms, anota onde a thread de render está; no fim da cena, mostra os mais vistos. */
    private static void profile(Thread render, String scene) {
        java.util.Map<String, Integer> self = new java.util.HashMap<>();
        java.util.Map<String, Integer> tree = new java.util.HashMap<>();
        Thread sampler = new Thread(() -> {
            long end = System.nanoTime() + 5_000_000_000L;
            int samples = 0;
            while (System.nanoTime() < end) {
                StackTraceElement[] stack = render.getStackTrace();
                if (stack.length > 0) {
                    samples++;
                    self.merge(stack[0].getClassName() + "." + stack[0].getMethodName(), 1, Integer::sum);
                    java.util.Set<String> seen = new java.util.HashSet<>();
                    for (StackTraceElement e : stack) {
                        if (seen.add(e.getClassName() + "." + e.getMethodName())) {
                            tree.merge(e.getClassName() + "." + e.getMethodName(), 1, Integer::sum);
                        }
                    }
                }
                try {
                    Thread.sleep(4);
                } catch (InterruptedException e) {
                    return;
                }
            }
            int total = samples;
            for (var map : List.of(self, tree)) {
                System.out.println("VITRINE PERFIL " + scene + (map == self ? " (no topo)" : " (na pilha)"));
                map.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(map == self ? 18 : 60)
                        .forEach(e -> System.out.printf("VITRINE PERFIL   %5.1f%% %s%n", 100.0 * e.getValue() / total, e.getKey()));
            }
        }, "vitrine-perfil");
        sampler.setDaemon(true);
        sampler.start();
    }

    /** Tempo da thread de render por quadro, lixo gerado e quadros por segundo nas cenas "medida_". */
    @SubscribeEvent
    public static void onFrame(TickEvent.RenderTickEvent event) {
        if (!ENABLED || index >= STEPS.size() || tick < START || !STEPS.get(index).name().startsWith("medida")) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Step step = STEPS.get(index);
        int phase = tick - stepStart;
        if (phase < 2) {
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
            mc.getWindow().updateVsync(false);
            mc.getWindow().setFramerateLimit(260);
            frames = 0;
            cpuNanos = allocBytes = windowStart = 0;
            return;
        }
        if (phase < MEASURE_AFTER) {
            return;
        }
        var threads = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory.getThreadMXBean();
        if (event.phase == TickEvent.Phase.START) {
            frameStart = System.nanoTime();
            allocStart = threads.getThreadAllocatedBytes(Thread.currentThread().getId());
            if (windowStart == 0) {
                windowStart = frameStart;
                if (System.getenv("POISONDRAGONS_PERFIL") != null) {
                    profile(Thread.currentThread(), step.name());
                }
            }
        } else if (frameStart != 0) {
            cpuNanos += System.nanoTime() - frameStart;
            allocBytes += threads.getThreadAllocatedBytes(Thread.currentThread().getId()) - allocStart;
            frames++;
            if (phase >= step.delay() - 4 && windowStart > 0) { // folga: um quadro lento pula tiques
                double seconds = (System.nanoTime() - windowStart) / 1.0E9;
                System.out.printf("VITRINE MEDIDA %s: %.2f ms por quadro, %.0f quadros/s, %.2f MB de lixo por quadro (%d quadros)%n", step.name(),
                        cpuNanos / 1.0E6 / frames, frames / seconds, allocBytes / 1048576.0 / frames, frames);
                windowStart = -1;
            }
        }
    }

    /** Grade com todos os itens do mod (em escala 1,5x) para conferir as texturas de uma vez. */
    /** Quantos blocos desse tipo há em volta. */
    private static int count(ServerPlayer p, BlockPos center, net.minecraft.world.level.block.Block block) {
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-34, -45, -34), center.offset(34, 45, 34))) {
            n += p.serverLevel().getBlockState(pos).is(block) ? 1 : 0;
        }
        return n;
    }

    /** Tela vazia que pausa o jogo: os dragões ficam exatamente na mesma pose. */
    private static final class Frozen extends Screen {
        Frozen() {
            super(Component.empty());
        }

        @Override
        public boolean isPauseScreen() {
            return true;
        }

        @Override
        public void render(@org.jetbrains.annotations.NotNull net.minecraft.client.gui.GuiGraphics g, int x, int y, float partial) {
        }
    }

    private static void keepSmallFaces(boolean keep) {
        try {
            var field = Class.forName("com.glitchcat.poisondragons.client.render.mutation.DragonMesh").getDeclaredField("keepSmallFaces");
            field.setAccessible(true);
            field.setBoolean(null, keep);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static final class IconGrid extends Screen {
        IconGrid() {
            super(Component.literal("Poison Dragons"));
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            g.fill(0, 0, width, height, 0xFF2B2F26);
            int cols = Math.max(1, (width - 20) / 27);
            int i = 0;
            for (var item : PDItems.ITEMS.getEntries()) {
                int x = 10 + (i % cols) * 27;
                int y = 10 + (i / cols) * 27;
                g.pose().pushPose();
                g.pose().translate(x, y, 0);
                g.pose().scale(1.5F, 1.5F, 1F);
                g.renderItem(new ItemStack(item.get()), 0, 0);
                g.pose().popPose();
                i++;
            }
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
