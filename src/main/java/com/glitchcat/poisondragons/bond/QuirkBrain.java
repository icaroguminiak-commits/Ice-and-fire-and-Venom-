package com.glitchcat.poisondragons.bond;

import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.HomePosition;
import com.github.alexthe666.iceandfire.api.FoodUtils;
import com.glitchcat.poisondragons.PDConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Conduz as manias ({@link Quirk}) de um dragão domesticado, no servidor. Pensa a cada dois segundos e só procura em volta o que
 * a mania dele pede. Carinho, briga, sela e as ordens do dono vêm sempre antes: sentado ou seguindo, o dragão obedece, e o
 * lar marcado com o cajado do Ice and Fire nunca é trocado pelo ninho.
 */
public final class QuirkBrain {
    /** Até onde da cama do dono o ninho pode ficar. */
    public static final int NEST_RANGE = 125;
    private static final int NEST_MIN = 14;
    /** O ninho para o qual ele leva o dono fica mais perto: é onde os dois vão dormir. */
    private static final int CUDDLE_RANGE = 48;
    private static final double TERRITORY = 24.0;
    private static final int THINK = 40;

    /** O que ele está indo fazer. */
    public enum Task {
        NONE, WAIT, BUDDY, NEST, HIDE, EXPLORE, EAT
    }

    private final EntityDragonBase dragon;
    private final DragonBond bond;

    private Task task = Task.NONE;
    private Vec3 goal = Vec3.ZERO;
    private int ticks;
    private boolean arrived;
    @Nullable
    private ItemEntity food;

    // relógio do mundo; os salvos continuam valendo depois de sair do jogo
    private long nextNap;
    private long napUntil;
    private long nextTrip;
    private long nextWarn;
    private long nextHelp;
    private long nextHide;
    private long nextNest;
    private long nextBuddy;
    private long nextTogether;
    private long nextWhine;
    @Nullable
    private BlockPos nest;
    private boolean nestBuilt;
    @Nullable
    private UUID buddy;
    @Nullable
    private Vec3 ownerSpot;
    /** O dono na boca, a caminho do ninho. */
    @Nullable
    private Haul haul;
    /** Quem feriu o dono, e até quando o protetor vai atrás. */
    @Nullable
    private LivingEntity foe;
    private long foeUntil;
    /** A última noite (dia do mundo) em que quis levá-lo. */
    private long carriedNight = -1;

    QuirkBrain(EntityDragonBase dragon, DragonBond bond) {
        this.dragon = dragon;
        this.bond = bond;
    }

    public void load(CompoundTag t) {
        this.nest = t.contains("Nest") ? BlockPos.of(t.getLong("Nest")) : null;
        this.nestBuilt = t.getBoolean("NestBuilt");
        this.buddy = t.hasUUID("Buddy") ? t.getUUID("Buddy") : null;
        this.nextNest = t.getLong("NextNest");
        this.nextTrip = t.getLong("NextTrip");
        this.nextNap = t.getLong("NextNap");
        this.carriedNight = t.contains("CarriedNight") ? t.getLong("CarriedNight") : -1;
        this.ownerSpot = t.contains("SpotX") ? new Vec3(t.getDouble("SpotX"), t.getDouble("SpotY"), t.getDouble("SpotZ")) : null;
    }

    void save(CompoundTag t) {
        if (this.nest != null) {
            t.putLong("Nest", this.nest.asLong());
            t.putBoolean("NestBuilt", this.nestBuilt);
        }
        if (this.buddy != null) {
            t.putUUID("Buddy", this.buddy);
        }
        t.putLong("NextNest", this.nextNest);
        t.putLong("NextTrip", this.nextTrip);
        t.putLong("NextNap", this.nextNap);
        t.putLong("CarriedNight", this.carriedNight);
        if (this.ownerSpot != null) {
            t.putDouble("SpotX", this.ownerSpot.x);
            t.putDouble("SpotY", this.ownerSpot.y);
            t.putDouble("SpotZ", this.ownerSpot.z);
        }
    }

