package com.glitchcat.poisondragons.item;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.github.alexthe666.iceandfire.item.ItemDragonArmor;
import org.jetbrains.annotations.NotNull;

/**
 * Armadura de aço dracônico para o DRAGÃO vestir ({@code dragonarmor_dragonsteel_<dragão>_<parte>}).
 * <p>
 * O tipo é o do dragão do Ice and Fire que empresta o corpo (os três aços dele protegem igual), então num dragão de outro
 * elemento ela aparece com a textura desse aço; no dragão dela, com a deste mod ({@code RenderGeneticDragon}).
 */
public class ItemElementDragonArmor extends ItemDragonArmor {
    public final ModDragon dragon;

    /** @param dragonSlot 0 = cabeça, 1 = pescoço, 2 = corpo, 3 = cauda */
    public ItemElementDragonArmor(ModDragon dragon, int dragonSlot) {
        super(switch (dragon.base) {
            case FIRE -> DragonArmorType.FIRE;
            case ICE -> DragonArmorType.ICE;
            case LIGHTNING -> DragonArmorType.LIGHTNING;
        }, dragonSlot);
        this.dragon = dragon;
    }

    /** O Ice and Fire montaria "item.iceandfire.dragonarmor_..."; usamos a nossa chave. */
    @Override
    public @NotNull String getDescriptionId() {
        return "item." + PoisonDragons.MOD_ID + ".dragonarmor_dragonsteel_" + this.dragon.id;
    }
}
