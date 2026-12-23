package com.glitchcat.poisondragons.bond;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.entity.EntityWaterDragon;
import com.glitchcat.poisondragons.genetics.Temperament;
import com.glitchcat.poisondragons.network.GesturePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * Decide, no servidor, quando e como um dragão domesticado demonstra carinho ao dono, e conduz o gesto: chega perto, vira
 * para ele, faz e volta à vida normal.
 * <p>
 * Pensa uma vez por segundo e só com o dono por perto, então não pesa. Enquanto um gesto está em curso, a
 * {@link AffectionGoal} segura as outras vontades do dragão (passear, seguir); atacar, ser montado, voar ou receber a ordem de
 * sentar interrompem tudo. Um dragão mandado sentar só faz o que dá para fazer sem sair do lugar.
 */
public final class AffectionBrain {
    /** Abaixo disso o dragão ainda não confia no dono para nada. */
    private static final float SHY = 20F;
    private static final double NEAR = 32.0;
    private static final long DAY = 24000L;

    private enum Phase {
        IDLE, APPROACH, PERFORM
    }

    private final EntityDragonBase dragon;
    private final DragonBond bond;

    private Phase phase = Phase.IDLE;
    private Gesture gesture = Gesture.NONE;
    /** Depois do gesto de agora (o ciumento bufa e logo vem pedir carinho). */
    private Gesture queued = Gesture.NONE;
    @Nullable
    private LivingEntity target;
    private ItemStack item = ItemStack.EMPTY;
    /** A cama que ele guarda à noite. */
    @Nullable
    private BlockPos post;
    private boolean started;
    private int ticks;
    /** Para onde foi pedido o último caminho. */
    private Vec3 heading = Vec3.ZERO;

    // relógio do mundo
    private long next;
    private long nextGuard;
    private long nextGift;
    private long nextCuddle;
    /** Dormiram juntos nesta noite. */
    private boolean slept;
    private long lastSeen;
    private long lastPet;
    private long lastBrush;
    private long lastTogether;
    private long sulkUntil;

    // há quanto tempo o dono está parado
    private Vec3 ownerSpot = Vec3.ZERO;
    private int still;

    AffectionBrain(EntityDragonBase dragon, DragonBond bond) {
        this.dragon = dragon;
        this.bond = bond;
    }

    void load(CompoundTag t) {
        nextGift = t.getLong("NextGift");
        lastPet = t.getLong("LastPet");
        lastBrush = t.getLong("LastBrush");
        lastSeen = t.getLong("LastSeen");
        sulkUntil = t.getLong("SulkUntil");
    }

    void save(CompoundTag t) {
        t.putLong("NextGift", nextGift);
        t.putLong("LastPet", lastPet);
        t.putLong("LastBrush", lastBrush);
        t.putLong("LastSeen", lastSeen);
        t.putLong("SulkUntil", sulkUntil);
    }

    public boolean busy() {
        return phase != Phase.IDLE;
    }

    /** O gesto em curso; NONE se ainda está a caminho ou parado. */
    public Gesture gesture() {
        return phase == Phase.PERFORM && started ? gesture : Gesture.NONE;
    }

    /** O que está fazendo ou a caminho de fazer. */
    public Gesture intent() {
        return phase == Phase.IDLE ? Gesture.NONE : gesture;
    }

    public boolean sulking() {
        return now() < sulkUntil;
    }

    boolean keepsAwake() {
        return phase != Phase.IDLE && (gesture == Gesture.GUARD || gesture == Gesture.SNUGGLE || gesture == Gesture.SCRUFF);
    }

    /** O pacote que conta a quem acabou de chegar o que o dragão está fazendo, se for um gesto demorado. */
    @Nullable
    GesturePacket current() {
        if (phase == Phase.APPROACH && gesture == Gesture.GIFT) {
            return new GesturePacket(dragon.getId(), Gesture.CARRY, id(target), item);
        }
        if (bond.quirks.carrying()) {
            return new GesturePacket(dragon.getId(), Gesture.HAUL, id(bond.quirks.haul().owner), ItemStack.EMPTY);
        }
        return gesture().ticks < 0 && gesture() != Gesture.NONE ? new GesturePacket(dragon.getId(), gesture, id(target), ItemStack.EMPTY) : null;
    }

