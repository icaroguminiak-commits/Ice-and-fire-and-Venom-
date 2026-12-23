package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;
import com.github.alexthe666.iceandfire.IafConfig;
import com.github.alexthe666.iceandfire.IceAndFire;
import com.github.alexthe666.iceandfire.api.event.DragonFireEvent;
import com.github.alexthe666.iceandfire.entity.DragonType;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.github.alexthe666.iceandfire.entity.IafDragonAttacks;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import com.github.alexthe666.iceandfire.message.MessageDragonSetBurnBlock;
import com.github.alexthe666.iceandfire.message.MessageDragonSyncFire;
import com.glitchcat.poisondragons.api.IElementForgeInput;
import com.glitchcat.poisondragons.forge.ElementForgeBlock;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import com.glitchcat.poisondragons.transcend.AscendedBreath;
import com.glitchcat.poisondragons.transcend.AscendedLook;
import com.glitchcat.poisondragons.transcend.AscendedParticles;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.transcend.Transcendence;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import org.jetbrains.annotations.NotNull;

/**
 * O que os dragões deste mod têm em comum: o comportamento dos dragões de fogo e de raio do Ice and Fire (ataques, voo,
 * montaria e o protocolo de rede do sopro), com o elemento deixado para as subclasses {@link EntityPoisonDragon} e
 * {@link EntitySculkDragon}:
 * <ul>
 *     <li>{@link #breathImpact}/{@link #breathParticles}: o jato contínuo, no servidor e no cliente;</li>
 *     <li>{@link #shootCharge}: o ataque carregado;</li>
 *     <li>{@link #elementEffects}: partículas em repouso;</li>
 *     <li>{@link #variant(int)}: a variante de cor, de onde saem escamas, ovo e nome.</li>
 * </ul>
 */
public abstract class EntityElementalDragon extends EntityDragonBase {
    /** Ticks até a frente do jato alcançar o alvo (mesmo valor do Ice and Fire). */
    private static final double BREATH_TRAVEL_TICKS = 40.0D;

    protected EntityElementalDragon(EntityType<? extends EntityElementalDragon> type, Level level, DragonType element) {
        super(type, level, element, 1.0D, 1 + IafConfig.dragonAttackDamage, IafConfig.dragonHealth * 0.04D, IafConfig.dragonHealth, 0.15F, 0.4F);
        // durações dos dragões de fogo e de raio: os modelos e as animações são os deles
        ANIMATION_SPEAK = Animation.create(20);
        ANIMATION_BITE = Animation.create(35);
        ANIMATION_SHAKEPREY = Animation.create(65);
        ANIMATION_TAILWHACK = Animation.create(40);
        ANIMATION_FIRECHARGE = Animation.create(30);
        ANIMATION_WINGBLAST = Animation.create(50);
        ANIMATION_ROAR = Animation.create(40);
        ANIMATION_EPIC_ROAR = Animation.create(60);
    }

    // ---- o que cada elemento define

    public abstract DragonVariant variant(int index);

    /** Criaturas que ele caça além de jogadores e aldeões. */
    protected abstract TagKey<EntityType<?>> targets();

    protected abstract void playBreathSound();

    /** A carga (o ataque "cuspe" do Ice and Fire) sai da boca na direção dada, que não precisa estar normalizada. */
    protected abstract void shootCharge(double dirX, double dirY, double dirZ);

    /** O jato acertou {@code pos} (servidor, a cada tique). */
    protected abstract void breathImpact(Vec3 pos);

    /** Um tique do jato, da boca até {@code end} (cliente); {@code impact} = já bateu no alvo ou num bloco. */
    protected abstract void breathParticles(Vec3 head, Vec3 end, boolean impact);

    /**
     * Quanto detalhe as partículas em {@code at} merecem (0..1): todas de perto, menos de longe. O cliente troca esta conta
     * na preparação dele.
     */
    public static java.util.function.ToDoubleFunction<Vec3> particleDetail = at -> 1.0D;

    /** Quantas partículas soltar de {@code count}, pelo detalhe do lugar (pelo menos uma, se havia alguma). */
    public static int detailed(int count, double detail) {
        return count <= 0 ? 0 : Math.max(1, (int) Math.round(count * detail));
    }

