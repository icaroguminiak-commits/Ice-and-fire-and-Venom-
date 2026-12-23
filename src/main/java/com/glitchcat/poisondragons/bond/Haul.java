package com.glitchcat.poisondragons.bond;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * O dono na boca do dragão, pela gola, como um filhote de gato: sobe, voa até o ninho, pousa e o põe no meio dele. Se o dragão
 * está longe (dormindo no ninho, por exemplo), antes há a viagem de ida: vem voando e pousa ao lado do dono, e quem o pega é o
 * gesto {@link Gesture#SCRUFF}. O dragão não obedece ao dono enquanto o carrega, mas agachar solta na hora, com
 * queda lenta se for do alto.
 */
final class Haul {
    /** Sem conseguir avançar por tanto tempo, desiste e põe o dono no chão. */
    private static final int STUCK = 160;
    private static final int LONGEST = 1600;
    private static final double CRUISE = 0.75, CLEARANCE = 9.0;

    private final EntityDragonBase dragon;
    private final DragonBond bond;
    final ServerPlayer owner;
    private final BlockPos home;
    /** Ainda na ida, de boca vazia. */
    final boolean fetching;
    private int ticks;
    private double best = Double.MAX_VALUE;
    private int bestAt;
    private boolean landing;
    /** Onde o corpo pousa. */
    private Vec3 pad;
    private Vec3 motion = Vec3.ZERO;

    Haul(EntityDragonBase dragon, DragonBond bond, ServerPlayer owner, BlockPos home, boolean fetching) {
        this.dragon = dragon;
        this.bond = bond;
        this.owner = owner;
        this.home = home;
        this.fetching = fetching;
    }

    /** Pega o dono. O gesto vai antes: sem ele, o cliente do dono acharia que está pilotando. */
    boolean start() {
        this.dragon.getNavigation().stop();
        this.dragon.setInSittingPose(false);
        if (this.fetching) {
            return true;
        }
        this.bond.show(Gesture.HAUL, this.owner, ItemStack.EMPTY);
        if (!this.owner.startRiding(this.dragon, true)) {
            this.bond.show(Gesture.NONE, null, ItemStack.EMPTY);
            return false;
        }
        this.dragon.level().playSound(null, this.dragon.getX(), this.dragon.getEyeY(), this.dragon.getZ(), SoundEvents.CAT_PURREOW, this.dragon.getSoundSource(), 1.6F, 0.5F);
        return true;
    }

    /** Onde o dono fica: pendurado do focinho pela nuca, sem encostar os pés no chão. */
    static Vec3 grip(EntityDragonBase dragon, net.minecraft.world.entity.Entity passenger) {
        Vec3 mouth = dragon.getHeadPosition();
        return new Vec3(mouth.x, Math.max(dragon.getY() + 0.1, mouth.y - passenger.getBbHeight() * 0.95), mouth.z);
    }

    /** No ar por conta própria: o voo do Ice and Fire fica de fora. */
    boolean airborne() {
        return this.dragon.isFlying() || this.dragon.isHovering();
    }

    /** @return se acabou (chegou, desistiu ou o dono se soltou) */
    boolean tick() {
        this.ticks++;
        if (this.fetching && !this.waited()) {
            return true;
        }
        if (!this.fetching && this.owner.getVehicle() != this.dragon) {
            this.dropped();
            return true;
        }
        this.dragon.setTarget(null); // o que está na boca vale mais que qualquer briga
        if (!this.fetching) {
            this.owner.fallDistance = 0F;
        }
        BlockPos goal = this.goal();
        if (this.pad == null || !this.landing && this.ticks % 20 == 0) {
            this.pad = this.findPad(goal);
        }
        Vec3 to = this.pad.subtract(this.dragon.position());
        double gap = Math.sqrt(to.x * to.x + to.z * to.z), left = this.landing ? Math.abs(to.y) : gap;
        if (left < this.best - 0.5) {
            this.best = left;
            this.bestAt = this.ticks;
        }
        if (this.ticks > LONGEST || this.ticks - this.bestAt > STUCK || this.dragon.getCommand() == 1 || !this.dragon.isAlive() || this.dragon.isModelDead()
                || !this.dragon.level().isLoaded(goal)) {
            if (!this.fetching) {
                this.owner.stopRiding();
                this.dropped();
            }
            return true;
        }
        if (this.ticks < 20 && !this.airborne() || this.dragon.isSleeping() || this.dragon.sleepProgress > 0F) {
            this.dragon.getNavigation().stop(); // ergue a cabeça com ele (ou acaba de acordar) antes de sair
            return false;
        }
        // no caminho, olha para onde vai; em cima do lugar, para o dono ou o ninho
        Vec3 ahead = gap > 4.0 ? to : Vec3.atBottomCenterOf(goal).subtract(this.dragon.position());
        float turn = Mth.wrapDegrees((float) (Mth.atan2(ahead.z, ahead.x) * Mth.RAD_TO_DEG) - 90F - this.dragon.getYRot());
        this.face(this.dragon.getYRot() + Mth.clamp(turn, -7F, 7F));
        if (!this.landing && gap < 1.5) {
            this.landing = true;
            this.best = Double.MAX_VALUE;
            this.bestAt = this.ticks;
        }
        if (this.landing && (this.dragon.onGround() || this.dragon.getY() - this.floor(this.dragon.getX(), this.dragon.getZ()) < 0.6)) {
            this.ground();
            if (this.fetching) {
                this.bond.brain().begin(Gesture.SCRUFF, this.owner, null);
            } else {
                this.settle();
            }
            return true;
        }
        this.dragon.setFlying(true);
        this.dragon.setHovering(this.ticks < 45 || this.landing);
        this.steer(to, gap, Math.abs(turn));
        return false;
    }

    /** Sobe até passar por cima do terreno à frente, segue em cruzeiro e desce numa rampa até o lugar de pousar. */
    private void steer(Vec3 to, double gap, float turn) {
        double x = to.x / Math.max(gap, 0.01), z = to.z / Math.max(gap, 0.01), here = this.floor(this.dragon.getX(), this.dragon.getZ());
        double top = Math.max(here, this.pad.y);
        for (int d = 8; d <= Math.min(32, gap); d += 8) {
            top = Math.max(top, this.floor(this.dragon.getX() + x * d, this.dragon.getZ() + z * d));
        }
        double wanted = top + CLEARANCE;
        if (gap < 16) {
            wanted = Math.max(Math.min(wanted, this.pad.y + 3.0 + gap * 0.6), here + 3.0);
        }
        double rise = this.landing ? -0.28 : Mth.clamp((wanted - this.dragon.getY()) * 0.12, -0.4, 0.5);
        double speed = Mth.clamp(gap * 0.06, 0.0, CRUISE);
        if (turn > 40F && gap > 4.0) {
            speed *= 0.2; // primeiro vira
        }
        if (this.dragon.getY() < wanted - 5.0) {
            speed *= 0.35;
        }
        if (this.dragon.horizontalCollision && !this.landing) {
            rise = 0.45; // por cima do que estiver no caminho
        }
        this.motion = this.motion.lerp(new Vec3(x * speed, rise, z * speed), 0.14);
        this.dragon.setDeltaMovement(this.motion);
        this.dragon.hasImpulse = true;
    }

    /** Em volta do dono ou do ninho, à distância da boca: o lugar mais plano e na mesma altura, de preferência do lado de onde ele vem. */
    private Vec3 findPad(BlockPos goal) {
        Vec3 center = Vec3.atBottomCenterOf(goal);
        double arm = this.fetching ? AffectionBrain.reach(this.dragon, Gesture.SCRUFF) + 1.0 : AffectionBrain.reach(this.dragon, Gesture.SNUGGLE);
        double from = Mth.atan2(this.dragon.getZ() - center.z, this.dragon.getX() - center.x), half = this.dragon.getBbWidth() * 0.4;
        Vec3 found = null;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < 12; i++) {
            double a = from + (i % 2 == 0 ? i / 2 : -(i + 1) / 2) * Math.PI / 6.0;
            double x = center.x + Math.cos(a) * arm, z = center.z + Math.sin(a) * arm, y = this.floor(x, z);
            double rough = Math.abs(y - goal.getY());
            for (int k = 0; k < 4; k++) {
                rough = Math.max(rough, Math.abs(this.floor(x + (k < 2 ? half : -half), z + (k % 2 == 0 ? half : -half)) - goal.getY()));
            }
            double cost = Math.max(0.0, rough - 1.0) * 4.0 + (i + 1) / 2 * 0.5;
            if (cost < least) {
                least = cost;
                found = new Vec3(x, y, z);
            }
        }
        return found;
    }

    private void face(float yaw) {
        this.dragon.setYRot(yaw);
        this.dragon.yBodyRot = yaw;
        this.dragon.setYHeadRot(yaw);
    }

    private BlockPos goal() {
        return this.fetching ? this.owner.blockPosition() : this.home;
    }

    /** Na ida: o dono ainda está lá, a céu aberto e à toa. Agachar já recusa. */
    private boolean waited() {
        if (this.owner.isRemoved() || !this.owner.isAlive() || this.owner.level() != this.dragon.level() || !QuirkBrain.idle(this.owner)) {
            if (this.airborne()) {
                this.dragon.flyTicks = 0;
            }
            return false;
        }
        return true;
    }

    private double floor(double x, double z) {
        ServerLevel level = (ServerLevel) this.dragon.level();
        BlockPos at = BlockPos.containing(x, 0, z);
        return level.isLoaded(at) ? level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, at).getY() : this.dragon.getY() - CLEARANCE;
    }

    /** Pousou: o dono vai para o meio do ninho (ou para o lado, se já tem alguma coisa ali) e o dragão se aninha em volta. */
    private void settle() {
        ServerLevel level = (ServerLevel) this.dragon.level();
        this.owner.stopRiding();
        BlockPos spot = this.home;
        for (int i = 0; i < 25; i++) {
            BlockPos p = this.home.offset((i % 5 + 2) % 5 - 2, 0, (i / 5 + 2) % 5 - 2);
            Vec3 at = Vec3.atBottomCenterOf(p);
            if (level.noCollision(this.owner, this.owner.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(at))
                    && !level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) {
                spot = p;
                break;
            }
        }
        this.owner.setPos(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        this.owner.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        this.owner.fallDistance = 0F;
        this.owner.displayClientMessage(Component.translatable("poisondragons.quirk.carry.home", this.dragon.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        this.bond.show(Gesture.NONE, null, ItemStack.EMPTY);
        this.bond.add(1F);
        this.bond.brain().begin(Gesture.SNUGGLE, this.owner, this.home);
    }

    /** Solto antes da hora: nada de queda. */
    private void dropped() {
        this.bond.show(Gesture.NONE, null, ItemStack.EMPTY);
        if (this.airborne()) {
            this.owner.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0, false, false, true), this.dragon);
            this.dragon.setHovering(false);
            this.dragon.setFlying(true);
        }
    }

    private void ground() {
        this.dragon.setFlying(false);
        this.dragon.setHovering(false);
        this.dragon.setDeltaMovement(Vec3.ZERO);
    }
}
