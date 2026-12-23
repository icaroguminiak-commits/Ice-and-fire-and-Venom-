package com.glitchcat.poisondragons.transcend;

import com.github.alexthe666.iceandfire.api.event.DragonFireDamageWorldEvent;
import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.props.EntityDataProvider;
import com.github.alexthe666.iceandfire.entity.tile.TileEntityDragonforgeInput;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.item.ItemVariantScaleArmor;
import com.glitchcat.poisondragons.entity.WindBreathEffects;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * O sopro das formas transcendidas, no servidor. Continua sendo sopro de dragão (jato contínuo e ataque carregado, com o
 * dano do mesmo elemento, então vantagens, forja e armaduras de escama continuam valendo); muda o que ele faz:
 * <ul>
 *     <li><b>Magma</b>: queima e amolece a armadura (Derretido); carga = bomba de lava que abre uma cratera incandescente.</li>
 *     <li><b>Permafrost</b>: congela aos poucos até prender no gelo; carga = uma fileira de espinhos que rasga o chão.</li>
 *     <li><b>Tempestade</b>: vendaval que empurra e raio que pula entre os alvos; carga = nuvem que fica raiando no lugar.</li>
 *     <li><b>Decadência</b>: Apodrecimento, que come a vida máxima; carga = esporo que deixa uma nuvem de podridão.</li>
 *     <li><b>Ether</b>: Corrupção Etérea em cinco níveis, sem ninguém imune, e cristais de Ether onde bate; carga = um
 *     Hollow em miniatura, a esfera negra que engole tudo e implode.</li>
 *     <li><b>Abissal</b>: Pressão Abissal, que esmaga e tira o ar; carga = redemoinho.</li>
 *     <li><b>Phyrexian</b>: óleo reluzente, um marcador por acerto; com dez, a criatura é completada. Carga = esfera de óleo.</li>
 *     <li><b>Hollow</b>: jato que atravessa os alvos; carga = Cero, um feixe instantâneo.</li>
 *     <li><b>Tornado</b>: vórtice que puxa para o eixo, gira e carrega quem está em volta; carga = um tornado que anda, ergue
 *     as presas e as arremessa.</li>
 *     <li><b>Vazio</b>: Esvaziado, até tirar a vontade da presa; quem morre assim deixa uma sombra que luta pelo dragão
 *     ({@link EntityVoidShade}). Carga = uma poça de vazio de onde saem tentáculos, que termina num grito.</li>
 * </ul>
 */
public final class AscendedBreath {
    /** Marcadores de óleo que completam uma criatura. */
    public static final int COMPLEAT_AT = 10;
    /** Alcance do Cero (blocos). */
    public static final double CERO_RANGE = 56.0D;
    private static final double REACH = 4.5D;

    private AscendedBreath() {
    }

    // ------------------------------------------------------------------------------------------------ jato contínuo

