package com.glitchcat.poisondragons.registry;

import com.glitchcat.poisondragons.entity.EntityEctoplasmShot;
import com.glitchcat.poisondragons.transcend.EntityAscendedShot;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.github.alexthe666.iceandfire.entity.EntityDragonSkull;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityPoisonDragon;
import com.glitchcat.poisondragons.entity.EntityPoisonDragonCharge;
import com.glitchcat.poisondragons.entity.EntityPoisonDragonEgg;
import com.glitchcat.poisondragons.entity.EntitySculkDragon;
import com.glitchcat.poisondragons.entity.EntitySculkDragonEgg;
import com.glitchcat.poisondragons.entity.EntityModDragonSkull;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.glitchcat.poisondragons.entity.EntityWaterDragon;
import com.glitchcat.poisondragons.entity.EntityWaterDragonEgg;
import com.glitchcat.poisondragons.entity.EntityBacteriaDragon;
import com.glitchcat.poisondragons.entity.EntityBacteriaDragonEgg;
import com.glitchcat.poisondragons.entity.EntityGhostDragon;
import com.glitchcat.poisondragons.entity.EntityGhostDragonEgg;
import com.glitchcat.poisondragons.entity.EntityWindDragon;
import com.glitchcat.poisondragons.entity.EntityWindDragonEgg;
import com.glitchcat.poisondragons.entity.EntityEndDragon;
import com.glitchcat.poisondragons.entity.EntityEndDragonEgg;

