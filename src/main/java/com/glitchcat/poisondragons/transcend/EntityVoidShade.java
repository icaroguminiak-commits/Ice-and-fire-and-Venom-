package com.glitchcat.poisondragons.transcend;

import java.util.List;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.CompoundTag;
import com.mojang.authlib.GameProfile;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.Comparator;

/**
 * Uma sombra: o que sobra, no vazio, de quem morreu esvaziado pelo Dragão do Vazio. Atravessa paredes, luta pelo dragão que a
 * chamou por meio minuto e então volta para dentro dele, devolvendo um pouco de vida. Não é salva com o mundo.
 */
public class EntityVoidShade extends Mob {
    public static final int LIFE = 600;
    /** Fração da vida máxima do dragão que a sombra devolve ao voltar. */
    public static final float RETURN_HEAL = 0.02F;
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(EntityVoidShade.class, EntityDataSerializers.FLOAT);

    /** De quem é a sombra: o perfil do jogador que morreu (com a skin) e as camadas dela que ele mostra. Vazio nas outras. */
    private static final EntityDataAccessor<CompoundTag> LIKENESS = SynchedEntityData.defineId(EntityVoidShade.class, EntityDataSerializers.COMPOUND_TAG);

    /** Coloração do dragão que a chamou. */
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(EntityVoidShade.class, EntityDataSerializers.INT);

    @Nullable
    private GameProfile likeness;
    private int shownParts;
    /** Só no cliente: a textura e o modelo, resolvidos uma vez ({@code client.render.ShadeSkin}). */
    @Nullable
    public Object skin;

    @Nullable
    private EntityDragonBase dragon;
    @Nullable
    private LivingEntity prey;
    private int nextHit;

