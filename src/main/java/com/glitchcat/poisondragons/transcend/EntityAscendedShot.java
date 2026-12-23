package com.glitchcat.poisondragons.transcend;

import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.entity.GhostBreathEffects;
import com.glitchcat.poisondragons.entity.WindBreathEffects;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;

/**
 * O ataque carregado das formas transcendidas. Todas usam a mesma entidade, que faz uma de quatro coisas:
 * <ul>
 *     <li>voa e estoura onde bate (Magma, Decadência, Phyrexian);</li>
 *     <li>voa, para onde bate e trabalha ali por um tempo antes de estourar (Tempestade, Ether, Abissal); o do Tornado, além disso, anda atrás da presa mais perto, e o do Vazio vira uma poça no chão;</li>
 *     <li>corre pelo chão levantando espinhos de gelo (Permafrost);</li>
 *     <li>é só o desenho de um feixe que já feriu quem tinha de ferir (o Cero do Hollow).</li>
 * </ul>
 */
public class EntityAscendedShot extends Projectile {
    /** Quanto o Cero fica na tela. */
    public static final int BEAM_TICKS = 16;
    private static final int FLIGHT_TICKS = 50;
    /** Altura do tornado (blocos). */
    public static final double FUNNEL = 9.0D;
    private static final byte EVENT_BURST = 60;

    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(EntityAscendedShot.class, EntityDataSerializers.INT);
    /** 0 = em voo; 1 = parado, trabalhando; 2 = feixe. */
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(EntityAscendedShot.class, EntityDataSerializers.INT);
    /** Do começo ao fim do feixe. */
    private static final EntityDataAccessor<Vector3f> REACH = SynchedEntityData.defineId(EntityAscendedShot.class, EntityDataSerializers.VECTOR3);

    /** Há quantos ticks está parado. */
    private int held;