    /**
     * Um tique do jato de um dragão do Ice and Fire transcendido, nos dois lados. A frente avança da boca ao alvo em 40
     * ticks e para no primeiro bloco, como a dos dragões deste mod.
     */
    public static void nativeStream(Ascension form, EntityDragonBase dragon, double x, double y, double z) {
        dragon.getNavigation().stop();
        dragon.burnParticleX = x;
        dragon.burnParticleY = y;
        dragon.burnParticleZ = z;
        Vec3 head = dragon.getHeadPosition();
        Vec3 target = new Vec3(x, y, z);
        double progress = Mth.clamp(dragon.burnProgress / 40.0D, 0.0D, 1.0D);
        Vec3 front = head.add(target.subtract(head).scale(progress));
        BlockHitResult hit = dragon.level().clip(new ClipContext(head, front, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
        boolean blocked = hit.getType() == HitResult.Type.BLOCK;
        if (dragon.level().isClientSide) {
            AscendedParticles.jet(AscendedLook.of(dragon), dragon, head, blocked ? hit.getLocation() : front, blocked || progress >= 1.0D);
        } else if (blocked && feedNativeForge(dragon, hit.getBlockPos())) {
            return;
        } else {
            tick(form, dragon, head, blocked ? hit.getLocation() : front, blocked, progress >= 1.0D);
        }
    }

    /** A forja dracônica do Ice and Fire recebe o sopro do mesmo elemento, e o resto do impacto não acontece. */
    private static boolean feedNativeForge(EntityDragonBase dragon, BlockPos pos) {
        boolean fed = false;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (dragon.level().getBlockEntity(p) instanceof TileEntityDragonforgeInput input && matches(dragon, dragon.level().getBlockState(p).getBlock())) {
                input.onHitWithFlame();
                fed = true;
            }
        }
        return fed;
    }

    private static boolean matches(EntityDragonBase dragon, Block input) {
        return switch (dragon.dragonType.getName()) {
            case "fire" -> input == IafBlockRegistry.DRAGONFORGE_FIRE_INPUT.get();
            case "ice" -> input == IafBlockRegistry.DRAGONFORGE_ICE_INPUT.get();
            default -> input == IafBlockRegistry.DRAGONFORGE_LIGHTNING_INPUT.get();
        };
    }

    /**
     * Um tique do jato no servidor.
     *
     * @param end     até onde o jato chegou
     * @param blocked parou num bloco
     * @param reached a frente alcançou o alvo
     */
    public static void tick(Ascension form, EntityDragonBase dragon, Vec3 head, Vec3 end, boolean blocked, boolean reached) {
        if (form == Ascension.HOLLOW) {
            // o jato do Hollow fere o caminho inteiro, e atravessa
            pierce(form, dragon, head, end, 0.9D, 1.0F, 1, 100);
        }
        if (!blocked && !reached) {
            return;
        }
        BlockPos center = BlockPos.containing(end);
        if (MinecraftForge.EVENT_BUS.post(new DragonFireDamageWorldEvent(dragon, center.getX(), center.getY(), center.getZ()))) {
            return;
        }
        List<LivingEntity> hit = hitArea(form, dragon, end, REACH, 1.0F, 1, 160, true);
        if (form == Ascension.STORM) {
            Vec3 way = end.subtract(head).normalize();
            for (LivingEntity target : hit) {
                push(target, way.scale(0.9D).add(0.0D, 0.35D, 0.0D));
            }
            if (!hit.isEmpty() || dragon.tickCount % 10 == 0) {
                chain(form, dragon, end, hit, 4, 0.6F);
            }
        }
        if (form == Ascension.TORNADO) {
            WindBreathEffects.vortex(dragon, head, end, REACH + 1.5D, 0.55D);
        }
        if (canChangeBlocks(dragon)) {
            AscendedBlocks.touch(form, dragon, center, 3, 3);
        }
    }

    // ------------------------------------------------------------------------------------------------ ataque carregado

    /** O ataque carregado da forma, saindo de {@code from} na direção {@code dir} (servidor). */
    public static void charge(Ascension form, EntityDragonBase dragon, Vec3 from, Vec3 dir) {
        if (dragon.level().isClientSide || dir.lengthSqr() < 1.0E-9D) {
            return;
        }
        Vec3 way = dir.normalize();
        if (form == Ascension.HOLLOW) {
            cero(dragon, from, way);
        } else {
            EntityAscendedShot.shoot(form, dragon, from, way);
        }
    }

    /** Cero: um feixe na hora, que atravessa todas as criaturas até bater num bloco e explode lá. */
    private static void cero(EntityDragonBase dragon, Vec3 from, Vec3 dir) {
        Level level = dragon.level();
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(dir.scale(CERO_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
        Vec3 end = hit.getLocation();
        EntityAscendedShot.beam(dragon, from, end);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3.0F, 1.5F);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 3.0F, 0.6F);
        pierce(Ascension.HOLLOW, dragon, from, end, 1.6D, 3.2F, 2, 200);
        if (hit.getType() == HitResult.Type.BLOCK) {
            Vec3 at = end.subtract(dir.scale(0.6D));
            hitArea(Ascension.HOLLOW, dragon, at, 3.5D, 1.4F, 1, 120, false);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 3.0F, 0.9F);
            if (canChangeBlocks(dragon)) {
                AscendedBlocks.crater(dragon, at, 2.6D);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ acertos

    /** Dano de um acerto do jato (antes do bônus do estágio 7, que entra com o golpe). */
    public static float damage(EntityDragonBase dragon, float times) {
        return (float) (PDConfig.ASCENDED_BREATH_DAMAGE.get() * dragon.getDragonStage() * times);
    }

    public static DamageSource source(Ascension form, EntityDragonBase dragon) {
        Player rider = dragon.getRidingPlayer();
        return PDDamageTypes.source(dragon.level(), form.element.breath, dragon, rider != null ? rider : dragon);
    }

    /**
     * Fere e afeta quem está a até {@code reach} de {@code center}.
     *
     * @param fromDragon quem precisa enxergar o alvo: o dragão (jato) ou o centro (explosões)
     * @return quem levou dano de verdade
     */
    public static List<LivingEntity> hitArea(Ascension form, EntityDragonBase dragon, Vec3 center, double reach, float times, int levels, int ticks,
                                             boolean fromDragon) {
        List<LivingEntity> hurt = new ArrayList<>();
        DamageSource source = source(form, dragon);
        float damage = damage(dragon, times);
        for (LivingEntity target : dragon.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, reach * 2, reach * 2, reach * 2))) {
            if (!canHit(dragon, target) || !(fromDragon ? dragon.hasLineOfSight(target) : sees(center, target))) {
                continue;
            }
            double near = 1.0D;
            if (!fromDragon) {
                double dist = Math.max(0.0D, target.getBoundingBox().getCenter().distanceTo(center) - target.getBbWidth() / 2.0D);
                if (dist > reach) {
                    continue;
                }
                near = 1.0D - 0.5D * dist / reach;
            }
            if (target.hurt(source, (float) (damage * near))) {
                afflict(form, target, dragon, levels, ticks);
                hurt.add(target);
            }
        }
        return hurt;
    }

    /** Fere quem o segmento {@code from}-{@code to} atravessa, com {@code width} de folga. */
    private static void pierce(Ascension form, EntityDragonBase dragon, Vec3 from, Vec3 to, double width, float times, int levels, int ticks) {
        DamageSource source = source(form, dragon);
        float damage = damage(dragon, times);
        for (LivingEntity target : dragon.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(width))) {
            AABB box = target.getBoundingBox().inflate(width);
            if (canHit(dragon, target) && (box.contains(from) || box.clip(from, to).isPresent()) && target.hurt(source, damage)) {
                afflict(form, target, dragon, levels, ticks);
            }
        }
    }

