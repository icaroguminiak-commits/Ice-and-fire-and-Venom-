package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.api.event.DragonFireDamageWorldEvent;
import com.github.alexthe666.iceandfire.block.IDragonProof;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SpreadingSnowyDirtBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/**
 * O que o sopro e as cargas do dragão de veneno fazem no mundo — o equivalente venenoso do
 * {@code IafDragonDestructionManager} do Ice and Fire:
 * <ul>
 *     <li>dispara o {@link DragonFireDamageWorldEvent} do Ice and Fire (compatibilidade com proteções de terreno);</li>
 *     <li>dano {@code poisondragons:dragon_poison} + Peçonha Dracônica nas criaturas atingidas;</li>
 *     <li>contamina terra/grama/pedra ({@code blighted_*}) e mata plantas, respeitando {@link IDragonProof},
 *     {@code mobGriefing} e a configuração de griefing dos dragões;</li>
 *     <li>deixa nuvens de peçonha persistentes (com limite para o jato não criar centenas de nuvens);</li>
 * </ul>
 */
public final class PoisonBreathEffects {
    /** Tag de entidade das nuvens criadas pelo dragão; o ovo de veneno reconhece essas nuvens para chocar mais rápido. */
    public static final String VENOM_CLOUD_TAG = "poisondragons.venom_cloud";
    /** Cor das nuvens de peçonha (verde-amarelado, igual ao efeito). */
    public static final int VENOM_CLOUD_COLOR = 0xB5D63A;

    /** Raio (blocos) em que já existir uma nuvem de peçonha impede o sopro de criar outra. */
    private static final double CLOUD_SPACING = 2.5D;
    /** Máximo de nuvens de peçonha perto de um impacto do sopro. */
    private static final int MAX_NEARBY_CLOUDS = 8;
    private static final double NEARBY_CLOUD_RANGE = 24.0D;

    private PoisonBreathEffects() {
    }

