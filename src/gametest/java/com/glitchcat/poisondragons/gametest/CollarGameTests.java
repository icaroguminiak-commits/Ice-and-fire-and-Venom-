package com.glitchcat.poisondragons.gametest;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.collar.CollarSlot;
import com.glitchcat.poisondragons.collar.DragonCollar;
import com.glitchcat.poisondragons.collar.ItemDragonCollar;
import com.glitchcat.poisondragons.genetics.Mutagen;
import com.glitchcat.poisondragons.genetics.MutationRarity;
import com.glitchcat.poisondragons.item.ItemMutagenFood;
import com.glitchcat.poisondragons.registry.PDItems;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.github.alexthe666.iceandfire.entity.IafEntityRegistry;
import com.github.alexthe666.iceandfire.inventory.ContainerDragon;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Comidas lendárias (mais mutações na próxima ninhada) e colares de dragão (slot, efeitos, totem, receitas). */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class CollarGameTests {

    /** As contas das comidas: chance multiplicada até o teto, sorte só nas raridades altas, e só durante o cruzamento. */
    @GameTest(template = "arena")
    public static void mutagenMath(GameTestHelper h) {
        h.assertTrue(Math.abs(Mutagen.boost(0.06, 0) - 0.06) < 1e-9, "sem comida a chance não muda");
        h.assertTrue(Math.abs(Mutagen.boost(0.06, 1) - 0.12) < 1e-9, "ração: ×2");
        h.assertTrue(Math.abs(Mutagen.boost(0.06, 3) - 0.24) < 1e-9, "banquete: ×4");
        h.assertTrue(Math.abs(Mutagen.boost(0.3, 3) - Mutagen.CAP) < 1e-9, "teto de " + Mutagen.CAP);
        h.assertTrue(Math.abs(Mutagen.boost(0.7, 2) - 0.7) < 1e-9, "uma config já acima do teto fica como está");
        h.assertTrue(Mutagen.weightFactor(1, MutationRarity.LEGENDARY) == 1D, "a ração não mexe nas raridades");
        h.assertTrue(Mutagen.weightFactor(2, MutationRarity.COMMON) == 1D && Mutagen.weightFactor(2, MutationRarity.EPIC) == 2D,
                "ensopado: Épica ×2, Comum igual");
        h.assertTrue(Mutagen.weightFactor(3, MutationRarity.RARE) == 2D && Mutagen.weightFactor(3, MutationRarity.LEGENDARY) == 4D,
                "banquete: Rara ×2, Lendária ×4");
        double plain = MutationRarity.LEGENDARY.share();
        double lucky = Mutagen.withLuck(3, MutationRarity.LEGENDARY::share);
        h.assertTrue(lucky > plain * 2.5D, "no banquete a Lendária deveria sair bem mais: " + plain + " -> " + lucky);
        h.assertTrue(Math.abs(MutationRarity.LEGENDARY.share() - plain) < 1e-12, "a sorte não pode vazar do cruzamento");
        h.succeed();
    }

    /** Só o dono dá, só a adultos, e uma comida mais fraca não troca uma mais forte. */
    @GameTest(template = "arena")
    public static void mutagenFoodRules(GameTestHelper h) {
        Player owner = player(h), stranger = player(h);
        EntityDragonBase adult = dragon(h, 3, 80, owner);
        EntityDragonBase young = dragon(h, 9, 30, owner);
        ItemMutagenFood meal = (ItemMutagenFood) PDItems.MUTAGENIC_MEAL.get();
        ItemMutagenFood feast = (ItemMutagenFood) PDItems.HYDRA_FEAST.get();
        ItemStack stack = new ItemStack(meal, 4);
        h.assertTrue(meal.feed(stranger, adult, stack) != null && Mutagen.tier(adult) == 0, "quem não é dono não pode dar");
        h.assertTrue(meal.feed(owner, young, stack) != null && Mutagen.tier(young) == 0, "filhote não come");
        h.assertTrue(meal.feed(owner, adult, stack) == null && Mutagen.tier(adult) == 1 && stack.getCount() == 3, "o adulto come a ração");
        h.assertTrue(meal.feed(owner, adult, stack) != null && stack.getCount() == 3, "a mesma comida de novo não gasta");
        ItemStack big = new ItemStack(feast);
        h.assertTrue(feast.feed(owner, adult, big) == null && Mutagen.tier(adult) == 3 && big.isEmpty(), "o banquete substitui a ração");
        h.assertTrue(meal.feed(owner, adult, stack) != null && Mutagen.tier(adult) == 3, "a ração não rebaixa o banquete");
        h.succeed();
    }

    /** O ovo leva o efeito: o maior nível entre os pais vale, e os dois ficam sem ele. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void mutagenIsSpentOnTheEgg(GameTestHelper h) {
        Player owner = player(h);
        EntityDragonBase male = dragon(h, 3, 80, owner);
        EntityDragonBase female = dragon(h, 11, 80, owner);
        male.setGender(true);
        female.setGender(false);
        h.runAfterDelay(2, () -> {
            Mutagen.feed(female, 2);
            EntityDragonEgg egg = male.createEgg(female);
            h.assertTrue(egg != null, "createEgg devolveu null");
            h.assertTrue(Mutagen.tier(male) == 0 && Mutagen.tier(female) == 0, "o efeito deveria acabar no ovo");
            h.succeed();
        });
    }

    /** O slot aparece na tela do dragão, guarda o colar no dragão e o shift+clique leva colares para ele. */
    @GameTest(template = "arena")
    public static void collarSlotStoresOnDragon(GameTestHelper h) {
        Player owner = player(h);
        EntityDragonBase d = dragon(h, 5, 80, owner);
        ContainerDragon menu = new ContainerDragon(1, d.dragonInventory, owner.getInventory(), d);
        int index = -1;
        for (Slot s : menu.slots) {
            if (s instanceof CollarSlot) {
                index = s.index;
            }
        }
        h.assertTrue(index == menu.slots.size() - 1 && index == 41, "o slot do colar deveria ser o último (41), veio " + index);
        Slot collar = menu.slots.get(index);
        h.assertFalse(collar.mayPlace(new ItemStack(Items.DIAMOND)), "o slot só aceita colares");
        owner.getInventory().setItem(0, new ItemStack(PDItems.COLLAR_BULWARK.get()));
        int hotbar = -1;
        for (Slot s : menu.slots) {
            if (s.container == owner.getInventory() && s.getContainerSlot() == 0) {
                hotbar = s.index;
            }
        }
        menu.quickMoveStack(owner, hotbar);
        h.assertTrue(DragonCollar.kind(d) == ItemDragonCollar.Kind.BULWARK, "shift+clique deveria pôr o colar no dragão");
        h.assertTrue(owner.getInventory().getItem(0).isEmpty(), "o colar saiu da mão");
        menu.quickMoveStack(owner, index);
        h.assertTrue(DragonCollar.get(d).isEmpty(), "shift+clique no slot tira o colar do dragão");
        h.assertTrue(owner.getInventory().contains(new ItemStack(PDItems.COLLAR_BULWARK.get())), "o colar volta ao jogador");
        h.succeed();
    }

    /** Os colares de atributo entram e saem sem deixar resto. */
    @GameTest(template = "arena")
    public static void collarAttributes(GameTestHelper h) {
        EntityDragonBase d = dragon(h, 5, 80, player(h));
        double armor = d.getAttributeValue(Attributes.ARMOR), health = d.getAttributeValue(Attributes.MAX_HEALTH);
        double attack = d.getAttributeValue(Attributes.ATTACK_DAMAGE), speed = d.getAttributeValue(Attributes.MOVEMENT_SPEED);
        DragonCollar.set(d, new ItemStack(PDItems.COLLAR_BULWARK.get()));
        h.assertTrue(Math.abs(d.getAttributeValue(Attributes.ARMOR) - armor - DragonCollar.BULWARK_ARMOR) < 1e-6, "baluarte: +8 de armadura");
        DragonCollar.set(d, new ItemStack(PDItems.COLLAR_VITALITY.get()));
        h.assertTrue(Math.abs(d.getAttributeValue(Attributes.ARMOR) - armor) < 1e-6, "trocar o colar tira a armadura");
        h.assertTrue(d.getAttributeValue(Attributes.MAX_HEALTH) > health * 1.2D, "vitalidade: +25% de vida");
        DragonCollar.set(d, new ItemStack(PDItems.COLLAR_FURY.get()));
        h.assertTrue(d.getAttributeValue(Attributes.ATTACK_DAMAGE) > attack * 1.2D, "fúria: +25% de ataque");
        h.assertTrue(Math.abs(d.getAttributeValue(Attributes.MAX_HEALTH) - health) < 1e-6, "sem vitalidade a vida volta");
        DragonCollar.set(d, new ItemStack(PDItems.COLLAR_WIND.get()));
        h.assertTrue(d.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed * 1.1D, "vento: +15% de velocidade");
        DragonCollar.set(d, ItemStack.EMPTY);
        h.assertTrue(Math.abs(d.getAttributeValue(Attributes.ATTACK_DAMAGE) - attack) < 1e-6
                && Math.abs(d.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1e-6, "sem colar, tudo volta");
        h.succeed();
    }

    /** O colar do totem salva uma vez, como o totem: fica a coleira, na mesma cor; na segunda, o dragão morre. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void totemCollarSavesOnce(GameTestHelper h) {
        EntityDragonBase d = dragon(h, 5, 80, player(h));
        ItemStack totem = new ItemStack(PDItems.COLLAR_TOTEM.get());
        ((ItemDragonCollar) totem.getItem()).setColor(totem, 0x3C44AA);
        DragonCollar.set(d, totem);
        h.runAfterDelay(2, () -> {
            d.hurt(h.getLevel().damageSources().generic(), 1.0E7F);
            h.assertTrue(d.isAlive() && d.getHealth() > 0F, "o colar do totem deveria salvar o dragão");
            ItemStack left = DragonCollar.get(d);
            h.assertTrue(left.is(PDItems.COLLAR.get()), "sobra a coleira simples, veio " + left);
            h.assertTrue(((ItemDragonCollar) left.getItem()).getColor(left) == 0x3C44AA, "a coleira mantém a cor");
            d.invulnerableTime = 0;
            d.hurt(h.getLevel().damageSources().generic(), 1.0E7F);
            h.assertTrue(d.getHealth() <= 0F, "sem o totem, o dragão morre");
            h.succeed();
        });
    }

    /** As receitas de troca levam a cor do couro; a do pingente põe a pedra. */
    @GameTest(template = "arena")
    public static void collarRecipesKeepColor(GameTestHelper h) {
        TransientCraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        }, 3, 3);
        ItemStack dyed = new ItemStack(PDItems.COLLAR.get());
        ((ItemDragonCollar) dyed.getItem()).setColor(dyed, 0xB02E26);
        grid.setItem(0, dyed);
        grid.setItem(1, new ItemStack(Items.TOTEM_OF_UNDYING));
        ItemStack out = craft(h, "collar_totem", grid);
        h.assertTrue(out.is(PDItems.COLLAR_TOTEM.get()) && ((ItemDragonCollar) out.getItem()).getColor(out) == 0xB02E26,
                "o colar do totem deveria sair vermelho: " + out + " " + out.getTag());
        grid.setItem(1, new ItemStack(Items.LAPIS_LAZULI));
        out = craft(h, "collar_pendant_lapis", grid);
        h.assertTrue(out.is(PDItems.COLLAR_PENDANT.get()) && ItemDragonCollar.Gem.of(out) == ItemDragonCollar.Gem.LAPIS,
                "pingente de lápis: " + out.getTag());
        h.succeed();
    }

    private static ItemStack craft(GameTestHelper h, String id, TransientCraftingContainer grid) {
        Recipe<?> recipe = h.getLevel().getRecipeManager().byKey(new ResourceLocation(PoisonDragons.MOD_ID, id)).orElse(null);
        h.assertTrue(recipe instanceof CraftingRecipe, "receita " + id + " não carregou");
        CraftingRecipe crafting = (CraftingRecipe) recipe;
        h.assertTrue(crafting.matches(grid, h.getLevel()), "receita " + id + " não aceita a grade");
        return crafting.assemble(grid, h.getLevel().registryAccess());
    }

    private static Player player(GameTestHelper h) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "pd-colar"));
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(8, 2, 2));
        p.moveTo(at.x, at.y, at.z, 0F, 0F);
        return p;
    }

    private static EntityDragonBase dragon(GameTestHelper h, int x, int age, Player owner) {
        EntityDragonBase d = IafEntityRegistry.FIRE_DRAGON.get().create(h.getLevel());
        d.setVariant(0);
        d.growDragon(age);
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(x + 0.5, 2, 8.5));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        d.tame(owner);
        return d;
    }
}