    public EntityVoidShade(EntityType<? extends EntityVoidShade> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noPhysics = true;
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.5D);
    }

    /** Uma sombra sai de {@code at}, se o dragão ainda não tem todas as que pode ter. */
    @Nullable
    public static EntityVoidShade rise(EntityDragonBase dragon, Vec3 at, float size) {
        if (!(dragon.level() instanceof ServerLevel level) || count(dragon) >= PDConfig.VOID_SHADES.get()) {
            return null;
        }
        EntityVoidShade shade = new EntityVoidShade(PDEntities.VOID_SHADE.get(), level);
        shade.dragon = dragon;
        shade.entityData.set(SIZE, Mth.clamp(size, 0.6F, 2.2F));
        shade.entityData.set(LOOK, AscendedBreath.look(dragon));
        shade.refreshDimensions();
        shade.moveTo(at.x, at.y, at.z, dragon.getRandom().nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(shade);
        AscendedParticles.shades(shade.look(), level, at.add(0.0D, shade.getBbHeight() / 2.0D, 0.0D), 26, shade.getBbWidth());
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 1.6F, 0.5F);
        return shade;
    }

    /**
     * A sombra de quem morreu esvaziado. A de um jogador é uma cópia dele, do tamanho dele; se o dragão já tem todas as
     * sombras que pode ter, uma das outras dá lugar a ela.
     */
    @Nullable
    public static EntityVoidShade riseFrom(EntityDragonBase dragon, LivingEntity dead) {
        if (!(dead instanceof Player player)) {
            return rise(dragon, dead.position(), dead.getBbHeight() / 1.6F);
        }
        if (PDConfig.VOID_SHADES.get() > 0 && count(dragon) >= PDConfig.VOID_SHADES.get()) {
            of(dragon).stream().filter(s -> s.likeness == null).max(Comparator.comparingInt(s -> s.tickCount)).ifPresent(EntityVoidShade::vanish);
        }
        EntityVoidShade shade = rise(dragon, dead.position(), 1.8F / 1.6F * player.getScale());
        if (shade != null) {
            CompoundTag tag = NbtUtils.writeGameProfile(new CompoundTag(), player.getGameProfile());
            int parts = 0;
            for (PlayerModelPart part : PlayerModelPart.values()) {
                parts |= player.isModelPartShown(part) ? part.getMask() : 0;
            }
            tag.putInt("Parts", parts);
            shade.entityData.set(LIKENESS, tag);
            shade.moveTo(dead.getX(), dead.getY(), dead.getZ(), dead.getYRot(), 0.0F);
        }
        return shade;
    }

    /** O Dragão do Vazio na coloração de quem chamou esta sombra. */
    AscendedLook look() {
        return AscendedLook.of(Ascension.VOID, this.entityData.get(LOOK));
    }

    private static List<EntityVoidShade> of(EntityDragonBase dragon) {
        return dragon.level().getEntitiesOfClass(EntityVoidShade.class, dragon.getBoundingBox().inflate(64.0D), s -> s.dragon == dragon && s.isAlive());
    }

    /** O jogador de quem esta sombra é a cópia, ou null. */
    @Nullable
    public GameProfile likeness() {
        return this.likeness;
    }

    public boolean shows(PlayerModelPart part) {
        return (this.shownParts & part.getMask()) != 0;
    }

    public static int count(EntityDragonBase dragon) {
        return of(dragon).size();
    }

    @Nullable
    public EntityDragonBase dragon() {
        return this.dragon;
    }

    public float size() {
        return this.entityData.get(SIZE);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SIZE, 1.0F);
        this.entityData.define(LOOK, 0);
        this.entityData.define(LIKENESS, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SIZE.equals(key)) {
            this.refreshDimensions();
        } else if (LIKENESS.equals(key)) {
            CompoundTag tag = this.entityData.get(LIKENESS);
            this.likeness = tag.isEmpty() ? null : NbtUtils.readGameProfile(tag);
            this.shownParts = tag.getInt("Parts");
            this.skin = null;
        }
    }

    @Override
    public @NotNull EntityDimensions getDimensions(@NotNull Pose pose) {
        return super.getDimensions(pose).scale(this.size());
    }

    @Override
    public void tick() {
        this.noPhysics = true;
        super.tick();
        this.setNoGravity(true);
        if (this.level().isClientSide) {
            AscendedParticles.shadeTrail(this);
        }
    }

    @Override
    protected void customServerAiStep() {
        EntityDragonBase d = this.dragon;
        if (d == null || !d.isAlive() || d.isModelDead() || d.level() != this.level() || Transcendence.form(d) != Ascension.VOID) {
            this.vanish();
            return;
        }
        boolean back = this.tickCount > LIFE || this.distanceToSqr(d) > 60.0D * 60.0D;
        if (!back && (this.prey == null || !this.prey.isAlive() || !AscendedBreath.canHit(d, this.prey) || this.tickCount % 20 == 0)) {
            this.prey = this.choose(d);
        }
        Vec3 goal;
        double pace;
        if (back) {
            goal = d.getBoundingBox().getCenter();
            pace = 0.16D;
            if (this.getBoundingBox().inflate(0.5D).intersects(d.getBoundingBox())) {
                d.heal(d.getMaxHealth() * RETURN_HEAL);
                this.vanish();
                return;
            }
        } else if (this.prey != null) {
            goal = this.prey.getBoundingBox().getCenter();
            pace = 0.12D;
        } else {
            // sem ninguém para caçar: ronda o dragão
            double a = this.tickCount * 0.03D + this.getId() * 1.7D, r = 3.0D + d.getBbWidth();
            goal = d.position().add(Math.cos(a) * r, d.getBbHeight() * 0.6D + Math.sin(a * 1.7D), Math.sin(a) * r);
            pace = 0.05D;
        }
        Vec3 way = goal.subtract(this.getBoundingBox().getCenter());
        double far = way.length();
        if (far > 0.05D) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.82D).add(way.scale(Math.min(pace, far * 0.1D) / far)));
            float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
            this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 18.0F));
            this.yBodyRot = this.getYRot();
            this.setYHeadRot(this.getYRot());
        }
        if (!back && this.prey != null && this.tickCount >= this.nextHit && this.getBoundingBox().inflate(0.45D).intersects(this.prey.getBoundingBox())) {
            this.nextHit = this.tickCount + 20;
            this.prey.invulnerableTime = 0;
            if (this.prey.hurt(AscendedBreath.source(Ascension.VOID, d), AscendedBreath.damage(d, 0.35F))) {
                AscendedBreath.afflict(Ascension.VOID, this.prey, d, 1, 120);
            }
            this.playSound(SoundEvents.PHANTOM_BITE, 0.8F, 0.6F);
        }
    }

    /** O alvo do dragão, quem já está esvaziado ou o monstro mais perto. */
    @Nullable
    private LivingEntity choose(EntityDragonBase d) {
        LivingEntity target = d.getTarget();
        if (target != null && target.isAlive() && AscendedBreath.canHit(d, target)) {
            return target;
        }
        AABB area = d.getBoundingBox().inflate(24.0D);
        return this.level().getEntitiesOfClass(LivingEntity.class, area, e -> e.isAlive() && e != this && !(e instanceof EntityVoidShade)
                        && (e instanceof Enemy || e.hasEffect(PDEffects.HOLLOWED.get()) && !(e instanceof Player)) && AscendedBreath.canHit(d, e))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private void vanish() {
        if (this.level() instanceof ServerLevel level) {
            AscendedParticles.shades(this.look(), level, this.getBoundingBox().getCenter(), 18, this.getBbWidth());
        }
        this.discard();
    }

    @Override
    public void die(@NotNull DamageSource source) {
        super.die(source);
        this.vanish();
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.isInvulnerableTo(source);
        }
        Entity by = source.getEntity();
        return by == null || by == this.dragon || by instanceof EntityVoidShade || this.dragon != null && this.dragon.isOwnedBy(by instanceof LivingEntity l ? l : null)
                || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(@NotNull Entity entity) {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }
}
