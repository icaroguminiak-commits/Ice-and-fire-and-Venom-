package com.glitchcat.poisondragons.gametest;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.alloy.AlloyItems;
import com.glitchcat.poisondragons.alloy.ItemAlloyArmor;
import com.glitchcat.poisondragons.alloy.TranscendenceAlloy;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDItems;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.transcend.Transcendence;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.IafEntityRegistry;
import com.github.alexthe666.iceandfire.item.IafItemRegistry;
import com.github.alexthe666.iceandfire.recipe.DragonForgeRecipe;
import com.github.alexthe666.iceandfire.recipe.IafRecipeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Liga da Transcendência: números acima do aço dracônico e da netherita, receitas, forja e golpe. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class AlloyGameTests {

    /** Espada e peitoral de cada liga batem o aço dracônico e a netherita, e nada queima. */
    @GameTest(template = "arena")
    public static void alloyBeatsDragonsteelAndNetherite(GameTestHelper h) {
        float steelSword = ((SwordItem) IafItemRegistry.DRAGONSTEEL_FIRE_SWORD.get()).getDamage();
        ArmorItem steelChest = (ArmorItem) IafItemRegistry.DRAGONSTEEL_FIRE_CHESTPLATE.get();
        ArmorItem netheriteChest = (ArmorItem) Items.NETHERITE_CHESTPLATE;
        for (Ascension form : Ascension.values()) {
            AlloyItems a = PDItems.alloy(form);
            SwordItem sword = (SwordItem) a.sword().get();
            h.assertTrue(sword.getDamage() > steelSword && sword.getDamage() > ((SwordItem) Items.NETHERITE_SWORD).getDamage(),
                    form.id + ": espada " + sword.getDamage() + " deveria passar o aço (" + steelSword + ")");
            h.assertTrue(new ItemStack(sword).getMaxDamage() > new ItemStack(IafItemRegistry.DRAGONSTEEL_FIRE_SWORD.get()).getMaxDamage(),
                    form.id + ": durabilidade menor que a do aço");
            ItemAlloyArmor chest = (ItemAlloyArmor) a.chestplate().get();
            h.assertTrue(chest.getDefense() > steelChest.getDefense() && chest.getDefense() > netheriteChest.getDefense(),
                    form.id + ": proteção " + chest.getDefense());
            h.assertTrue(chest.getToughness() > steelChest.getToughness() && chest.getToughness() > netheriteChest.getToughness(),
                    form.id + ": resistência " + chest.getToughness());
            h.assertTrue(chest.getMaterial().getKnockbackResistance() > netheriteChest.getMaterial().getKnockbackResistance(),
                    form.id + ": firmeza contra empurrão");
            h.assertTrue(chest.getDefaultAttributeModifiers(chest.getEquipmentSlot()).containsKey(Attributes.KNOCKBACK_RESISTANCE),
                    form.id + ": o peitoral deveria dar firmeza contra empurrão");
            for (var item : a.all()) {
                h.assertTrue(item.get().isFireResistant(), item.getId() + " deveria ser à prova de fogo");
            }
        }
        h.succeed();
    }

    /** Cada liga tem a mescla e a receita da forja do elemento certo, com o coração dele. */
    @GameTest(template = "arena")
    public static void alloyRecipesLoad(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager();
        for (Ascension form : Ascension.values()) {
            String p = TranscendenceAlloy.PREFIX + form.id + "_";
            h.assertTrue(recipes.byKey(new ResourceLocation(PoisonDragons.MOD_ID, p + "blend")).isPresent(), "sem a receita da mescla " + form.id);
            Recipe<?> r = recipes.byKey(new ResourceLocation(PoisonDragons.MOD_ID, "dragonforge/" + p + "ingot")).orElse(null);
            h.assertTrue(r instanceof DragonForgeRecipe && r.getType() == IafRecipeRegistry.DRAGON_FORGE_TYPE.get(), "sem a receita da forja " + form.id);
            DragonForgeRecipe forge = (DragonForgeRecipe) r;
            h.assertTrue(form.type.equals(forge.getDragonType()), form.id + ": forja de " + forge.getDragonType());
            h.assertTrue(forge.getInput().test(new ItemStack(PDItems.alloy(form).blend().get())), form.id + ": entrada não é a mescla");
            h.assertTrue(forge.getResultItem(h.getLevel().registryAccess()).is(PDItems.alloy(form).ingot().get()), form.id + ": não sai o lingote");
        }
        h.succeed();
    }

    /** A forja só derrete a mescla com um dragão transcendido da forma soprando por perto. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void alloyForgeNeedsTranscendedBreath(GameTestHelper h) {
        BlockPos empty = h.absolutePos(new BlockPos(2, 2, 2));
        BlockPos near = h.absolutePos(new BlockPos(3, 2, 2));
        ItemStack blend = new ItemStack(PDItems.alloy(Ascension.MAGMA).blend().get());
        h.assertTrue(TranscendenceAlloy.allowsSmelting(h.getLevel(), empty, new ItemStack(IafItemRegistry.DRAGONSTEEL_FIRE_INGOT.get())),
                "o que não é mescla derrete como sempre");
        h.assertFalse(TranscendenceAlloy.allowsSmelting(h.getLevel(), empty, blend), "sem dragão por perto a mescla não derrete");
        EntityDragonBase plain = dragon(h, 6, 8);
        plain.setBreathingFire(true);
        h.assertFalse(TranscendenceAlloy.canForge(h.getLevel(), h.absolutePos(new BlockPos(4, 2, 2)), Ascension.MAGMA),
                "um dragão de fogo que não transcendeu não serve");
        EntityDragonBase magma = dragon(h, 10, 8);
        Transcendence.transcend(magma);
        h.runAfterDelay(2, () -> {
            magma.setBreathingFire(true);
            h.assertTrue(Transcendence.form(magma) == Ascension.MAGMA, "o dragão de teste não transcendeu");
            h.assertTrue(TranscendenceAlloy.allowsSmelting(h.getLevel(), near, blend), "com o dragão de Magma soprando, a mescla derrete");
            h.assertFalse(TranscendenceAlloy.canForge(h.getLevel(), h.absolutePos(new BlockPos(5, 2, 2)), Ascension.PERMAFROST),
                    "o sopro de Magma não forja a liga de Permafrost");
            h.succeed();
        });
    }

    /** O golpe junta o do elemento e um nível do efeito da forma. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void alloyHitAppliesForm(GameTestHelper h) {
        Husk attacker = h.spawn(EntityType.HUSK, new BlockPos(2, 2, 2));
        attacker.setNoAi(true);
        Cow a = cow(h, 5, 5);
        Cow b = cow(h, 11, 11);
        ItemStack magma = new ItemStack(PDItems.alloy(Ascension.MAGMA).sword().get());
        ItemStack hollow = new ItemStack(PDItems.alloy(Ascension.HOLLOW).sword().get());
        magma.getItem().hurtEnemy(magma, a, attacker);
        hollow.getItem().hurtEnemy(hollow, b, attacker);
        h.assertTrue(a.hasEffect(PDEffects.MOLTEN.get()) && a.getRemainingFireTicks() > 0, "Magma: incendeia e derrete");
        h.assertTrue(b.hasEffect(PDEffects.HAUNTING.get()), "Hollow: assombra");
        h.succeed();
    }

    private static EntityDragonBase dragon(GameTestHelper h, double x, double z) {
        EntityDragonBase d = IafEntityRegistry.FIRE_DRAGON.get().create(h.getLevel());
        d.setVariant(0);
        d.setGender(true);
        d.growDragon(30);
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, z));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    private static Cow cow(GameTestHelper h, int x, int z) {
        Cow cow = h.spawn(EntityType.COW, new BlockPos(x, 2, z));
        cow.setNoAi(true);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0D);
        cow.setHealth(400.0F);
        return cow;
    }
}