    public EntityAscendedShot(EntityType<? extends EntityAscendedShot> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static EntityAscendedShot shoot(Ascension form, EntityDragonBase dragon, Vec3 from, Vec3 dir) {
        EntityAscendedShot shot = create(form, dragon, from);
        double speed = switch (form) {
            case ETHER -> 0.8D;
            case STORM, ABYSSAL -> 1.0D;
            case PHYREXIAN, TORNADO -> 1.35D;
            default -> 1.15D;
        };
        if (form == Ascension.PERMAFROST) {
            Vec3 flat = new Vec3(dir.x, 0.0D, dir.z);
            dir = flat.lengthSqr() < 1.0E-4D ? Vec3.directionFromRotation(0.0F, dragon.getYRot()) : flat.normalize();
        }
        shot.setDeltaMovement(dir.scale(speed));
        dragon.level().addFreshEntity(shot);
        SoundEvent sound = switch (form) {
            case MAGMA -> SoundEvents.BLAZE_SHOOT;
            case PERMAFROST -> SoundEvents.GLASS_BREAK;
            case STORM -> SoundEvents.TRIDENT_THUNDER;
            case DECAY -> SoundEvents.WITHER_SHOOT;
            case ETHER -> SoundEvents.RESPAWN_ANCHOR_CHARGE;
            case ABYSSAL -> SoundEvents.ELDER_GUARDIAN_AMBIENT;
            case TORNADO -> SoundEvents.ENDER_DRAGON_FLAP;
            case VOID -> SoundEvents.SCULK_SHRIEKER_SHRIEK;
            default -> SoundEvents.SLIME_JUMP;
        };
        dragon.level().playSound(null, from.x, from.y, from.z, sound, SoundSource.HOSTILE, 3.0F, 0.6F);
        return shot;
    }

    static void beam(EntityDragonBase dragon, Vec3 from, Vec3 to) {
        EntityAscendedShot shot = create(Ascension.HOLLOW, dragon, from);
        shot.entityData.set(MODE, 2);
        shot.entityData.set(REACH, to.subtract(from).toVector3f());
        dragon.level().addFreshEntity(shot);
    }

    private static EntityAscendedShot create(Ascension form, EntityDragonBase dragon, Vec3 from) {
        EntityAscendedShot shot = new EntityAscendedShot(PDEntities.ASCENDED_SHOT.get(), dragon.level());
        shot.setOwner(dragon);
        shot.entityData.set(FORM, AscendedLook.of(form, AscendedBreath.look(dragon)).index());
        shot.setPos(from.x, from.y - shot.getBbHeight() / 2.0F, from.z);
        return shot;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(FORM, 0);
        this.entityData.define(MODE, 0);
        this.entityData.define(REACH, new Vector3f());
    }

    public Ascension form() {
        return this.look().form;
    }

    /** A forma com a coloração de quem atirou. */
    public AscendedLook look() {
        return AscendedLook.byIndex(this.entityData.get(FORM));
    }

    public boolean holding() {
        return this.entityData.get(MODE) == 1;
    }

    public boolean isBeam() {
        return this.entityData.get(MODE) == 2;
    }

    public Vector3f beamReach() {
        return this.entityData.get(REACH);
    }

    /** Quanto do trabalho parado já passou (0..1); 0 em voo. */
    public float progress(float partialTicks) {
        int total = holdTicks(this.form());
        return this.holding() && total > 0 ? Mth.clamp((this.held + partialTicks) / total, 0.0F, 1.0F) : 0.0F;
    }

    public Vec3 center() {
        return this.position().add(0.0D, this.getBbHeight() / 2.0F, 0.0D);
    }

    /** Quanto tempo a forma trabalha parada antes de estourar. */
    public static int holdTicks(Ascension form) {
        return switch (form) {
            case STORM -> 90;
            case ETHER -> 32;
            case ABYSSAL -> 60;
            case TORNADO, VOID -> 100;
            default -> 0;
        };
    }

    /** Alcance do estouro, e do trabalho parado. */
    public static double radius(Ascension form) {
        return switch (form) {
            case ETHER -> 8.0D;
            case STORM -> 11.0D;
            case ABYSSAL, TORNADO, VOID -> 7.0D;
            case MAGMA -> 6.0D;
            default -> 5.5D;
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isBeam()) {
            if (!this.level().isClientSide && this.tickCount > BEAM_TICKS) {
                this.discard();
            }
            return;
        }
        Ascension form = this.form();
        EntityDragonBase dragon = this.owner();
        if (!this.level().isClientSide && dragon == null) {
            this.discard();
            return;
        }
        if (this.holding()) {
            this.setDeltaMovement(Vec3.ZERO);
            this.held++;
            if (this.level().isClientSide) {
                AscendedParticles.hold(this.look(), this);
            } else if (this.held >= holdTicks(form)) {
                this.burst(form, dragon);
            } else {
                this.work(form, dragon);
            }
            return;
        }
        Vec3 motion = this.getDeltaMovement();
        if (this.level().isClientSide) {
            AscendedParticles.trail(this.look(), this, motion);
        } else if (form == Ascension.PERMAFROST) {
            if (!this.crawl(dragon, motion)) {
                this.discard();
                return;
            }
        } else {
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            boolean stopped = hit.getType() != HitResult.Type.MISS && !ForgeEventFactory.onProjectileImpact(this, hit);
            if (stopped || this.tickCount >= FLIGHT_TICKS) {
                if (stopped) {
                    this.land(hit);
                }
                if (holdTicks(form) > 0) {
                    if (form == Ascension.VOID) {
                        this.sink();
                    }
                    this.entityData.set(MODE, 1);
                    this.setDeltaMovement(Vec3.ZERO);
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(), form == Ascension.STORM ? SoundEvents.LIGHTNING_BOLT_THUNDER
                            : form == Ascension.ETHER ? SoundEvents.PORTAL_TRAVEL : form == Ascension.TORNADO ? SoundEvents.PHANTOM_FLAP : form == Ascension.VOID ? SoundEvents.WARDEN_EMERGE : SoundEvents.CONDUIT_ACTIVATE, SoundSource.HOSTILE, 2.0F, 0.6F);
                } else {
                    this.burst(form, dragon);
                }
                return;
            }
        }
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
    }

