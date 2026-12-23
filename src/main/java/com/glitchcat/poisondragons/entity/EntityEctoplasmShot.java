package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
import com.glitchcat.poisondragons.registry.PDEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;

/**
 * Tiro de ectoplasma do dragão fantasma. Voa em linha reta; onde bate, para e implode por pouco mais de meio segundo,
 * puxando quem estiver em volta para o centro, e então explode ({@link GhostBreathEffects}). O da carga é maior.
 */
public class EntityEctoplasmShot extends Projectile {
    public static final int IMPLODE_TICKS = 13;
    /** Depois disso no ar, implode onde estiver. */
    private static final int FLIGHT_TICKS = 45;
    private static final byte EVENT_BURST = 60;

    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(EntityEctoplasmShot.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HEAVY = SynchedEntityData.defineId(EntityEctoplasmShot.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IMPLODING = SynchedEntityData.defineId(EntityEctoplasmShot.class, EntityDataSerializers.BOOLEAN);

    private int fuse;

    public EntityEctoplasmShot(EntityType<? extends EntityEctoplasmShot> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Um tiro saindo de {@code from} na direção {@code dir} (de tamanho 1). */
    public static EntityEctoplasmShot shoot(EntityDragonBase dragon, Vec3 from, Vec3 dir, boolean heavy) {
        EntityEctoplasmShot shot = new EntityEctoplasmShot(PDEntities.ECTOPLASM_SHOT.get(), dragon.level());
        shot.setOwner(dragon);
        shot.entityData.set(STAGE, Mth.clamp(dragon.getDragonStage(), 1, 5));
        shot.entityData.set(HEAVY, heavy);
        shot.setPos(from.x, from.y - shot.getBbHeight() / 2.0F, from.z);
        shot.setDeltaMovement(dir.scale(heavy ? 1.15D : 1.6D));
        dragon.level().addFreshEntity(shot);
        return shot;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(STAGE, 1);
        this.entityData.define(HEAVY, false);
        this.entityData.define(IMPLODING, false);
    }

    public int stage() {
        return this.entityData.get(STAGE);
    }

    public boolean heavy() {
        return this.entityData.get(HEAVY);
    }

    public boolean imploding() {
        return this.entityData.get(IMPLODING);
    }

    /** Quanto da implosão já passou (0..1); 0 em voo. */
    public float implosion(float partialTicks) {
        return this.imploding() ? Mth.clamp((this.fuse + partialTicks) / IMPLODE_TICKS, 0.0F, 1.0F) : 0.0F;
    }

    public Vec3 center() {
        return this.position().add(0.0D, this.getBbHeight() / 2.0F, 0.0D);
    }

    public double blastRadius() {
        return GhostBreathEffects.radius(this.stage(), this.heavy());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.imploding()) {
            this.setDeltaMovement(Vec3.ZERO);
            this.fuse++;
            if (this.level().isClientSide) {
                this.implosionParticles();
            } else if (this.fuse >= IMPLODE_TICKS) {
                this.explode();
            } else {
                GhostBreathEffects.pull(this.level(), this.center(), this.owner(), this.blastRadius(), this.heavy());
            }
            return;
        }
        Vec3 motion = this.getDeltaMovement();
        if (this.level().isClientSide) {
            this.trailParticles(motion);
        } else {
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            boolean stopped = hit.getType() != HitResult.Type.MISS && !ForgeEventFactory.onProjectileImpact(this, hit);
            if (stopped || this.tickCount >= FLIGHT_TICKS || this.owner() == null) {
                if (stopped) {
                    this.land(hit);
                }
                this.entityData.set(IMPLODING, true);
                this.setDeltaMovement(Vec3.ZERO);
                GhostBreathEffects.implosionSound(this.level(), this.center(), this.heavy());
                return;
            }
        }
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
    }

    /** Para no ponto da batida; num bloco, um pouco antes dele, para a explosão enxergar em volta. */
    private void land(HitResult hit) {
        Vec3 at = hit instanceof EntityHitResult e ? e.getEntity().getBoundingBox().getCenter() : hit.getLocation();
        if (hit instanceof BlockHitResult block) {
            at = at.add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(0.4D));
            this.onHitBlock(block);
        }
        this.setPos(at.x, at.y - this.getBbHeight() / 2.0F, at.z);
    }

    private void explode() {
        this.level().broadcastEntityEvent(this, EVENT_BURST);
        EntityDragonBase dragon = this.owner();
        if (dragon != null) {
            GhostBreathEffects.burst(this.level(), this.center(), dragon, this.stage(), this.heavy());
        }
        this.discard();
    }

    private EntityDragonBase owner() {
        return this.getOwner() instanceof EntityDragonBase dragon ? dragon : null;
    }

    @Override
    protected boolean canHitEntity(@NotNull Entity target) {
        EntityDragonBase dragon = this.owner();
        return super.canHitEntity(target) && dragon != null && GhostBreathEffects.canHit(dragon, target);
    }

    // ---- partículas (cliente)

    private CorruptionParticleOptions drop(float size) {
        // 2..4 = as três cores do ectoplasma: azul, verde-piscina e púrpura
        return CorruptionParticleOptions.core(2.0F + this.random.nextFloat() * 2.0F, size);
    }

    private Vec3 randomDirection() {
        return new Vec3(this.random.nextGaussian(), this.random.nextGaussian(), this.random.nextGaussian()).normalize();
    }

    private void trailParticles(Vec3 motion) {
        Vec3 at = this.center();
        double detail = EntityElementalDragon.particleDetail.applyAsDouble(at);
        float size = this.heavy() ? 0.24F : 0.15F;
        for (int i = 0; i < EntityElementalDragon.detailed(this.heavy() ? 5 : 3, detail); i++) {
            Vec3 p = at.subtract(motion.scale(this.random.nextDouble())).add(this.randomDirection().scale(0.15D));
            this.level().addParticle(this.drop(size), p.x, p.y, p.z, motion.x * 0.25D, motion.y * 0.25D, motion.z * 0.25D);
        }
    }

    /** O ectoplasma em volta corre para o centro. */
    private void implosionParticles() {
        Vec3 at = this.center();
        double detail = EntityElementalDragon.particleDetail.applyAsDouble(at);
        double r = this.blastRadius();
        for (int i = 0; i < EntityElementalDragon.detailed(this.heavy() ? 14 : 8, detail); i++) {
            Vec3 out = this.randomDirection().scale(r * (0.6D + 0.4D * this.random.nextDouble()));
            this.level().addParticle(this.drop(0.16F), at.x + out.x, at.y + out.y, at.z + out.z, -out.x * 0.17D, -out.y * 0.17D, -out.z * 0.17D);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id != EVENT_BURST) {
            super.handleEntityEvent(id);
            return;
        }
        Vec3 at = this.center();
        double detail = EntityElementalDragon.particleDetail.applyAsDouble(at);
        double speed = this.blastRadius() * 0.16D;
        for (int i = 0; i < EntityElementalDragon.detailed(this.heavy() ? 70 : 36, detail); i++) {
            Vec3 out = this.randomDirection().scale(speed * (0.5D + 0.7D * this.random.nextDouble()));
            this.level().addParticle(this.drop(this.heavy() ? 0.34F : 0.24F), at.x, at.y, at.z, out.x, out.y, out.z);
        }
        this.level().addParticle(ParticleTypes.FLASH, at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    /** Um tiro não atravessa o salvamento do mundo: some junto com a área descarregada. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