    // ------------------------------------------------------------------------------------------------------------
    // Sopro (jato contínuo)
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Um tique do jato de gás atingindo {@code impact} (chamado no servidor a cada tique em que o jato encosta num
     * bloco ou no alvo). Área e dano crescem com o estágio, como no Ice and Fire.
     */
    public static void breathImpact(Level level, Vec3 impact, EntityDragonBase dragon) {
        BlockPos center = BlockPos.containing(impact);
        if (level.isClientSide || postWorldDamageEvent(dragon, center)) {
            return;
        }
        RandomSource random = dragon.getRandom();
        int stage = dragon.getDragonStage();
        boolean blight = canBlight(level, dragon);
        double damageRadius;
        boolean hitForge;
        if (stage <= 3) {
            damageRadius = 3.5D;
            hitForge = affectBlocks(level, dragon, center, 1, blight, false, pos -> random.nextBoolean());
        } else {
            int radius = stage == 4 ? 2 : 3;
            float f = radius + 0.5F;
            float ff = f * f;
            damageRadius = 2.5D + f * 1.2D;
            hitForge = affectBlocks(level, dragon, center, radius, blight, true, pos -> {
                double dist = center.distSqr(pos);
                return dist <= ff && random.nextFloat() > dist / ff;
            });
        }

        int venomDuration = PDConfig.VENOM_DURATION_PER_STAGE.get() * stage;
        int amplifier = venomAmplifier(stage);
        float damage = (float) (PDConfig.BREATH_DAMAGE.get() * stage);
        hurtArea(level, dragon, new AABB(center).inflate(damageRadius), damage, venomDuration, amplifier);

        // a forja não deve virar um pântano de nuvens: só deixa nuvem quando o jato acerta o terreno/alvo
        if (!hitForge && PDConfig.BREATH_LEAVES_CLOUDS.get() && random.nextInt(4) == 0) {
            Vec3 cloudPos = groundBelow(level, impact);
            if (canPlaceBreathCloud(level, cloudPos)) {
                float radius = 1.5F + stage * 0.3F;
                spawnVenomCloud(level, cloudPos, dragon, radius, 60 + stage * 20, venomDuration / 2, amplifier);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Carga (bola de peçonha)
    // ------------------------------------------------------------------------------------------------------------

    /** A bola de peçonha estourou em {@code impact}: contamina uma área maior, envenena tudo em volta e deixa uma nuvem grande. */
    public static void chargeImpact(Level level, Vec3 impact, EntityDragonBase dragon) {
        BlockPos center = BlockPos.containing(impact);
        if (level.isClientSide || postWorldDamageEvent(dragon, center)) {
            return;
        }
        RandomSource random = dragon.getRandom();
        int stage = dragon.getDragonStage();
        int radius = stage <= 3 ? 2 : (stage == 4 ? 3 : 4);
        float f = radius + 0.5F;
        float ff = f * f;
        affectBlocks(level, dragon, center, radius, canBlight(level, dragon), stage >= 4, pos -> {
            double dist = center.distSqr(pos);
            return dist <= ff && random.nextFloat() * 1.5F > dist / ff;
        });

        int venomDuration = PDConfig.VENOM_DURATION_PER_STAGE.get() * stage * 3 / 2;
        int amplifier = venomAmplifier(stage) + 1;
        float damage = Math.max(1, stage - 1) * 2.0F;
        hurtArea(level, dragon, new AABB(center).inflate(radius + 1), damage, venomDuration, amplifier);

        if (PDConfig.BREATH_LEAVES_CLOUDS.get()) {
            float cloudRadius = 2.5F + stage * 0.5F;
            spawnVenomCloud(level, groundBelow(level, impact), dragon, cloudRadius, 200 + stage * 40, venomDuration / 2, amplifier);
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Blocos
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Percorre o cubo de raio {@code radius} em volta de {@code center}: os blocos sorteados por {@code chance} são
     * contaminados (se {@code blight}). A forja é alimentada antes, em {@code EntityElementalDragon}.
     *
     * @return sempre false (a assinatura ficou de quando a forja era tratada aqui)
     */
    private static boolean affectBlocks(Level level, EntityDragonBase dragon, BlockPos center, int radius, boolean blight,
                                        boolean dissolveWeak, Predicate<BlockPos> chance) {
        boolean hitForge = false;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (blight && chance.test(pos)) {
                blightBlock(level, dragon, pos.immutable(), dissolveWeak);
            }
        }
        return hitForge;
    }

    private static void blightBlock(Level level, EntityDragonBase dragon, BlockPos pos, boolean dissolveWeak) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getBlock() instanceof IDragonProof || !DragonUtils.canDragonBreak(state, dragon)) {
            return;
        }
        Block target = blightTarget(state);
        if (target != null) {
            level.setBlockAndUpdate(pos, target == Blocks.AIR ? Blocks.AIR.defaultBlockState() : withRevert(target.defaultBlockState()));
        } else if (dissolveWeak && isWeak(level, pos, state) && dragon.getRandom().nextInt(4) == 0) {
            // estágio 4+: o ácido dissolve blocos frágeis (vidro, lã, gelo...), sem drop
            level.destroyBlock(pos, false, dragon);
        }
    }

    /**
     * Em que bloco o veneno transforma {@code state}: {@code blighted_*}, {@link Blocks#AIR} (plantas mortas) ou
     * {@code null} (não muda). Lama e raízes lamacentas ficam intactas (é onde os ovos de veneno chocam).
     */
    @Nullable
    public static Block blightTarget(BlockState state) {
        if (isBlighted(state) || state.is(PDBlocks.POISON_LILY.get()) || state.is(Blocks.MUD) || state.is(Blocks.MUDDY_MANGROVE_ROOTS)) {
            return null;
        }
        if (state.getBlock() instanceof SpreadingSnowyDirtBlock || state.is(Blocks.GRASS_BLOCK)) {
            return PDBlocks.BLIGHTED_GRASS.get();
        }
        if (state.is(Blocks.DIRT_PATH)) {
            return PDBlocks.BLIGHTED_DIRT_PATH.get();
        }
        if (state.is(Tags.Blocks.GRAVEL)) {
            return PDBlocks.BLIGHTED_GRAVEL.get();
        }
        if (state.is(BlockTags.DIRT)) {
            return PDBlocks.BLIGHTED_DIRT.get();
        }
        if (state.is(Tags.Blocks.COBBLESTONE)) {
            return PDBlocks.BLIGHTED_COBBLESTONE.get();
        }
        if (state.is(Tags.Blocks.STONE) || state.is(BlockTags.BASE_STONE_OVERWORLD)) {
            return PDBlocks.BLIGHTED_STONE.get();
        }
        if (isPlant(state)) {
            return Blocks.AIR;
        }
        return null;
    }

    /** Plantas que o veneno mata (o musgo resiste: é berço dos ovos). */
    public static boolean isPlant(BlockState state) {
        return state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS)
                || state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.VINE) || state.is(Blocks.LILY_PAD) || state.is(Blocks.SUGAR_CANE) || state.is(Blocks.SNOW);
    }

