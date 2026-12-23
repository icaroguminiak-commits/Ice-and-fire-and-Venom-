package com.glitchcat.poisondragons.item;

import com.glitchcat.poisondragons.bond.BondEvents;
import com.glitchcat.poisondragons.bond.DragonBond;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.GeneSampling;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Seringa genética. Vazia, tira um gene ao acaso de um dragão com o botão direito; cheia ({@code gene_sample}), injeta esse
 * gene num dragão do próprio jogador. Nos ovos, só pela bancada genética ({@code bench}). Um dragão aguenta três coletas: a quarta quebra o DNA e o mata, e por isso
 * só acontece agachado, depois de um aviso.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public class ItemGeneSyringe extends Item {
    public static final String SAMPLE = "Sample";
    private final boolean filled;

    public ItemGeneSyringe(boolean filled) {
        super(filled ? new Properties().stacksTo(1).rarity(Rarity.UNCOMMON) : new Properties().stacksTo(16));
        this.filled = filled;
    }

    @Nullable
    public static GeneSampling.Sample sample(ItemStack stack) {
        return GeneSampling.Sample.load(stack.getTagElement(SAMPLE));
    }

    /** Cor do líquido: a do gene, se for de cor; senão, a da raridade da mutação; senão, vermelho de sangue. */
    public static int liquid(ItemStack stack) {
        GeneSampling.Sample s = sample(stack);
        if (s == null) {
            return 0xB3202E;
        }
        int color = s.gene().alleleColor(s.carrier(), 0);
        if (color >= 0) {
            return color;
        }
        var rarity = s.gene().alleleRarity(s.carrier(), 0);
        return rarity == null || rarity.chat.getColor() == null ? 0xB3202E : rarity.chat.getColor();
    }

    @Override
    public @NotNull InteractionResult interactLivingEntity(@NotNull ItemStack stack, @NotNull Player player, @NotNull LivingEntity target, @NotNull InteractionHand hand) {
        Entity resolved = ItemLineageLens.resolveTarget(target);
        return resolved == null ? InteractionResult.PASS : use(stack, player, resolved, hand);
    }

    /** Antes do {@code mobInteract} do dragão, para o dono não montar por engano, e para valer nas partes do corpo. */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getItemStack().getItem() instanceof ItemGeneSyringe syringe)) {
            return;
        }
        Entity resolved = ItemLineageLens.resolveTarget(event.getTarget());
        if (resolved == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(syringe.use(event.getItemStack(), event.getEntity(), resolved, event.getHand()));
    }

    private InteractionResult use(ItemStack stack, Player player, Entity target, InteractionHand hand) {
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.CONSUME;
        }
        if (!player.level().isClientSide) {
            if (this.filled) {
                inject(stack, player, target, hand);
            } else if (target instanceof EntityDragonBase dragon) {
                extract(stack, player, dragon);
            } else {
                say(player, Component.translatable("item.poisondragons.gene_syringe.egg").withStyle(ChatFormatting.GRAY));
            }
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    private static void extract(ItemStack stack, Player player, EntityDragonBase dragon) {
        if (dragon.isModelDead() || dragon.isSkeletal() || !dragon.isAlive()) {
            say(player, Component.translatable("item.poisondragons.gene_syringe.dead").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (dragon.isTame() && !dragon.isOwnedBy(player) && !player.isCreative()) {
            say(player, Component.translatable("item.poisondragons.gene_syringe.not_yours").withStyle(ChatFormatting.RED));
            return;
        }
        boolean fatal = GeneSampling.left(dragon) == 0;
        if (fatal && !player.isShiftKeyDown()) {
            say(player, Component.translatable("item.poisondragons.gene_syringe.warning", dragon.getName()).withStyle(ChatFormatting.RED));
            player.level().playSound(null, dragon.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.NEUTRAL, 2.0F, 0.8F);
            return;
        }
        DragonGenome genome = DragonGenetics.getOrCreate(dragon);
        GeneSampling.Sample sample = GeneSampling.draw(genome, dragon.getName().getString(), player.getRandom());
        ItemStack full = new ItemStack(PDItems.GENE_SAMPLE.get());
        full.getOrCreateTag().put(SAMPLE, sample.save());
        player.getCooldowns().addCooldown(stack.getItem(), 20);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        if (!player.getInventory().add(full)) {
            player.drop(full, false);
        }
        GeneSampling.setTaken(dragon, GeneSampling.taken(dragon) + 1);
        DragonBond.of(dragon).add(BondEvents.SYRINGE);
        Level level = player.level();
        level.playSound(null, dragon.getX(), dragon.getEyeY(), dragon.getZ(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.PLAYERS, 1.0F, 1.3F);
        if (fatal) {
            burst(level, dragon, 60);
            GeneSampling.breakDown(dragon, player);
            say(player, Component.translatable("item.poisondragons.gene_syringe.broke", dragon.getName()).withStyle(ChatFormatting.DARK_RED));
            return;
        }
        int left = GeneSampling.left(dragon);
        dragon.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600 * (GeneSampling.SAFE - left), 0));
        burst(level, dragon, 8);
        say(player, Component.translatable("item.poisondragons.gene_syringe.taken", Component.translatable(sample.gene().translationKey()), left, GeneSampling.SAFE)
                .withStyle(left == 0 ? ChatFormatting.RED : left == 1 ? ChatFormatting.GOLD : ChatFormatting.GREEN));
        if (!dragon.isTame()) {
            // um dragão selvagem não perdoa a agulhada
            dragon.hurt(player.damageSources().playerAttack(player), 1.0F);
        }
    }

    private static void inject(ItemStack stack, Player player, Entity target, InteractionHand hand) {
        GeneSampling.Sample sample = sample(stack);
        EntityDragonBase dragon = target instanceof EntityDragonBase d ? d : null;
        if (sample == null) {
            say(player, Component.translatable("item.poisondragons.gene_sample.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (dragon == null) {
            say(player, Component.translatable("item.poisondragons.gene_sample.egg").withStyle(ChatFormatting.GOLD));
            return;
        }
        if (dragon.isModelDead() || dragon.isSkeletal()) {
            say(player, Component.translatable("item.poisondragons.gene_syringe.dead").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (!dragon.isOwnedBy(player) && !player.isCreative()) {
            say(player, Component.translatable("item.poisondragons.gene_sample.not_yours").withStyle(ChatFormatting.RED));
            return;
        }
        DragonGenome genome = DragonGenetics.getOrCreate(dragon);
        DragonGenome changed = GeneSampling.inject(genome, sample, player.getRandom());
        DragonGenetics.set(target, changed);
        Component shown = sample.gene().shownLabel(changed);
        say(player, Component.translatable("item.poisondragons.gene_sample.injected", Component.translatable(sample.gene().translationKey()),
                sample.gene().alleleLabel(sample.carrier(), 0), shown).withStyle(ChatFormatting.GREEN));
        player.getCooldowns().addCooldown(stack.getItem(), 20);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
            ItemStack empty = new ItemStack(PDItems.GENE_SYRINGE.get());
            if (stack.isEmpty() && player.getItemInHand(hand).isEmpty()) {
                player.setItemInHand(hand, empty);
            } else if (!player.getInventory().add(empty)) {
                player.drop(empty, false);
            }
        }
        Level level = player.level();
        level.playSound(null, target.getX(), target.getEyeY(), target.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1.0F, 1.2F);
        burst(level, target, 14);
    }

    /** Fagulhas em volta do corpo. */
    private static void burst(Level level, Entity target, int count) {
        if (level instanceof ServerLevel server) {
            double w = Math.max(0.3D, target.getBbWidth() * 0.4D), h = Math.max(0.3D, target.getBbHeight() * 0.35D);
            server.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(), count, w, h, w, 0.05D);
        }
    }

    private static void say(Player player, Component text) {
        player.displayClientMessage(text, true);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        if (!this.filled) {
            tooltip.add(Component.translatable("item.poisondragons.gene_syringe.desc_0").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("item.poisondragons.gene_syringe.desc_1", GeneSampling.SAFE).withStyle(ChatFormatting.GRAY));
            return;
        }
        GeneSampling.Sample s = sample(stack);
        if (s != null) {
            tooltip.add(Component.translatable(s.gene().translationKey()).append(": ").append(s.gene().alleleLabel(s.carrier(), 0)).withStyle(ChatFormatting.GREEN));
            var rarity = s.gene().alleleRarity(s.carrier(), 0);
            if (rarity != null) {
                tooltip.add(Component.translatable(rarity.translationKey()).withStyle(rarity.chat));
            }
            tooltip.add(Component.translatable("item.poisondragons.gene_sample.donor", s.donor(),
                    Component.translatable("poisondragons.dragon_type." + s.carrier().dragonType)).withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("item.poisondragons.gene_sample.desc").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        GeneSampling.Sample s = this.filled ? sample(stack) : null;
        return s != null && s.gene().alleleRarity(s.carrier(), 0) != null;
    }
}