    private static int id(@Nullable LivingEntity e) {
        return e == null ? -1 : e.getId();
    }

    private long now() {
        return dragon.level().getGameTime();
    }

    // ------------------------------------------------------------------------------------------------ decidir

    void tick() {
        if (phase != Phase.IDLE) {
            act();
        } else if ((dragon.tickCount + dragon.getId()) % 20 == 0) {
            think();
        }
    }

    private void think() {
        if (!(dragon.getOwner() instanceof ServerPlayer owner) || owner.level() != dragon.level() || !owner.isAlive() || owner.isSpectator()) {
            still = 0;
            return;
        }
        double distance = Math.sqrt(dragon.distanceToSqr(owner));
        boolean cuddler = bond.personality().has(Quirk.CUDDLER) && PDConfig.DRAGON_QUIRKS.get();
        if (bond.quirks.haul() != null) {
            return; // indo buscar o dono, ou já com ele na boca
        }
        if (distance > (cuddler && dragon.getDragonStage() >= 3 ? QuirkBrain.NEST_RANGE : NEAR + 16)) {
            still = 0;
            return;
        }
        long now = now();
        still = owner.position().distanceToSqr(ownerSpot) < 1.0 ? still + 20 : 0;
        ownerSpot = owner.position();
        long away = lastSeen > 0 ? now - lastSeen : 0;
        Personality who = bond.personality();
        boolean homesick = who.has(Quirk.HOMESICK);
        boolean missed = away > (homesick ? 1200 : 2400);
        if (distance <= NEAR) {
            if (missed) {
                bond.quirks.returned(owner, away);
            }
            lastSeen = now;
            together(now);
        }
        if (cuddler && PDConfig.AFFECTION_GESTURES.get() && bond.friendship() >= 25F && !sulking() && night() && bond.quirks.wantsToCarry(owner, still) && calm(owner)) {
            owner.displayClientMessage(Component.translatable("poisondragons.quirk.carry.ask", dragon.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            if (able(owner) && !dragon.isSleeping() && distance < 14) {
                begin(Gesture.SCRUFF, owner, null);
            } else {
                bond.quirks.fetch(owner);
            }
            return;
        }
        if (!PDConfig.AFFECTION_GESTURES.get() || bond.friendship() < SHY || sulking() || !able(owner)) {
            return;
        }
        if (cuddler && cuddle(owner, now) || nightWatch(owner, now)) {
            return;
        }
        if (dragon.isSleeping() || owner.isSleeping()) {
            return;
        }
        Personality p = bond.personality();
        if (missed && distance <= 24 && (homesick || dragon.getRandom().nextFloat() < 0.35F + 0.65F * Math.max(p.energy(), p.affection()))) {
            begin(Gesture.GREET, owner, null);
            return;
        }
        if (queued != Gesture.NONE && now >= next) {
            Gesture g = queued;
            queued = Gesture.NONE;
            begin(g, owner, null);
            return;
        }
        if (now < next || distance > NEAR || still < 40) {
            return;
        }
        Gesture g = choose(p, owner, now);
        if (g != Gesture.NONE) {
            begin(g, owner, null);
        }
    }

    /** Um minuto juntos vale um pouco de amizade; um minuto de barriga vazia custa. */
    private void together(long now) {
        if (now - lastTogether < 1200) {
            return;
        }
        if (lastTogether != 0) {
            bond.add(dragon.getHunger() <= 0 ? -0.5F : 0.25F);
        }
        lastTogether = now;
    }

    /** Noite de verdade: no Nether e no End, onde ela não passa, ninguém dorme. */
    private boolean night() {
        return !dragon.level().dimensionType().hasFixedTime() && dragon.level().isNight();
    }

    /**
     * À noite, o aninhado se deita em volta da cama do dono, assim que ele chega perto dela, ou do lugar dele no ninho. Longe daí,
     * o crescido vai buscá-lo ({@link QuirkBrain#wantsToCarry}).
     */
    private boolean cuddle(ServerPlayer owner, long now) {
        if (!night() || now < nextCuddle || bond.friendship() < 25F) {
            return false;
        }
        BlockPos at = cuddleSpot(owner);
        if (at == null || dragon.isOrderedToSit() && Math.sqrt(dragon.distanceToSqr(Vec3.atBottomCenterOf(at))) > reach(dragon, Gesture.SNUGGLE) + 1.5) {
            return false;
        }
        begin(Gesture.SNUGGLE, owner, at);
        return true;
    }

    /** Onde o dono vai dormir: onde já dorme, a cama dele a poucos passos, ou o ninho, se está nele. */
    @Nullable
    private BlockPos cuddleSpot(ServerPlayer owner) {
        if (owner.isSleeping()) {
            return owner.getSleepingPos().orElse(null);
        }
        BlockPos bed = owner.getRespawnDimension() == dragon.level().dimension() ? owner.getRespawnPosition() : null;
        if (bed != null && bed.closerThan(owner.blockPosition(), 8)) {
            return bed;
        }
        BlockPos home = bond.quirks.home();
        return home != null && home.closerThan(owner.blockPosition(), 7) ? home : null;
    }

    /** À noite, os vigilantes guardam a cama do dono, dormindo ele ou não; os monstros que chegam perto dela são caçados. */
    private boolean nightWatch(ServerPlayer owner, long now) {
        if (dragon.level().isDay() || now < nextGuard || bond.friendship() < 40F || !guardian()) {
            return false;
        }
        BlockPos bed = owner.isSleeping() ? owner.getSleepingPos().orElse(null)
                : owner.getRespawnDimension() == dragon.level().dimension() ? owner.getRespawnPosition() : null;
        if (bed == null || !bed.closerThan(owner.blockPosition(), 48) || !bed.closerThan(dragon.blockPosition(), dragon.isOrderedToSit() ? 20 : 44)) {
            return false;
        }
        begin(Gesture.GUARD, owner, bed);
        return true;
    }

    private boolean guardian() {
        Personality p = bond.personality();
        return p.favorite() == Gesture.GUARD || p.vigilance() >= 0.62F;
    }

    private Gesture choose(Personality p, ServerPlayer owner, long now) {
        if (p.mood() == Temperament.GRUMPY && dragon.getRandom().nextInt(4) == 0) {
            return Gesture.HUFF;
        }
        boolean seated = dragon.isOrderedToSit();
        boolean trusts = bond.friendship() >= (p.mood() == Temperament.TIMID ? 50F : 25F);
        float[] w = new float[Gesture.values().length];
        float total = 0F;
        for (Gesture g : Gesture.values()) {
            boolean ok = switch (g) {
                case NUZZLE, LICK -> trusts;
                case GIFT -> PDConfig.AFFECTION_GIFTS.get() && bond.friendship() >= 30F && now >= nextGift && !seated;
                case CURL -> trusts && still >= 200;
                case GUARD -> still >= 300;
                case PLAY -> !seated;
                case SHELTER -> dragon.getDragonStage() >= 3 && dragon.level().isRainingAt(owner.blockPosition().above());
                default -> false;
            };
            if (ok && seated && reachGap(owner, g) > 1.5) {
                ok = false; // mandado ficar sentado: só o que alcança dali
            }
            w[g.ordinal()] = ok ? p.weight(g) * (g == Gesture.SHELTER ? 4F : 1F) : 0F;
            total += w[g.ordinal()];
        }
        if (total <= 0F) {
            return Gesture.NONE;
        }
        float pick = dragon.getRandom().nextFloat() * total;
        for (Gesture g : Gesture.values()) {
            pick -= w[g.ordinal()];
            if (pick < 0F && w[g.ordinal()] > 0F) {
                return g;
            }
        }
        return Gesture.NONE;
    }

    /** Dá para fazer carinho agora: ninguém brigando, voando, montado ou ocupado. */
    private boolean able(LivingEntity owner) {
        return dragon.isAlive() && !dragon.isModelDead() && !dragon.isNoAi() && !dragon.isSkeletal() && dragon.getTarget() == null
                && !dragon.isFlying() && !dragon.isHovering() && !dragon.isPassenger() && dragon.getPassengers().isEmpty()
                && !dragon.isInLove() && !dragon.isFuelingForge() && !dragon.isBreathingFire() && !dragon.isLeashed()
                && (!dragon.isInWater() || dragon instanceof EntityWaterDragon) && calm(dragon) && calm(owner)
                && !owner.isFallFlying() && (owner.getVehicle() == null || !(owner.getVehicle() instanceof EntityDragonBase));
    }

    /** Sem apanhar há 10 segundos. */
    private static boolean calm(LivingEntity e) {
        return e.getLastHurtByMob() == null || e.tickCount - e.getLastHurtByMobTimestamp() > 200;
    }

    // ------------------------------------------------------------------------------------------------ de fora

    /**
     * Começa um gesto, chegando perto antes se for preciso. Também é o caminho dos comandos e dos testes.
     *
     * @param bed a cama a guardar, ou null
     */
    public void begin(Gesture g, LivingEntity owner, @Nullable BlockPos bed) {
        stop(0);
        gesture = g;
        target = owner;
        post = bed;
        item = ItemStack.EMPTY;
        ticks = 0;
        started = false;
        slept = false;
        if (g == Gesture.GIFT) {
            item = DragonGifts.roll(dragon, bond.friendship());
            if (item.isEmpty()) {
                gesture = Gesture.NUZZLE;
            } else {
                bond.show(Gesture.CARRY, owner, item);
            }
        }
        phase = Phase.APPROACH;
        hold(true);
    }

    /** Bufa para um estranho que chegou perto demais. */
    void warn(LivingEntity stranger) {
        if (phase == Phase.IDLE && able(stranger)) {
            react(Gesture.HUFF, stranger);
        }
    }

    /** Dono novo: sem mágoa, sem hora marcada. */
    void reset() {
        stop(0);
        queued = Gesture.NONE;
        lastSeen = lastPet = lastBrush = sulkUntil = nextGift = 0;
        next = now() + 200;
    }

    /** O dono fez carinho. Devolve false se o dragão está magoado e virou a cara. */
    boolean petted(Player player, float amount, boolean brush) {
        bond.quirks.wake();
        long now = now();
        long last = brush ? lastBrush : lastPet;
        boolean counts = last == 0 || now - last >= (brush ? 6000 : 1200);
        if (sulking()) {
            sulkUntil -= 1200; // vai amolecendo
            react(Gesture.HUFF, player);
            return false;
        }
        if (counts) {
            if (brush) {
                lastBrush = now;
            } else {
                lastPet = now;
            }
            bond.add(amount);
            bond.save();
            envy(player);
        }
        Personality p = bond.personality();
        boolean snaps = p.mood() == Temperament.GRUMPY && bond.friendship() < 50F && dragon.getRandom().nextInt(3) == 0;
        react(snaps ? Gesture.HUFF : Gesture.PURR, player);
        return true;
    }

    /** O dono bateu nele: mágoa por cinco minutos, menos para quem tem a pele grossa. */
    void offended(LivingEntity by) {
        sulkUntil = now() + (long) (7200 - 3000 * bond.personality().traits()[Personality.Trait.TRUST.ordinal()]);
        queued = Gesture.NONE;
        stop(0);
        bond.save();
        if (dragon.getTarget() == null && dragon.getPassengers().isEmpty()) {
            react(Gesture.HUFF, by);
        }
    }

    /** Reação na hora, sem sair do lugar nem virar o corpo. */
    private void react(Gesture g, LivingEntity to) {
        if (phase == Phase.PERFORM && started && gesture == g && ticks < g.ticks - 12) {
            return; // já está nisso
        }
        if (dragon.isFlying() || dragon.isHovering() || dragon.isModelDead()) {
            return;
        }
        stop(0);
        gesture = g;
        target = to;
        post = null;
        ticks = 0;
        phase = Phase.PERFORM;
        hold(true);
        start();
    }

    /** O dono deu carinho a este dragão: os ciumentos por perto reclamam e logo vêm pedir o deles. */
    private void envy(Player player) {
        for (EntityDragonBase other : dragon.level().getEntitiesOfClass(EntityDragonBase.class, dragon.getBoundingBox().inflate(16.0),
                d -> d != dragon && d.isOwnedBy(player))) {
            DragonBond theirs = DragonBond.of(other);
            AffectionBrain b = theirs.brain;
            if (theirs.personality().jealousy() >= 0.62F && theirs.friendship() >= SHY && !b.busy() && !b.sulking() && !other.isSleeping()
                    && b.able(player)) {
                b.react(Gesture.HUFF, player);
                b.queued = other.getRandom().nextBoolean() ? Gesture.NUZZLE : Gesture.LICK;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ fazer

    private void act() {
        if (target == null || !target.isAlive() || target.level() != dragon.level() || !fit()) {
            stop(400);
            return;
        }
        ticks++;
        if (gesture == Gesture.SCRUFF && target.isShiftKeyDown()) {
            stop(100); // o dono não quer ir: entendido, até a noite que vem
            react(Gesture.HUFF, target);
            return;
        }
        if (phase == Phase.APPROACH) {
            approach();
        } else if (!started) {
            if (turn() && !roaring() || ticks > 70) {
                start();
            }
        } else {
            perform();
        }
    }

    /** Rugindo, o corpo inteiro se ergue: espera acabar. */
    private boolean roaring() {
        return dragon.getAnimation() == EntityDragonBase.ANIMATION_ROAR || dragon.getAnimation() == EntityDragonBase.ANIMATION_EPIC_ROAR;
    }

    /** Ainda dá para continuar: mais tolerante que {@link #able}, porque um carinho não para por pouco. */
    private boolean fit() {
        if (gesture == Gesture.SNUGGLE && dragon.getTarget() != null && dragon.distanceToSqr(dragon.getTarget()) > 20 * 20 && !(dragon.getTarget() instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == target)) {
            dragon.setTarget(null); // não larga o dono por um monstro lá longe
        }
        if (!dragon.isAlive() || dragon.isModelDead() || dragon.isFlying() || dragon.isHovering() || dragon.isPassenger()
                || !dragon.getPassengers().isEmpty() || dragon.getTarget() != null) {
            return false;
        }
        return gesture != Gesture.PLAY && gesture != Gesture.GIFT || !dragon.isOrderedToSit();
    }

    private void approach() {
        Vec3 to = post != null ? Vec3.atBottomCenterOf(post) : target.position();
        double gap = Math.sqrt(Mth.square(to.x - dragon.getX()) + Mth.square(to.z - dragon.getZ())) - reach(dragon, gesture);
        if (gap <= 0.0 || gesture == Gesture.HUFF) {
            arrive();
            return;
        }
        if (dragon.isOrderedToSit()) {
            if (gap <= 1.5 || gesture == Gesture.GUARD) {
                arrive();
            } else {
                stop(400);
            }
            return;
        }
        if (ticks > 320 || gap > 60) {
            if ((gesture == Gesture.GUARD || gesture == Gesture.SNUGGLE) && gap < 24) {
                arrive(); // não cabe no quarto: fica do lado de fora
            } else {
                stop(600);
            }
            return;
        }
        dragon.getLookControl().setLookAt(target, 30F, 30F);
        if (!dragon.canMove()) {
            return;
        }
        double speed = gesture == Gesture.GREET || gesture == Gesture.PLAY ? 1.3 : 1.0;
        if (ticks > 160 && gap < 8.0) {
            // o caminho não saiu (servidor cheio) ou emperrou bem perto: vai reto
            dragon.getNavigation().stop();
            dragon.getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
        } else if (ticks == 1 || ticks % 5 == 0 && dragon.getNavigation().isDone() || ticks % 20 == 0 && to.distanceToSqr(heading) > 2.0) {
            // o Ice and Fire calcula o caminho noutra thread, e pedir de novo cancela o que estava saindo: só quando precisa
            dragon.getNavigation().moveTo(to.x, to.y, to.z, speed);
            heading = to;
        }
    }

    private void arrive() {
        dragon.getNavigation().stop();
        phase = Phase.PERFORM;
        started = false;
        ticks = 0;
    }

    /**
     * A que distância do dono, do centro do corpo, cada gesto acontece: a ponta do focinho chega nele (o pescoço esticado põe o
     * focinho a uns 0,65 do tamanho do dragão), ou o flanco fica ao lado dele.
     */
    public static double reach(EntityDragonBase dragon, Gesture g) {
        double size = dragon.getRenderSize();
        double side = dragon.getBbWidth() * 0.5;
        return switch (g) {
            case NUZZLE, SCRUFF -> 0.61 * size + 0.35;
            case LICK -> 0.69 * size + 0.4;
            case GIFT -> 0.66 * size + 0.9;
            case CURL, SHELTER, SNUGGLE -> side + 1.4;
            case GUARD -> side + 3.0;
            case PLAY -> 0.65 * size + 1.8;
            case GREET -> 0.65 * size + 4.0;
            default -> 0.65 * size + 0.4;
        };
    }

    private double reachGap(LivingEntity owner, Gesture g) {
        return Math.sqrt(Mth.square(owner.getX() - dragon.getX()) + Mth.square(owner.getZ() - dragon.getZ())) - reach(dragon, g);
    }

    /** Vira para o dono; deitado ou de asa aberta, fica de lado para ele; de guarda, de costas para a cama. */
    private boolean turn() {
        if (dragon.isOrderedToSit()) {
            return true;
        }
        Vec3 to = post != null ? Vec3.atBottomCenterOf(post) : target.position();
        float wanted = (float) (Mth.atan2(to.z - dragon.getZ(), to.x - dragon.getX()) * Mth.RAD_TO_DEG) - 90F;
        if (gesture == Gesture.GUARD) {
            wanted += 180F;
        } else if (gesture == Gesture.SNUGGLE) {
            wanted -= 90F; // dormindo, o corpo se curva para a direita: é desse lado que o dono fica
        } else if (gesture == Gesture.CURL || gesture == Gesture.SHELTER) {
            wanted += Mth.wrapDegrees(wanted - dragon.getYRot()) > 0F ? -90F : 90F;
        }
        float left = Mth.wrapDegrees(wanted - dragon.getYRot());
        float yaw = dragon.getYRot() + Mth.clamp(left, -10F, 10F);
        dragon.setYRot(yaw);
        dragon.yBodyRot = yaw;
        dragon.setYHeadRot(yaw);
        return Math.abs(left) <= 12F;
    }

    private void start() {
        started = true;
        ticks = 0;
        bond.show(gesture, target, gesture == Gesture.GIFT ? item : ItemStack.EMPTY);
    }

    private void perform() {
        ServerLevel level = (ServerLevel) dragon.level();
        double gap = post != null ? 0.0 : reachGap(target, gesture);
        if (gap > (gesture == Gesture.GUARD || gesture == Gesture.HUFF || gesture == Gesture.GREET ? 24.0 : 6.0)) {
            stop(300); // o dono foi embora
            return;
        }
        if (!dragon.getNavigation().isDone()) {
            dragon.getNavigation().stop();
        }
        switch (gesture) {
            case NUZZLE -> {
                if (ticks == 4) {
                    purr(1F);
                }
                if (ticks % 18 == 12) {
                    at(level, ParticleTypes.HEART, 1, 0.25);
                }
            }
            case LICK -> {
                if (ticks == 14 || ticks == 32 || ticks == 50) {
                    sound(SoundEvents.SLIME_SQUISH_SMALL, 0.6F, 0.8F + dragon.getRandom().nextFloat() * 0.3F);
                    at(level, drool(), 5, 0.2);
                }
                if (ticks == 50) {
                    at(level, ParticleTypes.HEART, 2, 0.3);
                    target.clearFire();
                    target.heal(1F);
                }
            }
            case GIFT -> {
                if (ticks == 24) {
                    drop(level);
                }
                if (ticks == 40) {
                    at(level, ParticleTypes.HEART, 1, 0.3);
                }
            }
            case PLAY -> {
                if (ticks == 3) {
                    voice(1.3F);
                }
                if (ticks == 24 || ticks == 48 || ticks == 72) {
                    head(level, ParticleTypes.NOTE, 1);
                    sound(SoundEvents.RAVAGER_STEP, 0.4F, 1.3F);
                }
            }
            case GREET -> {
                if (ticks == 3) {
                    voice(1.2F);
                }
                if (ticks == 14 || ticks == 32) {
                    head(level, ParticleTypes.HEART, 2);
                }
            }
            case HUFF -> {
                if (ticks == 5) {
                    sound(SoundEvents.HORSE_BREATHE, 1.2F, 0.6F);
                    head(level, ParticleTypes.SMOKE, 6);
                    head(level, ParticleTypes.ANGRY_VILLAGER, 1);
                }
            }
            case PURR -> {
                if (ticks == 3) {
                    purr(0.9F);
                }
                if (ticks == 8 || ticks == 26) {
                    at(level, ParticleTypes.HEART, 1, 0.3);
                }
            }
            case CURL -> {
                if (ticks % 90 == 20) {
                    purr(0.5F);
                }
                if (ticks % 140 == 40) {
                    head(level, ParticleTypes.HEART, 1);
                }
                if (ticks > 1200 || !target.isSleeping() && gap > 3.5) {
                    finish();
                }
            }
            case SHELTER -> {
                if (ticks > 1200 || gap > 3.0 || ticks % 20 == 0 && !level.isRaining()) {
                    finish();
                }
            }
            case GUARD -> guard(level);
            case SNUGGLE -> snuggle();
            case SCRUFF -> {
                if (ticks == 8) {
                    purr(1F);
                }
                if (ticks == 26 && target instanceof ServerPlayer owner) {
                    stop(0);
                    bond.quirks.carry(owner);
                }
            }
            default -> {
            }
        }
        if (phase == Phase.PERFORM && gesture.ticks > 0 && ticks >= gesture.ticks) {
            finish();
        }
    }

    /** Enrolado no dono até amanhecer; acordar assim faz bem aos dois. */
    private void snuggle() {
        if (target.isSleeping()) {
            slept = true;
            BlockPos bed = target.getSleepingPos().orElse(post);
            if (post != null && !bed.closerThan(post, 3)) {
                begin(Gesture.SNUGGLE, target, bed); // foi dormir noutra cama
                return;
            }
        }
        if (!night()) {
            if (slept) {
                bond.add(3F);
                target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0, false, false, true), dragon);
                dragon.heal(dragon.getMaxHealth() * 0.1F);
                if (target instanceof ServerPlayer owner) {
                    owner.displayClientMessage(Component.translatable("poisondragons.quirk.cuddled", dragon.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
            }
            finish();
            return;
        }
        if (post == null || !target.isSleeping() && !post.closerThan(target.blockPosition(), 12)) {
            stop(100); // levantou e foi embora
            nextCuddle = now() + 200;
            return;
        }
        if (ticks % 110 == 20) {
            purr(0.45F);
        }
        if (ticks % 200 == 60) {
            head((ServerLevel) dragon.level(), ParticleTypes.HEART, 1);
        }
    }

    private void guard(ServerLevel level) {
        boolean night = post != null;
        if (night ? level.isDay() || !post.closerThan(target.blockPosition(), 64) : ticks > 900) {
            finish();
            return;
        }
        if (ticks % 20 != 0) {
            return;
        }
        Vec3 c = night ? Vec3.atBottomCenterOf(post) : target.position();
        Monster intruder = level.getEntitiesOfClass(Monster.class, new AABB(c, c).inflate(14.0, 6.0, 14.0),
                        m -> m.isAlive() && dragon.canAttack(m) && dragon.getSensing().hasLineOfSight(m))
                .stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(c))).orElse(null);
        if (intruder != null && !dragon.isOrderedToSit()) {
            voice(0.8F);
            stop(100);
            nextGuard = now() + 60; // volta ao posto quando acabar
            dragon.setTarget(intruder);
        }
    }

    private void drop(ServerLevel level) {
        if (item.isEmpty()) {
            return;
        }
        Vec3 dir = target.position().subtract(dragon.position()).multiply(1, 0, 1).normalize();
        Vec3 at = target.position().subtract(dir.scale(0.7)).add(0, 0.6, 0);
        ItemEntity drop = new ItemEntity(level, at.x, at.y, at.z, item.copy(), 0, 0.1, 0);
        drop.setPickUpDelay(10);
        level.addFreshEntity(drop);
        sound(SoundEvents.FOX_SPIT, 0.7F, 0.7F);
        item = ItemStack.EMPTY;
        nextGift = now() + (long) (DAY * (0.9F - 0.55F * bond.personality().generosity()) * (0.8F + 0.4F * dragon.getRandom().nextFloat()));
    }

    /** O gesto chegou ao fim como devia: vale um pouco de amizade. */
    private void finish() {
        Gesture done = gesture;
        Personality p = bond.personality();
        if (done.affection || done == Gesture.GREET) {
            bond.add(1F);
        }
        // mais apegado e mais amigo, mais vezes: de um a cinco minutos entre um carinho e outro
        float wait = 3200F * (1.5F - p.affection()) * (1.35F - 0.6F * bond.friendship() / DragonBond.MAX) * (0.7F + 0.6F * dragon.getRandom().nextFloat());
        stop(done == Gesture.HUFF || done == Gesture.PURR ? 60 : (long) wait);
        bond.save();
    }

    /**
     * Com fome, o Ice and Fire leva o dragão até a comida no chão por fora dos objetivos comuns (é um "alvo" que anda): durante um
     * gesto isso fica desligado. Os alvos de briga não têm essa marca e continuam valendo.
     */
    private void hold(boolean on) {
        dragon.targetSelector.setControlFlag(Goal.Flag.MOVE, !on);
    }

    /** Para o que estiver fazendo, sem esperar para o próximo. */
    public void stop() {
        stop(0);
    }

    /** Para o que estiver fazendo e espera pelo menos {@code wait} ticks até o próximo. */
    void stop(long wait) {
        if (phase != Phase.IDLE) {
            boolean carrying = phase == Phase.APPROACH && gesture == Gesture.GIFT;
            boolean unfinished = phase == Phase.PERFORM && started && (gesture.ticks < 0 || ticks < gesture.ticks);
            if (phase == Phase.APPROACH) {
                dragon.getNavigation().stop();
            }
            if (carrying || unfinished) {
                bond.show(Gesture.NONE, null, ItemStack.EMPTY);
            }
        }
        phase = Phase.IDLE;
        hold(false);
        gesture = Gesture.NONE;
        target = null;
        post = null;
        item = ItemStack.EMPTY;
        started = false;
        ticks = 0;
        next = Math.max(next, now() + wait);
    }

    // ------------------------------------------------------------------------------------------------ sons e brilhos

    private ParticleOptions drool() {
        return switch (dragon.dragonType.getName()) {
            case "fire" -> ParticleTypes.SMALL_FLAME;
            case "ice" -> ParticleTypes.SNOWFLAKE;
            case "lightning" -> ParticleTypes.ELECTRIC_SPARK;
            case "poison" -> ParticleTypes.ITEM_SLIME;
            case "sculk" -> ParticleTypes.SCULK_CHARGE_POP;
            case "bacteria" -> ParticleTypes.CHERRY_LEAVES;
            case "ghost" -> ParticleTypes.SOUL;
            case "wind" -> ParticleTypes.POOF;
            default -> ParticleTypes.SPLASH;
        };
    }

    /** Partículas no rosto do dono, do lado do dragão. */
    private void at(ServerLevel level, ParticleOptions particle, int count, double spread) {
        Vec3 dir = dragon.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(0.45);
        level.sendParticles(particle, target.getX() + dir.x, target.getEyeY() - 0.1, target.getZ() + dir.z, count, spread, spread, spread, 0.02);
    }

    private void head(ServerLevel level, ParticleOptions particle, int count) {
        Vec3 h = dragon.getHeadPosition();
        double s = 0.05 * dragon.getRenderSize();
        level.sendParticles(particle, h.x, h.y + 0.12 * dragon.getRenderSize(), h.z, count, s, s, s, 0.02);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        dragon.level().playSound(null, dragon.getX(), dragon.getEyeY(), dragon.getZ(), sound, dragon.getSoundSource(), volume, pitch);
    }

    private void voice(float pitch) {
        dragon.playAmbientSound();
        sound(SoundEvents.FOX_SNIFF, 0.8F, 0.7F * pitch);
    }

    /** Ronronar de gato, tão mais grave quanto maior o dragão. */
    private void purr(float volume) {
        sound(SoundEvents.CAT_PURR, volume * (0.8F + 0.25F * dragon.getDragonStage()), 1.15F - 0.13F * dragon.getDragonStage());
    }
}