    /** A coloração do dragão; 0 se ele voltou à forma comum com o tiro ainda no ar. */
    static int look(EntityDragonBase dragon) {
        AscendedLook look = AscendedLook.of(dragon);
        return look == null ? 0 : look.variant;
    }

    /** Raio que pula de alvo em alvo, até {@code jumps} vezes, cada pulo mais fraco. */
    static void chain(Ascension form, EntityDragonBase dragon, Vec3 from, List<LivingEntity> already, int jumps, float times) {
        List<LivingEntity> seen = new ArrayList<>(already);
        Vec3 at = already.isEmpty() ? from : already.get(0).getBoundingBox().getCenter();
        for (int i = 0; i < jumps; i++) {
            Vec3 here = at;
            LivingEntity next = dragon.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(here, 16.0D, 12.0D, 16.0D),
                            e -> !seen.contains(e) && canHit(dragon, e) && sees(here, e)).stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(here))).orElse(null);
            if (next == null) {
                return;
            }
            seen.add(next);
            Vec3 to = next.getBoundingBox().getCenter();
            AscendedParticles.arc(AscendedLook.of(form, look(dragon)), dragon.level(), at, to);
            next.invulnerableTime = 0;
            if (next.hurt(source(form, dragon), damage(dragon, times))) {
                afflict(form, next, dragon, 1, 60);
            }
            dragon.level().playSound(null, to.x, to.y, to.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.6F, 1.6F);
            times *= 0.85F;
            at = to;
        }
    }

    private static boolean sees(Vec3 center, LivingEntity target) {
        for (Vec3 point : new Vec3[]{target.getBoundingBox().getCenter(), target.getEyePosition()}) {
            if (target.level().clip(new ClipContext(center, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target)).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    static void push(LivingEntity target, Vec3 force) {
        double resist = 1.0D - Mth.clamp(target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0D, 1.0D);
        target.setDeltaMovement(target.getDeltaMovement().scale(0.4D).add(force.scale(resist)));
        target.hurtMarked = true;
    }

    public static boolean canHit(EntityDragonBase dragon, Entity target) {
        return !dragon.is(target) && !dragon.hasPassenger(target) && !DragonUtils.onSameTeam(dragon, target)
                && !(dragon.getOwner() != null && dragon.isOwnedBy(target instanceof LivingEntity living ? living : null));
    }

    static boolean canChangeBlocks(EntityDragonBase dragon) {
        return PDConfig.ASCENDED_BREATH_CHANGES_BLOCKS.get() && DragonUtils.canGrief(dragon)
                && net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(dragon.level(), dragon);
    }

    // ------------------------------------------------------------------------------------------------ efeitos

    /**
     * O efeito da forma em quem foi atingido.
     *
     * @param levels quantos níveis somar aos que o alvo já tem
     */
    public static void afflict(Ascension form, LivingEntity target, @Nullable EntityDragonBase dragon, int levels, int ticks) {
        if (target.level().isClientSide || target instanceof EntityDragonBase other && Transcendence.form(other) == form) {
            return;
        }
        // o conjunto completo de escamas do elemento segura o efeito no primeiro nível
        boolean shielded = ItemVariantScaleArmor.hasFullSet(target, armorSet(form));
        switch (form) {
            case MAGMA -> {
                target.setSecondsOnFire(Math.max(4, ticks / 25));
                stack(PDEffects.MOLTEN.get(), target, dragon, levels, ticks, shielded ? 1 : 5);
            }
            case PERMAFROST -> freeze(target, dragon, levels, ticks, shielded);
            case STORM -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, false), dragon);
            case DECAY -> stack(PDEffects.DECAY.get(), target, dragon, levels, ticks, shielded ? 1 : 5);
            case ETHER -> stack(PDEffects.ETHER_CORRUPTION.get(), target, dragon, levels, ticks, shielded ? 1 : 5);
            case ABYSSAL -> {
                stack(PDEffects.ABYSSAL_PRESSURE.get(), target, dragon, levels, ticks, shielded ? 1 : 5);
                if (target instanceof Player) {
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false), dragon);
                }
            }
            case PHYREXIAN -> infect(target, dragon, levels, ticks, shielded ? 1 : COMPLEAT_AT);
            case TORNADO -> stack(PDEffects.WINDSWEPT.get(), target, dragon, levels, ticks, shielded ? 1 : 5);
            case VOID -> {
                stack(PDEffects.HOLLOWED.get(), target, dragon, levels, ticks, shielded ? 1 : 5);
                if (target instanceof Player) {
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false), dragon);
                }
            }
            case HOLLOW -> {
                target.addEffect(new MobEffectInstance(PDEffects.HAUNTING.get(), ticks, shielded ? 0 : 1), dragon);
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0, false, false), dragon);
            }
        }
    }

    private static TagKey<Item> armorSet(Ascension form) {
        return TagKey.create(Registries.ITEM, PoisonDragons.id(form.type + "_scale_armor"));
    }

    /** Soma {@code levels} níveis ao efeito, até {@code max}; devolve o nível em que ficou (1 = I). */
    public static int stack(MobEffect effect, LivingEntity target, @Nullable EntityDragonBase dragon, int levels, int ticks, int max) {
        MobEffectInstance old = target.getEffect(effect);
        int level = Math.min(max, (old == null ? 0 : old.getAmplifier() + 1) + levels);
        if (old != null && old.getAmplifier() + 1 > level) {
            return old.getAmplifier() + 1;
        }
        target.addEffect(new MobEffectInstance(effect, Math.max(ticks, old == null ? 0 : old.getDuration()), level - 1), dragon);
        return level;
    }

    /** O frio se acumula; passando do ponto, a criatura fica presa num bloco de gelo por três segundos. */
    private static void freeze(LivingEntity target, @Nullable EntityDragonBase dragon, int levels, int ticks, boolean shielded) {
        if (!target.canFreeze() && !(target instanceof EntityDragonBase)) {
            return;
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1, false, false), dragon);
        int full = target.getTicksRequiredToFreeze();
        int frozen = target.getTicksFrozen() + 90 * levels;
        if (frozen > full * 2 && !shielded) {
            EntityDataProvider.getCapability(target).ifPresent(data -> data.frozenData.setFrozen(target, 60));
            target.level().playSound(null, target.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.HOSTILE, 1.0F, 0.6F);
            frozen = full;
        }
        target.setTicksFrozen(frozen);
    }

    /** Marcadores de óleo: com {@link #COMPLEAT_AT}, a criatura é completada e perde metade da vida de uma vez. */
    public static void infect(LivingEntity target, @Nullable EntityDragonBase dragon, int counters, int ticks, int max) {
        int now = stack(PDEffects.PHYRESIS.get(), target, dragon, counters, Math.max(ticks, 200), max);
        if (now < COMPLEAT_AT) {
            return;
        }
        target.removeEffect(PDEffects.PHYRESIS.get());
        target.invulnerableTime = 0;
        DamageSource source = dragon == null ? PDDamageTypes.source(target.level(), PDDamageTypes.DRAGON_BACTERIA) : source(Ascension.PHYREXIAN, dragon);
        target.hurt(source, Mth.clamp(target.getMaxHealth() * 0.5F, 20.0F, 150.0F));
        if (target.level() instanceof ServerLevel server) {
            Vec3 mid = target.getBoundingBox().getCenter();
            server.sendParticles(ParticleTypes.SQUID_INK, mid.x, mid.y, mid.z, 40, target.getBbWidth() * 0.4D, target.getBbHeight() * 0.3D,
                    target.getBbWidth() * 0.4D, 0.08D);
            server.playSound(null, target.blockPosition(), SoundEvents.WITHER_HURT, SoundSource.HOSTILE, 1.2F, 0.6F);
        }
        if (dragon != null) {
            dragon.heal(dragon.getMaxHealth() * 0.05F);
        }
    }
}