    /** Para no ponto da batida; num bloco, um pouco antes dele, para o estouro enxergar em volta. */
    private void land(HitResult hit) {
        Vec3 at = hit instanceof EntityHitResult e ? e.getEntity().getBoundingBox().getCenter() : hit.getLocation();
        if (hit instanceof BlockHitResult block) {
            double off = this.form() == Ascension.STORM ? 2.5D : 0.6D;
            at = at.add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(off));
            this.onHitBlock(block);
        }
        this.setPos(at.x, at.y - this.getBbHeight() / 2.0F, at.z);
    }

    /** A poça se abre no chão: procura o piso até 16 blocos abaixo. */
    private void sink() {
        Vec3 from = this.center();
        BlockHitResult floor = this.level().clip(new net.minecraft.world.level.ClipContext(from, from.add(0.0D, -16.0D, 0.0D),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        if (floor.getType() == HitResult.Type.BLOCK) {
            this.setPos(from.x, floor.getLocation().y + 0.02D, from.z);
        }
    }

    // ------------------------------------------------------------------------------------------------ no servidor

    /** Um tique parado: a nuvem raia, a esfera de Ether e o redemoinho puxam. */
    private void work(Ascension form, EntityDragonBase dragon) {
        Vec3 at = this.center();
        double radius = radius(form);
        switch (form) {
            case STORM -> {
                if (this.held % 9 != 0) {
                    return;
                }
                List<LivingEntity> near = this.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2),
                        e -> AscendedBreath.canHit(dragon, e) && e.distanceToSqr(at) < radius * radius);
                near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
                for (LivingEntity target : near.subList(0, Math.min(3, near.size()))) {
                    Vec3 to = target.getBoundingBox().getCenter();
                    AscendedParticles.arc(this.look(), this.level(), at, to);
                    if (target.hurt(AscendedBreath.source(form, dragon), AscendedBreath.damage(dragon, 0.7F))) {
                        AscendedBreath.afflict(form, target, dragon, 1, 60);
                    }
                }
                if (!near.isEmpty() && this.held % 27 == 0) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(this.level());
                    if (bolt != null) {
                        bolt.moveTo(near.get(0).position());
                        bolt.setVisualOnly(true);
                        this.level().addFreshEntity(bolt);
                    }
                }
            }
            case TORNADO -> this.whirl(dragon, at, radius);
            case VOID -> {
                // os tentáculos agarram: puxam para o meio da poça e para baixo, e chicoteiam
                for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at.add(0.0D, 2.0D, 0.0D), radius * 2, 7.0D, radius * 2),
                        e -> AscendedBreath.canHit(dragon, e) && e.distanceToSqr(at) < radius * radius)) {
                    Vec3 way = at.subtract(target.position()).multiply(1.0D, 0.0D, 1.0D);
                    double far = way.length();
                    double resist = 1.0D - target.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
                    Vec3 pull = far < 1.0D ? Vec3.ZERO : way.scale(0.09D * Math.max(0.0D, resist) / far);
                    target.setDeltaMovement(target.getDeltaMovement().multiply(0.7D, 1.0D, 0.7D).add(pull.x, target.onGround() ? 0.0D : -0.08D, pull.z));
                    target.hurtMarked = true;
                }
                if (this.held % 12 == 6) {
                    if (!AscendedBreath.hitArea(form, dragon, at, radius * 0.95D, 0.5F, 1, 140, false).isEmpty()) {
                        this.level().playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5F, 0.5F);
                    }
                    if (AscendedBreath.canChangeBlocks(dragon)) {
                        AscendedBlocks.touch(form, dragon, BlockPos.containing(at), 5, 20);
                    }
                }
            }
            case ETHER -> GhostBreathEffects.pull(this.level(), at, dragon, radius, true);
            case ABYSSAL -> {
                GhostBreathEffects.pull(this.level(), at, dragon, radius, false);
                for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2),
                        e -> AscendedBreath.canHit(dragon, e) && e.distanceToSqr(at) < radius * radius)) {
                    // gira em volta do centro
                    Vec3 way = target.position().subtract(at);
                    Vec3 around = new Vec3(-way.z, 0.0D, way.x);
                    if (around.lengthSqr() > 0.01D) {
                        AscendedBreath.push(target, around.normalize().scale(0.16D));
                    }
                }
                if (this.held % 12 == 0) {
                    AscendedBreath.hitArea(form, dragon, at, radius * 0.7D, 0.5F, 1, 140, false);
                }
            }
            default -> {
            }
        }
    }

    /** O tornado anda até a presa mais perto, suga pela base, ergue girando e fere quem está dentro. */
    private void whirl(EntityDragonBase dragon, Vec3 at, double radius) {
        AABB column = new AABB(at.x - radius, this.getY() - 2.0D, at.z - radius, at.x + radius, this.getY() + FUNNEL + 1.0D, at.z + radius);
        List<Entity> near = this.level().getEntities(this, column, e -> e != dragon && !(e instanceof EntityAscendedShot)
                && (e instanceof LivingEntity ? AscendedBreath.canHit(dragon, e) : WindBreathEffects.swept(dragon, e)));
        LivingEntity prey = null;
        for (Entity e : near) {
            double dx = at.x - e.getX(), dz = at.z - e.getZ();
            double flat = Math.sqrt(dx * dx + dz * dz);
            if (flat > radius) {
                continue;
            }
            double up = Mth.clamp((e.getY() - this.getY()) / FUNNEL, 0.0D, 1.0D);
            Vec3 in = flat < 0.05D ? Vec3.ZERO : new Vec3(dx / flat, 0.0D, dz / flat);
            Vec3 around = new Vec3(-in.z, 0.0D, in.x);
            // embaixo suga, em cima só gira; quem chega ao topo para de subir
            double hold = flat > 1.2D + up * 2.5D ? 0.16D : -0.02D;
            WindBreathEffects.blow(e, in.scale(hold).add(around.scale(0.13D)).add(0.0D, up < 0.85D ? 0.15D : 0.02D, 0.0D), 1.0D);
            e.fallDistance = 0.0F;
            if (e instanceof LivingEntity living && (prey == null || living.distanceToSqr(this) < prey.distanceToSqr(this))) {
                prey = living;
            }
        }
        if (this.held % 12 == 0) {
            for (double y = 1.0D; y < FUNNEL; y += 3.5D) {
                AscendedBreath.hitArea(Ascension.TORNADO, dragon, new Vec3(at.x, this.getY() + y, at.z), 3.2D, 0.55F, 1, 140, false);
            }
            this.level().playSound(null, at.x, at.y, at.z, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.6F, 0.5F + this.random.nextFloat() * 0.2F);
            if (AscendedBreath.canChangeBlocks(dragon)) {
                AscendedBlocks.touch(Ascension.TORNADO, dragon, BlockPos.containing(at), 3, 20);
            }
        }
        if (prey != null) {
            Vec3 way = new Vec3(prey.getX() - at.x, 0.0D, prey.getZ() - at.z);
            if (way.lengthSqr() > 0.6D) {
                Vec3 step = way.normalize().scale(0.13D);
                Vec3 next = this.position().add(step);
                // não entra em parede
                if (this.level().getBlockState(BlockPos.containing(next.x, next.y + 0.6D, next.z)).getCollisionShape(this.level(), BlockPos.containing(next.x, next.y + 0.6D, next.z)).isEmpty()) {
                    this.setPos(next);
                }
            }
        }
    }

    private void burst(Ascension form, EntityDragonBase dragon) {
        this.level().broadcastEntityEvent(this, EVENT_BURST);
        Vec3 at = this.center();
        double radius = radius(form);
        boolean blocks = AscendedBreath.canChangeBlocks(dragon);
        float times = switch (form) {
            case MAGMA, ETHER -> 2.6F;
            case ABYSSAL, TORNADO -> 2.0F;
            case VOID -> 2.3F;
            default -> 1.8F;
        };
        List<LivingEntity> hit = AscendedBreath.hitArea(form, dragon, at, form == Ascension.STORM ? 5.0D : radius, times, form == Ascension.PHYREXIAN ? 3 : 2, 240, false);
        if (form == Ascension.MAGMA || form == Ascension.ETHER || form == Ascension.ABYSSAL) {
            for (LivingEntity target : hit) {
                Vec3 way = target.getBoundingBox().getCenter().subtract(at);
                Vec3 out = way.lengthSqr() < 0.01D ? new Vec3(0.0D, 1.0D, 0.0D) : way.normalize();
                AscendedBreath.push(target, new Vec3(out.x, 0.35D, out.z).scale(1.1D));
            }
        }
        if (form == Ascension.VOID) {
            // o grito do abismo arremessa para cima, e duas sombras ficam
            for (LivingEntity target : hit) {
                AscendedBreath.push(target, new Vec3(0.0D, 0.95D, 0.0D));
            }
            for (int k = -1; k <= 1; k += 2) {
                EntityVoidShade.rise(dragon, new Vec3(at.x + k * 1.5D, this.getY() + 0.2D, at.z), 1.1F);
            }
        }
        if (form == Ascension.TORNADO) {
            // solta tudo de uma vez: arremessa para fora e para cima
            AABB column = new AABB(at.x - radius, this.getY() - 2.0D, at.z - radius, at.x + radius, this.getY() + FUNNEL + 3.0D, at.z + radius);
            for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, column, e -> AscendedBreath.canHit(dragon, e))) {
                Vec3 out = new Vec3(target.getX() - at.x, 0.0D, target.getZ() - at.z);
                out = out.lengthSqr() < 0.01D ? new Vec3(1.0D, 0.0D, 0.0D) : out.normalize();
                AscendedBreath.push(target, new Vec3(out.x * 1.3D, 0.75D, out.z * 1.3D));
                AscendedBreath.afflict(form, target, dragon, 1, 160);
            }
        }
        BlockPos center = BlockPos.containing(at);
        switch (form) {
            case MAGMA -> {
                if (blocks) {
                    AscendedBlocks.crater(dragon, at, 2.8D);
                    AscendedBlocks.touch(form, dragon, center, 4, 90);
                }
            }
            case DECAY -> {
                AreaEffectCloud cloud = new AreaEffectCloud(this.level(), at.x, this.getY(), at.z);
                cloud.setOwner(dragon);
                cloud.setRadius(4.5F);
                cloud.setDuration(200);
                cloud.setRadiusPerTick(-0.008F);
                cloud.setWaitTime(10);
                cloud.addEffect(new MobEffectInstance(PDEffects.DECAY.get(), 160, 1));
                cloud.setFixedColor(0x5A5230);
                this.level().addFreshEntity(cloud);
                if (blocks) {
                    AscendedBlocks.touch(form, dragon, center, 5, 110);
                }
            }
            case ETHER -> {
                if (blocks) {
                    AscendedBlocks.crater(dragon, at, 3.4D);
                    AscendedBlocks.scatter(dragon, at, radius * 0.8D, 9, PDBlocks.ETHER_CRYSTAL.get().defaultBlockState());
                }
            }
            case ABYSSAL -> {
                if (blocks) {
                    AscendedBlocks.touch(form, dragon, center, 5, 60);
                }
            }
            case PHYREXIAN -> {
                if (blocks) {
                    AscendedBlocks.scatter(dragon, at, radius, 26, PDBlocks.OIL_SLICK.get().defaultBlockState());
                }
            }
            default -> {
            }
        }
        SoundEvent sound = switch (form) {
            case DECAY -> SoundEvents.WITHER_BREAK_BLOCK;
            case ABYSSAL -> SoundEvents.PLAYER_SPLASH_HIGH_SPEED;
            case PHYREXIAN -> SoundEvents.SLIME_BLOCK_BREAK;
            case TORNADO -> SoundEvents.ENDER_DRAGON_FLAP;
            case VOID -> SoundEvents.WARDEN_ROAR;
            default -> SoundEvents.GENERIC_EXPLODE;
        };
        this.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, 3.0F, form == Ascension.ETHER ? 0.5F : 0.8F);
        this.discard();
    }

    /** Permafrost: um passo pelo chão, levantando espinhos. Falso quando acabou o caminho. */
    private boolean crawl(EntityDragonBase dragon, Vec3 motion) {
        if (this.tickCount > 28) {
            return false;
        }
        Vec3 at = this.position().add(motion);
        BlockPos.MutableBlockPos pos = BlockPos.containing(at.x, this.getY() + 1.5D, at.z).mutable();
        int drop = 0;
        while (!this.level().getBlockState(pos.below()).isFaceSturdy(this.level(), pos.below(), Direction.UP)) {
            if (++drop > 14) {
                return this.tickCount < 6; // voando alto: dá alguns ticks para achar chão
            }
            pos.move(Direction.DOWN);
        }
        if (this.level().getBlockState(pos).isFaceSturdy(this.level(), pos, Direction.UP)) {
            return false; // parede
        }
        this.setPos(at.x - motion.x, pos.getY(), at.z - motion.z);
        Vec3 ground = new Vec3(at.x, pos.getY() + 0.5D, at.z);
        for (LivingEntity target : AscendedBreath.hitArea(Ascension.PERMAFROST, dragon, ground, 2.4D, 1.7F, 2, 200, false)) {
            AscendedBreath.push(target, new Vec3(motion.x * 0.3D, 0.75D, motion.z * 0.3D));
        }
        if (AscendedBreath.canChangeBlocks(dragon)) {
            BlockState spikes = IafBlockRegistry.DRAGON_ICE_SPIKES.get().defaultBlockState();
            Vec3 side = new Vec3(-motion.z, 0.0D, motion.x).normalize();
            for (int i = -1; i <= 1; i++) {
                BlockPos p = BlockPos.containing(at.x + side.x * i, pos.getY(), at.z + side.z * i);
                if ((i == 0 || this.random.nextInt(3) == 0) && this.level().getBlockState(p).isAir() && spikes.canSurvive(this.level(), p)) {
                    this.level().setBlockAndUpdate(p, spikes);
                }
            }
        }
        if (this.tickCount % 2 == 0) {
            this.level().playSound(null, ground.x, ground.y, ground.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F + this.random.nextFloat() * 0.3F);
        }
        return true;
    }

    @Nullable
    private EntityDragonBase owner() {
        return this.getOwner() instanceof EntityDragonBase dragon ? dragon : null;
    }

    @Override
    protected boolean canHitEntity(@NotNull Entity target) {
        EntityDragonBase dragon = this.owner();
        return super.canHitEntity(target) && dragon != null && AscendedBreath.canHit(dragon, target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BURST) {
            AscendedParticles.burst(this.look(), this);
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** O feixe é comprido: aparece mesmo com a ponta dele fora da tela. */
    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        if (this.isBeam()) {
            Vector3f r = this.beamReach();
            return this.getBoundingBox().expandTowards(r.x, r.y, r.z).inflate(1.5D);
        }
        return this.getBoundingBox().inflate(this.holding() ? this.form() == Ascension.TORNADO ? FUNNEL : 5.0D : 2.0D);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160.0D * 160.0D;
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