    /** Dono novo: o que era da vida antiga não vale mais. */
    void forget() {
        this.done();
        if (this.carrying()) {
            this.haul.owner.stopRiding();
        }
        this.carriedNight = -1;
        this.nest = null;
        this.nestBuilt = false;
        this.buddy = null;
        this.ownerSpot = null;
        this.napUntil = 0;
    }

    public Task task() {
        return this.task;
    }

    public boolean moving() {
        return this.task != Task.NONE || this.haul != null;
    }

    @Nullable
    Haul haul() {
        return this.haul;
    }

    /** Com o dono na boca: ele é carga, e não quem pilota. */
    public boolean carrying() {
        return this.haul != null && !this.haul.fetching;
    }

    /** Voando para buscar o dono ou com ele na boca, por conta própria. */
    public boolean steering() {
        return this.haul != null && this.haul.airborne();
    }

    @Nullable
    public BlockPos nest() {
        return this.nest;
    }

    @Nullable
    public UUID buddy() {
        return this.buddy;
    }

    /** No meio de um cochilo: o Ice and Fire o trata como se fosse noite. */
    public boolean napping() {
        return this.napUntil > this.now();
    }

    private long now() {
        return this.dragon.level().getGameTime();
    }

    private boolean has(Quirk q) {
        return this.bond.personality().has(q);
    }

    // ------------------------------------------------------------------------------------------------ pensar

    void tick() {
        if (this.dragon.getTarget() != null && !this.dragon.getTarget().isAlive()) {
            this.dragon.setTarget(null); // o Ice and Fire pode guardar um alvo já morto, e com alvo ele não se deita nem brinca
        }
        if (this.haul != null) {
            Haul now = this.haul;
            if (now.tick()) {
                this.haul = null;
                this.bond.save();
            }
            return;
        }
        if (this.napUntil != 0) {
            this.nap();
        }
        if (this.task != Task.NONE) {
            this.act();
        } else if ((this.dragon.tickCount + this.dragon.getId()) % THINK == 0 && PDConfig.DRAGON_QUIRKS.get()) {
            this.think();
        }
    }

    private void think() {
        if (!this.dragon.isAlive() || this.dragon.isModelDead() || this.dragon.isNoAi() || !this.dragon.getPassengers().isEmpty() || this.dragon.isPassenger()) {
            return;
        }
        ServerPlayer owner = this.dragon.getOwner() instanceof ServerPlayer p && p.level() == this.dragon.level() && p.isAlive() && !p.isSpectator() ? p : null;
        List<Quirk> quirks = this.bond.personality().quirks();
        if (this.foe != null) {
            this.pursue(owner);
        }
        if (quirks.contains(Quirk.PROTECTIVE) && owner != null && this.protect(owner)) {
            return;
        }
        if (quirks.contains(Quirk.HOMESICK) && owner != null && owner.distanceToSqr(this.dragon) < 32 * 32) {
            this.ownerSpot = owner.position();
        }
        if (this.bond.brain().busy() || this.dragon.getTarget() != null || this.dragon.isSleeping() || this.dragon.isOrderedToSit() || this.dragon.isInLove()
                || this.dragon.isFuelingForge() || this.dragon.isLeashed()) {
            return;
        }
        for (Quirk q : quirks) {
            if (this.task != Task.NONE || this.dragon.getTarget() != null) {
                return;
            }
            this.consider(q, owner);
        }
    }

    /** Sem ordem de seguir, no chão: as manias que o levam a algum lugar. */
    private boolean free() {
        return this.dragon.getCommand() == 0 && !this.dragon.isFlying() && !this.dragon.isHovering() && !this.napping();
    }

