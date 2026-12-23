package com.glitchcat.poisondragons.bond;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PoisonDragons;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * O que cada espécie traz de presente: as tabelas {@code poisondragons:gameplay/dragon_gift/<espécie>} (um datapack pode trocar;
 * espécie sem tabela, de outro mod, usa a {@code generic}). A sorte cresce com a amizade.
 */
public final class DragonGifts {
    private DragonGifts() {
    }

    public static ResourceLocation table(String type) {
        return PoisonDragons.id("gameplay/dragon_gift/" + type);
    }

    public static ItemStack roll(EntityDragonBase dragon, float friendship) {
        if (!(dragon.level() instanceof ServerLevel level)) {
            return ItemStack.EMPTY;
        }
        LootTable table = level.getServer().getLootData().getLootTable(table(dragon.dragonType.getName()));
        if (table == LootTable.EMPTY) {
            table = level.getServer().getLootData().getLootTable(table("generic"));
        }
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, dragon.position())
                .withParameter(LootContextParams.THIS_ENTITY, dragon).withLuck(friendship / 50F).create(LootContextParamSets.GIFT);
        for (ItemStack stack : table.getRandomItems(params)) {
            if (!stack.isEmpty()) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