/** Entidades. Os nomes são contrato (texturas, textos e saves usam). */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PDEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, PoisonDragons.MOD_ID);

    public static final RegistryObject<EntityType<EntityPoisonDragon>> POISON_DRAGON = ENTITIES.register("poison_dragon",
            () -> EntityType.Builder.<EntityPoisonDragon>of(EntityPoisonDragon::new, MobCategory.CREATURE)
                    .sized(0.78F, 1.2F).setTrackingRange(256).clientTrackingRange(10).build("poison_dragon"));

    public static final RegistryObject<EntityType<EntityPoisonDragonEgg>> POISON_DRAGON_EGG = ENTITIES.register("poison_dragon_egg",
            () -> EntityType.Builder.<EntityPoisonDragonEgg>of(EntityPoisonDragonEgg::new, MobCategory.MISC)
                    .sized(0.45F, 0.55F).build("poison_dragon_egg"));

    public static final RegistryObject<EntityType<EntityPoisonDragonCharge>> POISON_DRAGON_CHARGE = ENTITIES.register("poison_dragon_charge",
            () -> EntityType.Builder.<EntityPoisonDragonCharge>of(EntityPoisonDragonCharge::new, MobCategory.MISC)
                    .sized(0.9F, 0.9F).clientTrackingRange(8).updateInterval(1).build("poison_dragon_charge"));

    public static final RegistryObject<EntityType<EntityModDragonSkull>> POISON_DRAGON_SKULL = ENTITIES.register("poison_dragon_skull",
            () -> EntityType.Builder.<EntityModDragonSkull>of(EntityModDragonSkull::new, MobCategory.MISC)
                    .sized(0.9F, 0.65F).build("poison_dragon_skull"));

    public static final RegistryObject<EntityType<EntitySculkDragon>> SCULK_DRAGON = ENTITIES.register("sculk_dragon",
            () -> EntityType.Builder.<EntitySculkDragon>of(EntitySculkDragon::new, MobCategory.CREATURE)
                    .sized(0.78F, 1.2F).setTrackingRange(256).clientTrackingRange(10).build("sculk_dragon"));

    public static final RegistryObject<EntityType<EntitySculkDragonEgg>> SCULK_DRAGON_EGG = ENTITIES.register("sculk_dragon_egg",
            () -> EntityType.Builder.<EntitySculkDragonEgg>of(EntitySculkDragonEgg::new, MobCategory.MISC)
                    .sized(0.45F, 0.55F).build("sculk_dragon_egg"));

    public static final RegistryObject<EntityType<EntityModDragonSkull>> SCULK_DRAGON_SKULL = ENTITIES.register("sculk_dragon_skull",
            () -> EntityType.Builder.<EntityModDragonSkull>of(EntityModDragonSkull::new, MobCategory.MISC)
                    .sized(0.9F, 0.65F).build("sculk_dragon_skull"));

    public static final RegistryObject<EntityType<EntityWaterDragon>> WATER_DRAGON = ENTITIES.register("water_dragon",
            () -> EntityType.Builder.<EntityWaterDragon>of(EntityWaterDragon::new, MobCategory.CREATURE)
                    .sized(0.78F, 1.2F).setTrackingRange(256).clientTrackingRange(10).build("water_dragon"));
    public static final RegistryObject<EntityType<EntityWaterDragonEgg>> WATER_DRAGON_EGG = ENTITIES.register("water_dragon_egg",
            () -> EntityType.Builder.<EntityWaterDragonEgg>of(EntityWaterDragonEgg::new, MobCategory.MISC)
                    .sized(0.45F, 0.55F).build("water_dragon_egg"));
    public static final RegistryObject<EntityType<EntityModDragonSkull>> WATER_DRAGON_SKULL = ENTITIES.register("water_dragon_skull",
            () -> EntityType.Builder.<EntityModDragonSkull>of(EntityModDragonSkull::new, MobCategory.MISC)
                    .sized(0.9F, 0.65F).build("water_dragon_skull"));

    public static final RegistryObject<EntityType<EntityBacteriaDragon>> BACTERIA_DRAGON = ENTITIES.register("bacteria_dragon",
            () -> EntityType.Builder.<EntityBacteriaDragon>of(EntityBacteriaDragon::new, MobCategory.CREATURE)
                    .sized(0.78F, 1.2F).setTrackingRange(256).clientTrackingRange(10).build("bacteria_dragon"));
    public static final RegistryObject<EntityType<EntityBacteriaDragonEgg>> BACTERIA_DRAGON_EGG = ENTITIES.register("bacteria_dragon_egg",
            () -> EntityType.Builder.<EntityBacteriaDragonEgg>of(EntityBacteriaDragonEgg::new, MobCategory.MISC)
                    .sized(0.45F, 0.55F).build("bacteria_dragon_egg"));
    public static final RegistryObject<EntityType<EntityModDragonSkull>> BACTERIA_DRAGON_SKULL = ENTITIES.register("bacteria_dragon_skull",
            () -> EntityType.Builder.<EntityModDragonSkull>of(EntityModDragonSkull::new, MobCategory.MISC)
                    .sized(0.9F, 0.65F).build("bacteria_dragon_skull"));

    public static final RegistryObject<EntityType<EntityGhostDragon>> GHOST_DRAGON = ENTITIES.register("ghost_dragon",
            () -> EntityType.Builder.<EntityGhostDragon>of(EntityGhostDragon::new, MobCategory.CREATURE)
                    .sized(0.78F, 1.2F).setTrackingRange(256).clientTrackingRange(10).build("ghost_dragon"));
    public static final RegistryObject<EntityType<EntityGhostDragonEgg>> GHOST_DRAGON_EGG = ENTITIES.register("ghost_dragon_egg",
            () -> EntityType.Builder.<EntityGhostDragonEgg>of(EntityGhostDragonEgg::new, MobCategory.MISC)
                    .sized(0.45F, 0.55F).build("ghost_dragon_egg"));
    public static final RegistryObject<EntityType<EntityModDragonSkull>> GHOST_DRAGON_SKULL = ENTITIES.register("ghost_dragon_skull",
            () -> EntityType.Builder.<EntityModDragonSkull>of(EntityModDragonSkull::new, MobCategory.MISC)
                    .sized(0.9F, 0.65F).build("ghost_dragon_skull"));

    /** Tiro de ectoplasma: em voo é pequeno; quem mede o alcance é a explosão. */
    public static final RegistryObject<EntityType<EntityEctoplasmShot>> ECTOPLASM_SHOT = ENTITIES.register("ectoplasm_shot",
            () -> EntityType.Builder.<EntityEctoplasmShot>of(EntityEctoplasmShot::new, MobCategory.MISC)
                    .sized(0.7F, 0.7F).clientTrackingRange(8).updateInterval(2).fireImmune().build("ectoplasm_shot"));

    /** Ataque carregado das formas transcendidas (e o desenho do Cero). */
    public static final RegistryObject<EntityType<EntityAscendedShot>> ASCENDED_SHOT = ENTITIES.register("ascended_shot",
            () -> EntityType.Builder.<EntityAscendedShot>of(EntityAscendedShot::new, MobCategory.MISC)
                    .sized(0.9F, 0.9F).clientTrackingRange(10).updateInterval(2).fireImmune().build("ascended_shot"));

    /** Sombra do Dragão do Vazio: dura meio minuto e não vai para o save. */
    public static final RegistryObject<EntityType<com.glitchcat.poisondragons.transcend.EntityVoidShade>> VOID_SHADE = ENTITIES.register("void_shade",
            () -> EntityType.Builder.<com.glitchcat.poisondragons.transcend.EntityVoidShade>of(com.glitchcat.poisondragons.transcend.EntityVoidShade::new, MobCategory.MISC)
                    .sized(0.7F, 1.6F).clientTrackingRange(8).updateInterval(2).fireImmune().noSave().build("void_shade"));

    public static final RegistryObject<EntityType<EntityWindDragon>> WIND_DRAGON = ENTITIES.register("wind_dragon",
            () -> EntityType.Builder.<EntityWindDragon>of(EntityWindDragon::new, MobCategory.CREATURE)
                    .sized(0.78F, 1.2F).setTrackingRange(256).clientTrackingRange(10).build("wind_dragon"));
    public static final RegistryObject<EntityType<EntityWindDragonEgg>> WIND_DRAGON_EGG = ENTITIES.register("wind_dragon_egg",
            () -> EntityType.Builder.<EntityWindDragonEgg>of(EntityWindDragonEgg::new, MobCategory.MISC)
                    .sized(0.45F, 0.55F).build("wind_dragon_egg"));
    public static final RegistryObject<EntityType<EntityModDragonSkull>> WIND_DRAGON_SKULL = ENTITIES.register("wind_dragon_skull",
            () -> EntityType.Builder.<EntityModDragonSkull>of(EntityModDragonSkull::new, MobCategory.MISC)
                    .sized(0.9F, 0.65F).build("wind_dragon_skull"));

    public static final RegistryObject<EntityType<EntityEndDragon>> END_DRAGON = ENTITIES.register("end_dragon",
            () -> EntityType.Builder.<EntityEndDragon>of(EntityEndDragon::new, MobCategory.CREATURE)
                    .sized(0.78F, 1.2F).setTrackingRange(256).clientTrackingRange(10).build("end_dragon"));
    public static final RegistryObject<EntityType<EntityEndDragonEgg>> END_DRAGON_EGG = ENTITIES.register("end_dragon_egg",
            () -> EntityType.Builder.<EntityEndDragonEgg>of(EntityEndDragonEgg::new, MobCategory.MISC)
                    .sized(0.45F, 0.55F).build("end_dragon_egg"));
    public static final RegistryObject<EntityType<EntityModDragonSkull>> END_DRAGON_SKULL = ENTITIES.register("end_dragon_skull",
            () -> EntityType.Builder.<EntityModDragonSkull>of(EntityModDragonSkull::new, MobCategory.MISC)
                    .sized(0.9F, 0.65F).build("end_dragon_skull"));

    private PDEntities() {
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(VOID_SHADE.get(), com.glitchcat.poisondragons.transcend.EntityVoidShade.attributes().build());
        event.put(POISON_DRAGON.get(), EntityDragonBase.bakeAttributes().build());
        event.put(POISON_DRAGON_EGG.get(), EntityDragonEgg.bakeAttributes().build());
        event.put(POISON_DRAGON_SKULL.get(), EntityDragonSkull.bakeAttributes().build());
        event.put(SCULK_DRAGON.get(), EntityDragonBase.bakeAttributes().build());
        event.put(SCULK_DRAGON_EGG.get(), EntityDragonEgg.bakeAttributes().build());
        event.put(SCULK_DRAGON_SKULL.get(), EntityDragonSkull.bakeAttributes().build());
        event.put(WATER_DRAGON.get(), EntityDragonBase.bakeAttributes().build());
        event.put(WATER_DRAGON_EGG.get(), EntityDragonEgg.bakeAttributes().build());
        event.put(WATER_DRAGON_SKULL.get(), EntityDragonSkull.bakeAttributes().build());
        event.put(BACTERIA_DRAGON.get(), EntityDragonBase.bakeAttributes().build());
        event.put(BACTERIA_DRAGON_EGG.get(), EntityDragonEgg.bakeAttributes().build());
        event.put(BACTERIA_DRAGON_SKULL.get(), EntityDragonSkull.bakeAttributes().build());
        event.put(GHOST_DRAGON.get(), EntityDragonBase.bakeAttributes().build());
        event.put(GHOST_DRAGON_EGG.get(), EntityDragonEgg.bakeAttributes().build());
        event.put(GHOST_DRAGON_SKULL.get(), EntityDragonSkull.bakeAttributes().build());
        event.put(WIND_DRAGON.get(), EntityDragonBase.bakeAttributes().build());
        event.put(WIND_DRAGON_EGG.get(), EntityDragonEgg.bakeAttributes().build());
        event.put(WIND_DRAGON_SKULL.get(), EntityDragonSkull.bakeAttributes().build());
        event.put(END_DRAGON.get(), EntityDragonBase.bakeAttributes().build());
        event.put(END_DRAGON_EGG.get(), EntityDragonEgg.bakeAttributes().build());
        event.put(END_DRAGON_SKULL.get(), EntityDragonSkull.bakeAttributes().build());
    }
}