    private void consider(Quirk q, @Nullable ServerPlayer owner) {
        long now = this.now();
        switch (q) {
            case HOMESICK -> {
                if (this.free()) {
                    this.miss(owner, now);
                }
            }
            case CUDDLER -> {
                if (this.free() && owner != null && PDConfig.DRAGON_NESTS.get() && !this.has(Quirk.NESTER)) {
                    this.nest(owner, now);
                }
            }
            case NESTER -> {
                if (this.free() && owner != null && PDConfig.DRAGON_NESTS.get()) {
                    this.nest(owner, now);
                }
            }
            case LAZY -> {
                if (this.nextNap == 0) {
                    this.nextNap = now + 1200 + this.dragon.getRandom().nextInt(4800);
                } else if (this.free() && now >= this.nextNap && this.dragon.level().isDay() && !this.dragon.isInWater()) {
                    this.startNap(1200 + this.dragon.getRandom().nextInt(2400));
                }
            }
            case COMPANION -> {
                if (this.free()) {
                    this.companion(now);
                }
            }
            case TERRITORIAL -> this.defend(owner, now);
            case SHY -> {
                if (this.free() && now >= this.nextHide) {
                    this.hide(owner, now);
                }
            }
            case GLUTTON -> {
                if (this.free()) {
                    this.forage();
                }
            }
            case EXPLORER -> {
                if (this.nextTrip == 0) {
                    this.nextTrip = now + 2400 + this.dragon.getRandom().nextInt(6000);
                } else if (this.free() && owner != null && now >= this.nextTrip && this.dragon.level().isDay() && owner.distanceToSqr(this.dragon) < 48 * 48) {
                    Vec3 to = DefaultRandomPos.getPos(this.dragon, 32, 10);
                    if (to != null) {
                        this.nextTrip = now + 9000 + this.dragon.getRandom().nextInt(9000);
                        this.go(Task.EXPLORE, to);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ cada mania

    /** Com o dono longe, vai para onde o viu por último, fica olhando e choraminga; com ele por perto, não o perde de vista. */
    private void miss(@Nullable ServerPlayer owner, long now) {
        double far = owner == null ? Double.MAX_VALUE : Math.sqrt(owner.distanceToSqr(this.dragon));
        if (owner != null && far > 18 && far < 64) {
            this.go(Task.WAIT, owner.position());
            return;
        }
        if (far <= 64 || this.ownerSpot == null) {
            return;
        }
        double gap = this.ownerSpot.distanceToSqr(this.dragon.position());
        if (gap > 6 * 6 && gap < 64 * 64) {
            this.go(Task.WAIT, this.ownerSpot);
        } else if (now >= this.nextWhine) {
            this.nextWhine = now + 900 + this.dragon.getRandom().nextInt(900);
            this.whine();
        }
    }

    private void whine() {
        Vec3 h = this.dragon.getHeadPosition();
        ((ServerLevel) this.dragon.level()).sendParticles(ParticleTypes.FALLING_WATER, h.x, h.y, h.z, 6, 0.2, 0.1, 0.2, 0.0);
        this.sound(SoundEvents.WOLF_WHINE, 1.2F, 0.75F - 0.08F * this.dragon.getDragonStage());
    }

    /** O dono voltou depois de {@code away} ticks: quanto mais tempo, mais festa. */
    void returned(ServerPlayer owner, long away) {
        if (this.has(Quirk.HOMESICK) && PDConfig.DRAGON_QUIRKS.get()) {
            this.done();
            this.bond.add(Math.min(4F, 1F + away / 12000F));
            owner.displayClientMessage(Component.translatable("poisondragons.quirk.missed_you", this.dragon.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }

    /** Procura um chão plano e natural a até 125 blocos da cama; o lar marcado pelo dono com o cajado vale mais. */
    private void nest(ServerPlayer owner, long now) {
        if (this.nest != null) {
            BlockPos home = this.dragon.hasHomePosition && this.dragon.homePos != null ? this.dragon.homePos.getPosition() : null;
            if (!this.nest.equals(home)) {
                // o dono tirou ou mudou o lar: respeita, e só pensa em outro ninho dias depois
                this.nest = null;
                this.nestBuilt = false;
                this.nextNest = now + 72000;
                this.bond.save();
                return;
            }
        } else if (this.dragon.hasHomePosition) {
            return;
        }
        BlockPos bed = owner.getRespawnDimension() == this.dragon.level().dimension() ? owner.getRespawnPosition() : null;
        if (this.has(Quirk.CUDDLER) && this.dragon.getDragonStage() >= 3 && bed == null) {
            // o ninho é para o dono também: sem cama, serve perto de onde ele está
            bed = this.nest != null && this.nest.distSqr(owner.blockPosition()) < NEST_RANGE * NEST_RANGE ? this.nest : owner.blockPosition();
        }
        if (bed == null || this.dragon.getDragonStage() < 2 || this.bond.friendship() < 25F) {
            return;
        }
        if (this.nest != null && this.nest.distSqr(bed) <= NEST_RANGE * NEST_RANGE) {
            if (!this.nestBuilt && now >= this.nextNest) {
                this.go(Task.NEST, Vec3.atBottomCenterOf(this.nest));
            }
            return;
        }
        if (now < this.nextNest) {
            return;
        }
        BlockPos spot = this.findNest((ServerLevel) this.dragon.level(), bed);
        if (spot != null) {
            this.nest = spot;
            this.nestBuilt = false;
            this.dragon.homePos = new HomePosition(spot, this.dragon.level());
            this.dragon.hasHomePosition = true;
            this.bond.save();
            this.go(Task.NEST, Vec3.atBottomCenterOf(spot));
        }
    }

    private int nestRadius() {
        return Mth.clamp(this.dragon.getDragonStage(), 2, 4);
    }

    /** Uma tentativa por vez, só em chunk já carregado e perto o bastante para ele chegar andando. */
    @Nullable
    public BlockPos findNest(ServerLevel level, BlockPos bed) {
        double a = this.dragon.getRandom().nextDouble() * Math.PI * 2.0, d = NEST_MIN + this.dragon.getRandom().nextDouble() * ((this.has(Quirk.NESTER) ? NEST_RANGE : CUDDLE_RANGE) - NEST_MIN - 4);
        BlockPos at = BlockPos.containing(bed.getX() + Math.cos(a) * d, 0, bed.getZ() + Math.sin(a) * d);
        return level.isLoaded(at) ? this.fitNest(level, at, bed) : null;
    }

    @Nullable
    public BlockPos fitNest(ServerLevel level, BlockPos column, BlockPos bed) {
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        if (top.distSqr(bed) > NEST_RANGE * NEST_RANGE || top.distSqr(bed) < NEST_MIN * NEST_MIN / 2.0) {
            return null;
        }
        int r = this.nestRadius();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z > r * r + 1) {
                    continue;
                }
                BlockPos p = top.offset(x, 0, z);
                if (!level.isLoaded(p) || !natural(level.getBlockState(p.below())) || !clear(level.getBlockState(p)) || !clear(level.getBlockState(p.above()))) {
                    return null;
                }
            }
        }
        return top;
    }

    /** Terra, areia, pedra e neve do mundo: nada que pareça obra de alguém. */
    private static boolean natural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.BASE_STONE_NETHER) || s.is(BlockTags.SNOW)
                || s.is(net.minecraft.world.level.block.Blocks.END_STONE) || s.is(net.minecraft.world.level.block.Blocks.GRAVEL);
    }

    private static boolean clear(BlockState s) {
        return s.canBeReplaced() && s.getFluidState().isEmpty();
    }

    /** O chão do meio vira ninho e a borda sobe um bloco, com uma abertura. */
    public void buildNest() {
        ServerLevel level = (ServerLevel) this.dragon.level();
        this.nestBuilt = true;
        this.nextNest = this.now() + 24000;
        if (this.nest == null || !ForgeEventFactory.getMobGriefingEvent(level, this.dragon)) {
            this.bond.save();
            return;
        }
        BlockState straw = IafBlockRegistry.NEST.get().defaultBlockState();
        int r = this.nestRadius();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                int d = x * x + z * z;
                if (d > r * r + 1) {
                    continue;
                }
                BlockPos p = this.nest.offset(x, 0, z);
                if (natural(level.getBlockState(p.below()))) {
                    level.setBlockAndUpdate(p.below(), straw);
                }
                if (d > (r - 1) * (r - 1) + 1 && !(z > 0 && Math.abs(x) <= 1) && clear(level.getBlockState(p))) {
                    level.setBlockAndUpdate(p, straw);
                }
            }
        }
        this.sound(SoundEvents.GRASS_PLACE, 1.5F, 0.7F);
        this.bond.save();
        if (this.dragon.getOwner() instanceof ServerPlayer owner) {
            owner.sendSystemMessage(Component.translatable("poisondragons.quirk.nest_built", this.dragon.getDisplayName(), this.nest.getX(), this.nest.getY(), this.nest.getZ())
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /** Começa um cochilo; quem o põe para dormir e o acorda é o próprio Ice and Fire. */
    public void startNap(int length) {
        this.napUntil = this.now() + length;
        this.nextNap = this.napUntil + 6000 + this.dragon.getRandom().nextInt(6000);
    }

    private void nap() {
        if (!this.napping() || this.dragon.getTarget() != null || this.dragon.getCommand() == 2 || this.dragon.getLastHurtByMob() != null
                || !this.dragon.getPassengers().isEmpty()) {
            this.napUntil = 0;
        } else if (this.dragon.isSleeping() && this.dragon.tickCount % 100 == 0) {
            this.dragon.heal(this.dragon.getMaxHealth() * 0.01F);
        }
    }

    /** Acorda do cochilo (carinho do dono, por exemplo). */
    void wake() {
        this.napUntil = 0;
    }

    private void companion(long now) {
        ServerLevel level = (ServerLevel) this.dragon.level();
        EntityDragonBase friend = this.buddy != null && level.getEntity(this.buddy) instanceof EntityDragonBase d ? d : null;
        if (friend != null && (!friend.isAlive() || friend.isModelDead() || !friend.isTame() || !java.util.Objects.equals(friend.getOwnerUUID(), this.dragon.getOwnerUUID()))) {
            boolean mourn = !friend.isAlive() || friend.isModelDead();
            this.buddy = null;
            this.nextBuddy = now + (mourn ? 24000 : 1200);
            if (mourn) {
                this.whine();
            }
            this.bond.save();
            return;
        }
        if (friend == null) {
            if (now < this.nextBuddy) {
                return;
            }
            this.nextBuddy = now + 400;
            String kind = this.dragon.dragonType.getName();
            // prefere quem também gosta de companhia e os da mesma espécie; entre iguais, o mais perto
            level.getEntitiesOfClass(EntityDragonBase.class, this.dragon.getBoundingBox().inflate(32.0),
                            d -> d != this.dragon && d.isAlive() && !d.isModelDead() && d.isTame() && java.util.Objects.equals(d.getOwnerUUID(), this.dragon.getOwnerUUID()))
                    .stream().min(Comparator.comparingDouble(d -> d.distanceTo(this.dragon) - (DragonBond.of(d).personality().has(Quirk.COMPANION) ? 40 : 0)
                            - (d.dragonType.getName().equals(kind) ? 16 : 0)))
                    .ifPresent(d -> {
                        this.buddy = d.getUUID();
                        this.bond.save();
                        this.hearts(this.dragon);
                        this.hearts(d);
                    });
            return;
        }
        double near = 3.0 + (this.dragon.getBbWidth() + friend.getBbWidth()) * 0.5, gap = friend.distanceTo(this.dragon);
        if (gap > near + 6.0 && gap < 64.0 && !friend.isFlying()) {
            this.go(Task.BUDDY, friend.position());
        } else if (gap <= near + 6.0 && now >= this.nextTogether) {
            this.nextTogether = now + 1200;
            this.hearts(this.dragon);
            this.dragon.heal(this.dragon.getMaxHealth() * 0.02F);
            friend.heal(friend.getMaxHealth() * 0.02F);
            this.dragon.getLookControl().setLookAt(friend);
            this.bond.add(0.25F);
        }
    }

    private void hearts(EntityDragonBase d) {
        ((ServerLevel) d.level()).sendParticles(ParticleTypes.HEART, d.getX(), d.getY() + d.getBbHeight() * 0.9, d.getZ(), 3, d.getBbWidth() * 0.3, 0.3, d.getBbWidth() * 0.3, 0.0);
    }

    /** Casa é o lar ou o ninho; sem um, em volta do dono. */
    private void defend(@Nullable ServerPlayer owner, long now) {
        Vec3 center = this.dragon.hasHomePosition && this.dragon.homePos != null ? Vec3.atBottomCenterOf(this.dragon.homePos.getPosition()) : owner != null ? owner.position() : null;
        if (center == null || center.distanceToSqr(this.dragon.position()) > 48 * 48) {
            return;
        }
        ServerLevel level = (ServerLevel) this.dragon.level();
        if (this.dragon.getHealth() > this.dragon.getMaxHealth() * 0.4F && this.dragon.getDragonStage() >= 2) {
            LivingEntity intruder = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(TERRITORY, 10.0, TERRITORY),
                            e -> e.isAlive() && e != this.dragon && this.trespasses(e) && this.dragon.canAttack(e) && this.dragon.getSensing().hasLineOfSight(e))
                    .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(this.dragon))).orElse(null);
            if (intruder != null) {
                this.dragon.setTarget(intruder);
                if (now >= this.nextWarn) {
                    this.nextWarn = now + 600;
                    this.dragon.roar();
                }
                return;
            }
        }
        if (now >= this.nextWarn) {
            LivingEntity stranger = this.stranger(12.0);
            if (stranger != null) {
                this.nextWarn = now + 600;
                this.bond.brain().warn(stranger);
            }
        }
    }

    private boolean trespasses(LivingEntity e) {
        return e instanceof EntityDragonBase d ? !d.isTame() && !d.isModelDead() && d.getDragonStage() <= this.dragon.getDragonStage()
                : e instanceof Enemy && !(e instanceof net.minecraft.world.entity.NeutralMob);
    }

    /** Um jogador que não é o dono nem do time dele. */
    @Nullable
    private Player stranger(double range) {
        LivingEntity owner = this.dragon.getOwner();
        return this.dragon.level().getEntitiesOfClass(Player.class, this.dragon.getBoundingBox().inflate(range),
                        p -> p.isAlive() && !p.isSpectator() && !p.isInvisible() && !this.dragon.isOwnedBy(p) && (owner == null || !owner.isAlliedTo(p)))
                .stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(this.dragon))).orElse(null);
    }

    private void hide(@Nullable ServerPlayer owner, long now) {
        Player stranger = this.stranger(9.0);
        if (stranger == null) {
            return;
        }
        this.nextHide = now + 160;
        Vec3 to = null;
        if (owner != null && owner.distanceToSqr(this.dragon) < 24 * 24) {
            // o dono entre os dois
            Vec3 away = owner.position().subtract(stranger.position()).multiply(1, 0, 1);
            if (away.lengthSqr() > 0.01) {
                to = owner.position().add(away.normalize().scale(2.5 + this.dragon.getBbWidth()));
            }
        }
        if (to == null) {
            to = DefaultRandomPos.getPosAway(this.dragon, 16, 7, stranger.position());
        }
        if (to != null) {
            this.go(Task.HIDE, to);
        }
    }

    private void forage() {
        if (this.dragon.getHunger() >= 100 && this.dragon.getHealth() >= this.dragon.getMaxHealth()) {
            return;
        }
        this.food = this.dragon.level().getEntitiesOfClass(ItemEntity.class, this.dragon.getBoundingBox().inflate(12.0, 4.0, 12.0),
                        i -> i.isAlive() && !i.hasPickUpDelay() && this.points(i) > 0)
                .stream().min(Comparator.comparingDouble(i -> i.distanceToSqr(this.dragon))).orElse(null);
        if (this.food != null) {
            this.go(Task.EAT, this.food.position());
        }
    }

    private int points(ItemEntity i) {
        return FoodUtils.getFoodPoints(i.getItem(), true, this.dragon.dragonType.isPiscivore());
    }

    private void eat() {
        if (this.food != null && this.food.isAlive() && this.food.distanceToSqr(this.dragon) < Mth.square(3.0 + this.dragon.getBbWidth())) {
            this.dragon.setHunger(this.dragon.getHunger() + this.points(this.food));
            this.dragon.heal(this.points(this.food) / 10F);
            this.dragon.eatFoodBonus(this.food.getItem());
            this.food.getItem().shrink(1);
            if (this.food.getItem().isEmpty()) {
                this.food.discard();
            } else {
                this.food.setItem(this.food.getItem().copy());
            }
            this.sound(SoundEvents.GENERIC_EAT, 1.0F, 0.7F);
        }
        this.food = null;
    }

    /** Dono apanhando com metade da vida ou menos: ataca quem bateu e o cobre. */
    private boolean protect(ServerPlayer owner) {
        LivingEntity by = owner.getLastHurtByMob();
        if (by == null || !by.isAlive() || owner.tickCount - owner.getLastHurtByMobTimestamp() > 120 || owner.getHealth() > owner.getMaxHealth() * 0.5F
                || this.now() < this.nextHelp || this.dragon.isOrderedToSit() || owner.distanceToSqr(this.dragon) > 48 * 48 || by == this.dragon) {
            return false;
        }
        this.nextHelp = this.now() + 600;
        this.done();
        this.wake();
        owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 0), this.dragon);
        if (this.dragon.canAttack(by) && !by.isAlliedTo(owner)) {
            this.dragon.setInSittingPose(false);
            this.dragon.setTarget(by);
            this.foe = by;
            this.foeUntil = this.now() + 300;
        }
        this.dragon.roar();
        return true;
    }

    /** Quem feriu o dono não é esquecido só porque a inteligência do Ice and Fire largou o alvo. */
    private void pursue(@Nullable ServerPlayer owner) {
        if (owner == null || !this.foe.isAlive() || this.foe.level() != this.dragon.level() || this.now() > this.foeUntil || this.dragon.isOrderedToSit()
                || this.foe.distanceToSqr(this.dragon) > 48 * 48) {
            this.foe = null;
        } else if (this.dragon.getTarget() == null && this.dragon.canAttack(this.foe)) {
            this.dragon.setTarget(this.foe);
        }
    }

    // ------------------------------------------------------------------------------------------------ carregar o dono

    /** O ninho pronto, ou o lar que o dono marcou com o cajado; null se não há ou se é de outra dimensão. */
    @Nullable
    BlockPos home() {
        if (!this.dragon.hasHomePosition || this.dragon.homePos == null || this.dragon.homePos.getPosition() == null) {
            return null;
        }
        String dimension = this.dragon.homePos.getDimension();
        BlockPos home = this.dragon.homePos.getPosition();
        if (dimension != null && !dimension.isEmpty() && !dimension.equals(this.dragon.level().dimension().location().toString())) {
            return null;
        }
        return home.equals(this.nest) && !this.nestBuilt ? null : home;
    }

    private long night() {
        return this.dragon.level().getDayTime() / 24000L;
    }

    /** Crescido, solto e com um ninho a que levá-lo; o dono, à toa e longe do ninho. Vale por uma tentativa: só responde sim uma vez por noite. */
    boolean wantsToCarry(ServerPlayer owner, int still) {
        if (!PDConfig.DRAGON_CARRIES_OWNER.get() || this.dragon.getDragonStage() < 3 || this.dragon.getCommand() != 0 || this.dragon.isOrderedToSit()
                || this.carriedNight == this.night() || still < 100) {
            return false;
        }
        if (!idle(owner) || !this.dragon.isAlive() || this.dragon.isModelDead() || this.dragon.isNoAi() || this.dragon.getTarget() != null || !this.dragon.getPassengers().isEmpty()
                || this.dragon.isPassenger() || this.dragon.isInLove() || this.dragon.isFuelingForge() || this.dragon.isLeashed() || this.dragon.isInWater()) {
            return false;
        }
        BlockPos home = this.home();
        if (home == null || home.closerThan(owner.blockPosition(), 9) || !home.closerThan(owner.blockPosition(), NEST_RANGE + 25)) {
            return false;
        }
        this.carriedNight = this.night();
        this.bond.save();
        return true;
    }

    /** Acordado, a pé, sem nada aberto e a céu aberto: debaixo de um teto a boca do dragão não chega. */
    public static boolean idle(ServerPlayer owner) {
        return !owner.isSleeping() && !owner.isPassenger() && !owner.isShiftKeyDown() && !owner.getAbilities().flying && !owner.isFallFlying() && !owner.isSpectator()
                && owner.containerMenu == owner.inventoryMenu && !owner.isInWater() && owner.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, owner.getBlockX(), owner.getBlockZ()) <= owner.getY() + 1.0;
    }

    /** Vai voando até o dono; lá, pousa e o pega. */
    void fetch(ServerPlayer owner) {
        this.done();
        this.wake();
        this.haul = new Haul(this.dragon, this.bond, owner, this.home(), true);
        this.haul.start();
    }

    /** Pega o dono pela gola e sai para o ninho. Também é o caminho dos testes. */
    public boolean carry(ServerPlayer owner) {
        BlockPos home = this.home();
        if (home == null || this.haul != null || !this.dragon.getPassengers().isEmpty() || owner.isPassenger()) {
            return false;
        }
        this.done();
        this.wake();
        this.haul = new Haul(this.dragon, this.bond, owner, home, false);
        if (!this.haul.start()) {
            this.haul = null;
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------------------------------------ andar

    private void go(Task what, Vec3 to) {
        this.task = what;
        this.goal = to;
        this.ticks = 0;
        this.arrived = false;
    }

    private void done() {
        if (this.task != Task.NONE) {
            this.dragon.getNavigation().stop();
        }
        this.task = Task.NONE;
        this.food = null;
    }

    private void act() {
        if (!this.dragon.isAlive() || this.dragon.isModelDead() || this.dragon.getTarget() != null || !this.dragon.getPassengers().isEmpty() || this.dragon.isPassenger()
                || this.dragon.isOrderedToSit() || this.dragon.isSleeping() || this.dragon.getCommand() != 0 || this.bond.brain().busy()) {
            this.done();
            return;
        }
        this.ticks++;
        double near = switch (this.task) {
            case BUDDY -> 4.0 + this.dragon.getBbWidth();
            case NEST -> 2.5 + this.dragon.getBbWidth() * 0.5;
            case EAT -> 1.5 + this.dragon.getBbWidth() * 0.5;
            default -> 3.0 + this.dragon.getBbWidth() * 0.5;
        };
        double gap = Math.sqrt(Mth.square(this.goal.x - this.dragon.getX()) + Mth.square(this.goal.z - this.dragon.getZ()));
        if (!this.arrived && gap <= near) {
            this.arrived = true;
            this.ticks = 0;
            this.dragon.getNavigation().stop();
        }
        if (this.arrived) {
            this.finish();
            return;
        }
        if (this.ticks > (this.task == Task.NEST ? 2400 : 500)) {
            if (this.task == Task.NEST) {
                this.nextNest = this.now() + 2400; // não achou caminho: à noite ele voa para lá, e então termina o ninho
            }
            this.done();
            return;
        }
        if (this.dragon.canMove() && (this.ticks == 1 || this.ticks % 10 == 0 && this.dragon.getNavigation().isDone())) {
            this.dragon.getNavigation().moveTo(this.goal.x, this.goal.y, this.goal.z, this.task == Task.HIDE ? 1.35 : 1.0);
        }
    }

    /** Chegou: cada mania termina do seu jeito. */
    private void finish() {
        switch (this.task) {
            case NEST -> {
                if (this.ticks == 10 || this.ticks == 30) {
                    this.sound(SoundEvents.GRASS_BREAK, 1.0F, 0.6F);
                }
                if (this.ticks >= 50) {
                    this.buildNest();
                    this.done();
                }
            }
            case EAT -> {
                this.eat();
                this.done();
            }
            case EXPLORE -> {
                if (this.ticks == 5 || this.ticks == 35) {
                    this.sound(SoundEvents.SNIFFER_SNIFFING, 1.0F, 0.8F);
                }
                if (this.ticks >= 60) {
                    this.done();
                    if (this.dragon.getOwner() instanceof ServerPlayer owner && owner.level() == this.dragon.level() && owner.distanceToSqr(this.dragon) < 60 * 60
                            && PDConfig.AFFECTION_GIFTS.get()) {
                        this.bond.brain().begin(Gesture.GIFT, owner, null);
                    }
                }
            }
            default -> this.done();
        }
    }

    private void sound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        this.dragon.level().playSound(null, this.dragon.getX(), this.dragon.getEyeY(), this.dragon.getZ(), sound, this.dragon.getSoundSource(), volume, pitch);
    }
}