    /** Um dos blocos {@code blighted_*}. */
    public static boolean isBlighted(BlockState state) {
        return state.is(PDBlocks.BLIGHTED_GRASS.get()) || state.is(PDBlocks.BLIGHTED_DIRT.get()) || state.is(PDBlocks.BLIGHTED_DIRT_PATH.get())
                || state.is(PDBlocks.BLIGHTED_GRAVEL.get()) || state.is(PDBlocks.BLIGHTED_STONE.get()) || state.is(PDBlocks.BLIGHTED_COBBLESTONE.get());
    }

    private static boolean isWeak(Level level, BlockPos pos, BlockState state) {
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0.0F && hardness <= 0.6F && !state.hasBlockEntity() && state.getFluidState().isEmpty()
                && !state.is(BlockTags.DIRT) && !state.is(BlockTags.SAND) && !state.is(Tags.Blocks.GRAVEL);
    }

    /**
     * Como o Ice and Fire faz com os blocos queimados/congelados pelo sopro: se o bloco contaminado tiver a propriedade
     * {@code revert}/{@code reverts}, liga-a para que ele volte ao normal com o tempo.
     */
    private static BlockState withRevert(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof BooleanProperty bool && (bool.getName().equals("revert") || bool.getName().equals("reverts"))) {
                return state.setValue(bool, true);
            }
        }
        return state;
    }

    private static boolean canBlight(Level level, EntityDragonBase dragon) {
        return PDConfig.BREATH_BLIGHTS_BLOCKS.get() && DragonUtils.canGrief(dragon) && ForgeEventFactory.getMobGriefingEvent(level, dragon);
    }

    private static boolean postWorldDamageEvent(EntityDragonBase dragon, BlockPos center) {
        return MinecraftForge.EVENT_BUS.post(new DragonFireDamageWorldEvent(dragon, center.getX(), center.getY(), center.getZ()));
    }

    // ------------------------------------------------------------------------------------------------------------
    // Criaturas
    // ------------------------------------------------------------------------------------------------------------

    /** Fonte de dano do sopro/carga: direto = {@code direct} (dragão ou carga), causador = quem monta o dragão ou o próprio dragão. */
    public static DamageSource poisonDamage(Level level, Entity direct, EntityDragonBase dragon) {
        Player rider = dragon.getRidingPlayer();
        return PDDamageTypes.source(level, PDDamageTypes.DRAGON_POISON, direct, rider != null ? rider : dragon);
    }

    /** Amplificador da Peçonha Dracônica pelo estágio (1-2: I, 3-4: II, 5: III). */
    public static int venomAmplifier(int stage) {
        return Math.max(0, (stage - 1) / 2);
    }

    public static void applyVenom(LivingEntity target, @Nullable Entity source, int duration, int amplifier) {
        if (duration > 0) {
            target.addEffect(new MobEffectInstance(PDEffects.DRAGON_VENOM.get(), duration, amplifier), source);
        }
    }

    private static void hurtArea(Level level, EntityDragonBase dragon, AABB area, float damage, int venomDuration, int amplifier) {
        DamageSource source = poisonDamage(level, dragon, dragon);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (dragon.is(target) || DragonUtils.onSameTeam(dragon, target) || !dragon.hasLineOfSight(target)) {
                continue;
            }
            target.hurt(source, damage);
            applyVenom(target, dragon, venomDuration, amplifier);
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Nuvens de peçonha
    // ------------------------------------------------------------------------------------------------------------

    /** Cria uma nuvem de Peçonha Dracônica persistente (marcada com {@link #VENOM_CLOUD_TAG}). */
    public static AreaEffectCloud spawnVenomCloud(Level level, Vec3 pos, @Nullable LivingEntity owner, float radius, int duration,
                                                  int venomDuration, int amplifier) {
        AreaEffectCloud cloud = new AreaEffectCloud(level, pos.x, pos.y, pos.z);
        if (owner != null) {
            cloud.setOwner(owner);
        }
        cloud.setRadius(radius);
        cloud.setRadiusOnUse(-0.1F);
        cloud.setWaitTime(5);
        cloud.setDuration(duration);
        cloud.setRadiusPerTick(-radius / duration * 0.5F);
        cloud.setFixedColor(VENOM_CLOUD_COLOR);
        cloud.addEffect(new MobEffectInstance(PDEffects.DRAGON_VENOM.get(), Math.max(20, venomDuration), amplifier));
        cloud.addTag(VENOM_CLOUD_TAG);
        level.addFreshEntity(cloud);
        return cloud;
    }

    /** Limite das nuvens do jato: nenhuma nuvem de peçonha encostada e poucas na região. */
    private static boolean canPlaceBreathCloud(Level level, Vec3 pos) {
        AABB nearby = new AABB(pos, pos).inflate(NEARBY_CLOUD_RANGE);
        int count = 0;
        for (AreaEffectCloud cloud : level.getEntitiesOfClass(AreaEffectCloud.class, nearby, c -> c.getTags().contains(VENOM_CLOUD_TAG))) {
            if (cloud.position().distanceToSqr(pos) < CLOUD_SPACING * CLOUD_SPACING || ++count >= MAX_NEARBY_CLOUDS) {
                return false;
            }
        }
        return true;
    }

    /** Se a nuvem aplica veneno ou Peçonha Dracônica (as do dragão, poções persistentes de veneno, nuvens de comandos/mods). */
    public static boolean isPoisonCloud(AreaEffectCloud cloud) {
        if (cloud.getTags().contains(VENOM_CLOUD_TAG)) {
            return true;
        }
        for (MobEffectInstance effect : cloud.getPotion().getEffects()) {
            if (PoisonDragonEvents.isPoisonEffect(effect.getEffect())) {
                return true;
            }
        }
        // efeitos avulsos (addEffect) não têm getter público: lê do NBT da nuvem
        ListTag effects = cloud.saveWithoutId(new CompoundTag()).getList("Effects", Tag.TAG_COMPOUND);
        for (int i = 0; i < effects.size(); i++) {
            MobEffectInstance effect = MobEffectInstance.load(effects.getCompound(i));
            if (effect != null && PoisonDragonEvents.isPoisonEffect(effect.getEffect())) {
                return true;
            }
        }
        return false;
    }

    /** Desce (ou sobe, se estiver dentro de um bloco) até a superfície, para a nuvem ficar no chão onde as criaturas pisam. */
    private static Vec3 groundBelow(Level level, Vec3 impact) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(impact).mutable();
        for (int i = 0; i < 3 && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty(); i++) {
            pos.move(0, 1, 0);
        }
        for (int i = 0; i < 4 && level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()
                && pos.getY() > level.getMinBuildHeight(); i++) {
            pos.move(0, -1, 0);
        }
        return new Vec3(impact.x, pos.getY(), impact.z);
    }
}