    /** Quanto cada partícula cresce para o jato continuar cheio quando há menos delas. */
    public static float swell(double detail) {
        return (float) Math.min(1.7D, 1.0D / Math.sqrt(detail));
    }

    /** Efeitos em repouso (cliente, a cada tique). */
    protected void elementEffects() {
    }

    /** Partícula da morte e da baforada dos filhotes. */
    protected abstract ParticleOptions puff();

    protected abstract ResourceLocation skeletonLoot();

    protected abstract ResourceLocation maleLoot();

    protected abstract ResourceLocation femaleLoot();

    public final DragonVariant currentVariant() {
        return this.variant(this.getVariant());
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    protected boolean shouldTarget(Entity entity) {
        if (entity instanceof EntityDragonBase other && !this.isTame()) {
            return entity.getType() != this.getType() && this.getBbWidth() >= entity.getBbWidth() && !other.isMobDead();
        }
        return entity instanceof Player || entity.getType().is(this.targets()) || !this.isTame() && DragonUtils.isVillager(entity);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Ataques
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public boolean doHurtTarget(@NotNull Entity target) {
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (!this.isPlayingAttackAnimation()) {
            switch (this.groundAttack) {
                case BITE -> this.setAnimation(ANIMATION_BITE);
                case TAIL_WHIP -> this.setAnimation(ANIMATION_TAILWHACK);
                case SHAKE_PREY -> {
                    boolean grabbed = false;
                    if (this.random.nextInt(2) == 0
                            && this.isDirectPathBetweenPoints(this, this.position().add(0.0D, this.getBbHeight() / 2.0F, 0.0D),
                            target.position().add(0.0D, target.getBbHeight() / 2.0F, 0.0D))
                            && target.getBbWidth() < this.getBbWidth() * 0.5F && this.getControllingPassenger() == null
                            && this.getDragonStage() > 1 && !(target instanceof EntityDragonBase) && !DragonUtils.isAnimaniaMob(target)) {
                        this.setAnimation(ANIMATION_SHAKEPREY);
                        grabbed = true;
                        target.startRiding(this);
                    }
                    if (!grabbed) {
                        this.groundAttack = IafDragonAttacks.Ground.BITE;
                        this.setAnimation(ANIMATION_BITE);
                    }
                }
                case WING_BLAST -> this.setAnimation(ANIMATION_WINGBLAST);
                default -> {
                }
            }
        }
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        LivingEntity target = this.getTarget();
        if (!this.level().isClientSide && target != null) {
            float reach = 2.5F + this.getRenderSize() * 0.33F;
            if (this.getBoundingBox().inflate(reach).intersects(target.getBoundingBox())) {
                this.doHurtTarget(target);
            }
            if (this.groundAttack == IafDragonAttacks.Ground.FIRE && (this.usingGroundAttack || this.onGround())) {
                this.breathAtMob(target);
            }
            if (this.airAttack == IafDragonAttacks.Air.TACKLE && !this.usingGroundAttack && this.distanceToSqr(target) < 100.0D) {
                double difX = target.getX() - this.getX();
                double difY = target.getY() + target.getBbHeight() - this.getY();
                double difZ = target.getZ() - this.getZ();
                this.setDeltaMovement(this.getDeltaMovement().add(difX * 0.1D, difY * 0.1D, difZ * 0.1D));
                float tackleReach = 1.0F + this.getRenderSize() * 0.5F;
                if (this.getBoundingBox().inflate(tackleReach).intersects(target.getBoundingBox())) {
                    this.doHurtTarget(target);
                    this.usingGroundAttack = true;
                    this.randomizeAttacks();
                    this.setFlying(false);
                    this.setHovering(false);
                }
            }
        }
        if (this.level().isClientSide) {
            this.elementEffects();
        }
    }

    private void breathAtMob(LivingEntity target) {
        boolean groundBreath = this.usingGroundAttack && this.groundAttack == IafDragonAttacks.Ground.FIRE;
        boolean airBreath = !this.usingGroundAttack
                && (this.airAttack == IafDragonAttacks.Air.SCORCH_STREAM || this.airAttack == IafDragonAttacks.Air.HOVER_BLAST);
        if (groundBreath || airBreath) {
            if (this.usingGroundAttack && this.getRandom().nextInt(5) == 0 || !this.usingGroundAttack && this.airAttack == IafDragonAttacks.Air.HOVER_BLAST) {
                if (this.getAnimation() != ANIMATION_FIRECHARGE) {
                    this.setAnimation(ANIMATION_FIRECHARGE);
                } else if (this.getAnimationTick() == 20) {
                    this.setYRot(this.yBodyRot);
                    Vec3 head = this.getHeadPosition();
                    this.launchCharge(target.getX() - head.x, target.getY() - head.y, target.getZ() - head.z);
                    if (!target.isAlive()) {
                        this.setBreathingFire(false);
                    }
                    this.randomizeAttacks();
                }
            } else if (this.isBreathingFire()) {
                if (this.isActuallyBreathingFire()) {
                    this.setYRot(this.yBodyRot);
                    if (this.tickCount % 5 == 0) {
                        this.playBreathSound();
                    }
                    this.stimulateFire(target.getX(), target.getY(), target.getZ(), 1);
                    if (!target.isAlive()) {
                        this.setBreathingFire(false);
                        this.randomizeAttacks();
                    }
                }
            } else {
                this.setBreathingFire(true);
            }
        }
        this.lookAt(target, 360.0F, 360.0F);
    }

    @Override
    protected void breathFireAtPos(BlockPos target) {
        if (this.isBreathingFire()) {
            if (this.isActuallyBreathingFire()) {
                this.setYRot(this.yBodyRot);
                if (this.fireTicks % 7 == 0) {
                    this.playBreathSound();
                }
                this.stimulateFire(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D, 1);
            }
        } else {
            this.setBreathingFire(true);
        }
    }

    @Override
    public void riderShootFire(Entity controller) {
        if (this.getRandom().nextInt(5) == 0 && !this.isBaby()) {
            if (this.getAnimation() != ANIMATION_FIRECHARGE) {
                this.setAnimation(ANIMATION_FIRECHARGE);
            } else if (this.getAnimationTick() == 20) {
                this.setYRot(this.yBodyRot);
                Vec3 look = controller.getLookAngle();
                this.launchCharge(look.x, look.y, look.z);
            }
        } else if (this.isBreathingFire()) {
            if (this.isActuallyBreathingFire()) {
                this.setYRot(this.yBodyRot);
                if (this.fireTicks % 7 == 0) {
                    this.playBreathSound();
                }
                HitResult hit = this.rayTraceRider(controller, 10 * this.getDragonStage(), 1.0F);
                if (hit != null) {
                    this.stimulateFire(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, 1);
                }
            }
        } else {
            this.setBreathingFire(true);
        }
    }

    /**
     * Mesmo protocolo dos dragões do Ice and Fire: 1/2 = jato (servidor/cliente avisa o outro lado), 3/4/5 = carga.
     * O servidor aplica os efeitos; o cliente desenha.
     */
    @Override
    public void stimulateFire(double burnX, double burnY, double burnZ, int syncType) {
        if (MinecraftForge.EVENT_BUS.post(new DragonFireEvent(this, burnX, burnY, burnZ))) {
            return;
        }
        boolean client = this.level().isClientSide;
        if (syncType == 1 && !client) {
            IceAndFire.sendMSGToAll(new MessageDragonSyncFire(this.getId(), burnX, burnY, burnZ, 0));
        }
        if (syncType == 2 && client) {
            IceAndFire.NETWORK_WRAPPER.sendToServer(new MessageDragonSyncFire(this.getId(), burnX, burnY, burnZ, 0));
        }
        if (syncType == 3 && !client) {
            IceAndFire.sendMSGToAll(new MessageDragonSyncFire(this.getId(), burnX, burnY, burnZ, 5));
        }
        if (syncType == 4 && client) {
            IceAndFire.NETWORK_WRAPPER.sendToServer(new MessageDragonSyncFire(this.getId(), burnX, burnY, burnZ, 5));
        }

        if (syncType > 2 && syncType < 6) {
            if (this.getAnimation() != ANIMATION_FIRECHARGE) {
                this.setAnimation(ANIMATION_FIRECHARGE);
            } else if (this.getAnimationTick() == 20) {
                this.setYRot(this.yBodyRot);
                Vec3 head = this.getHeadPosition();
                this.launchCharge(burnX - head.x, burnY - head.y, burnZ - head.z);
                this.randomizeAttacks();
            }
        } else {
            this.breathStream(burnX, burnY, burnZ);
        }
    }

    /** O ataque carregado: o da espécie ou, transcendido, o da forma. */
    private void launchCharge(double dx, double dy, double dz) {
        Ascension form = Transcendence.form(this);
        if (form == null) {
            this.shootCharge(dx, dy, dz);
        } else if (!this.level().isClientSide) {
            this.playBreathSound();
            AscendedBreath.charge(form, this, this.getHeadPosition(), new Vec3(dx, dy, dz));
        }
    }

    /**
     * Um tique de sopro no servidor, para quem não sopra em jato: dispara (quando for a hora) e devolve true. Não é chamado
     * enquanto o sopro alimenta uma forja.
     */
    protected boolean shootBreath(Vec3 head, Vec3 target) {
        return false;
    }

    /** Um tique do jato: a frente avança da boca até o alvo em {@link #BREATH_TRAVEL_TICKS} e para no primeiro bloco. */
    private void breathStream(double burnX, double burnY, double burnZ) {
        this.getNavigation().stop();
        this.burnParticleX = burnX;
        this.burnParticleY = burnY;
        this.burnParticleZ = burnZ;
        Vec3 head = this.getHeadPosition();
        Vec3 target = new Vec3(burnX, burnY, burnZ);
        double progress = Mth.clamp(this.burnProgress / BREATH_TRAVEL_TICKS, 0.0D, 1.0D);
        Vec3 front = head.add(target.subtract(head).scale(progress));
        BlockHitResult hit = this.level().clip(new ClipContext(head, front, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean blocked = hit.getType() == HitResult.Type.BLOCK;
        boolean reached = blocked || progress >= 1.0D;

        Ascension form = Transcendence.form(this);
        if (form != null) {
            Vec3 end = blocked ? hit.getLocation() : front;
            if (this.level().isClientSide) {
                AscendedParticles.jet(AscendedLook.of(this), this, head, end, reached);
            } else if (!blocked || !this.feedForge(hit.getBlockPos())) {
                AscendedBreath.tick(form, this, head, end, blocked, reached);
            }
        } else if (this.level().isClientSide) {
            this.breathParticles(head, blocked ? hit.getLocation() : front, reached);
        } else if (blocked && this.feedForge(hit.getBlockPos()) || this.shootBreath(head, target)) {
            // a forja recebeu o sopro, ou este dragão sopra em disparos
            return;
        } else if (blocked) {
            this.breathImpact(hit.getLocation());
        } else if (reached) {
            // alvo alcançado: o sopro se espalha em volta, como as chamas do Ice and Fire
            this.breathImpact(target.add(this.random.nextFloat() * 3.0F - 1.5F, this.random.nextFloat() * 3.0F - 1.5F, this.random.nextFloat() * 3.0F - 1.5F));
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Forja dracônica do elemento
    // ------------------------------------------------------------------------------------------------------------

    /**
     * O jato bateu num bloco da forja: a abertura do mesmo elemento ali perto recebe o sopro e o resto do impacto não
     * acontece (nada de nuvem, sculk ou dano em volta da forja). Fora da forja, não custa nada.
     */
    private boolean feedForge(BlockPos pos) {
        if (!(this.level().getBlockState(pos).getBlock() instanceof ElementForgeBlock) && this.burningTarget == null) {
            return false;
        }
        boolean fed = false;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (this.level().getBlockEntity(p) instanceof IElementForgeInput input && input.dragon().id.equals(this.dragonType.getName())) {
                input.onHitWithBreath();
                fed = true;
            }
        }
        return fed;
    }

    /**
     * Igual ao do Ice and Fire, mas o alvo válido é a abertura da forja deste elemento ({@link IElementForgeInput}),
     * que define {@code burningTarget} nos dragões domados ou acorrentados por perto.
     */
    @Override
    protected void updateBurnTarget() {
        if (this.burningTarget == null || this.isSleeping() || this.isModelDead() || this.isBaby()) {
            return;
        }
        BlockPos target = this.burningTarget;
        double x = target.getX() + 0.5D;
        double y = target.getY() + 0.5D;
        double z = target.getZ() + 0.5D;
        float maxDist = 115 * this.getDragonStage();
        if (this.level().getBlockEntity(target) instanceof IElementForgeInput input && input.dragon().id.equals(this.dragonType.getName())
                && input.isAssembled() && this.distanceToSqr(x, y, z) < maxDist && this.canPositionBeSeen(x, y, z)) {
            this.getLookControl().setLookAt(x, y, z, 180.0F, 180.0F);
            this.breathFireAtPos(target);
            this.setBreathingFire(true);
            return;
        }
        if (!this.level().isClientSide) {
            IceAndFire.sendMSGToAll(new MessageDragonSetBurnBlock(this.getId(), true, target));
        }
        this.burningTarget = null;
    }

    @Override
    public boolean isFuelingForge() {
        return this.burningTarget != null && this.level().getBlockEntity(this.burningTarget) instanceof IElementForgeInput;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Partículas (cliente) e animações
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected void spawnDeathParticles() {
        if (!this.level().isClientSide) {
            return;
        }
        for (int k = 0; k < 3; ++k) {
            this.level().addParticle(this.puff(),
                    this.getX() + this.random.nextFloat() * this.getBbWidth() * 2.0F - this.getBbWidth(),
                    this.getY() + this.random.nextFloat() * this.getBbHeight(),
                    this.getZ() + this.random.nextFloat() * this.getBbWidth() * 2.0F - this.getBbWidth(),
                    this.random.nextGaussian() * 0.02D, this.random.nextGaussian() * 0.02D, this.random.nextGaussian() * 0.02D);
        }
    }

    /** O filhote ainda não sopra: só solta uma baforada fraca. */
    @Override
    protected void spawnBabyParticles() {
        Vec3 head = this.getHeadPosition();
        float yaw = (this.getYRot() + 90.0F) * Mth.DEG_TO_RAD;
        for (int i = 0; i < 5; ++i) {
            double speed = 0.02D + i * 0.01D;
            this.level().addParticle(this.puff(), head.x, head.y, head.z,
                    Mth.cos(yaw) * speed, 0.01D, Mth.sin(yaw) * speed);
        }
    }

    @Override
    public Animation[] getAnimations() {
        return new Animation[]{IAnimatedEntity.NO_ANIMATION, ANIMATION_EAT, ANIMATION_SPEAK, ANIMATION_BITE, ANIMATION_SHAKEPREY,
                ANIMATION_TAILWHACK, ANIMATION_FIRECHARGE, ANIMATION_WINGBLAST, ANIMATION_ROAR, ANIMATION_EPIC_ROAR};
    }

    // ------------------------------------------------------------------------------------------------------------
    // Variante, loot e ovo
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public String getVariantName(int variant) {
        return this.variant(variant).id() + "_";
    }

    @Override
    public Item getVariantScale(int variant) {
        return this.variant(variant).scaleItem();
    }

    @Override
    public Item getVariantEgg(int variant) {
        return this.variant(variant).eggItem();
    }

    @Override
    public ResourceLocation getDeadLootTable() {
        if (this.getDeathStage() >= this.getAgeInDays() / 5 / 2) {
            return this.skeletonLoot();
        }
        return this.isMale() ? this.maleLoot() : this.femaleLoot();
    }

    @Override
    public EntityDragonEgg createEgg(EntityDragonBase mate) {
        DragonVariant variant = this.variant(this.getRandom().nextInt(4));
        EntityVariantEgg egg = variant.eggEntity().create(this.level());
        if (egg == null) {
            return null;
        }
        egg.setVariant(variant);
        egg.setPos(Math.floor(this.getX()) + 0.5D, Math.floor(this.getY()) + 1, Math.floor(this.getZ()) + 0.5D);
        GeneticsHooks.onEggCreated(this, mate, egg);
        return egg;
    }
}
