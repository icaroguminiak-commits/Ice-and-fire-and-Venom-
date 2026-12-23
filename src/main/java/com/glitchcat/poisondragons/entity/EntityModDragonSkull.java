package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonSkull;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Crânio de um dragão deste mod colocado no mundo (troféu). O tipo do Ice and Fire é fixo, para o renderizador usar o
 * modelo certo (raio no veneno, fogo no sculk); ao quebrar, devolve o item do mod com o NBT
 * {@code Stage}/{@code DragonAge} que ele espera (o {@code EntityDragonSkull#turnIntoItem} grava esse NBT usando
 * {@link #getDragonSkullItem()}).
 */
public class EntityModDragonSkull extends EntityDragonSkull {
    /** Tipos de crânio do Ice and Fire. */
    public static final int FIRE_MODEL = 0;
    public static final int LIGHTNING_MODEL = 2;

    public EntityModDragonSkull(EntityType<? extends EntityModDragonSkull> type, Level level) {
        super(type, level);
        super.setDragonType(this.modelType());
    }

    public ModDragon dragon() {
        return ModDragon.ofSkull(this.getType());
    }

    private int modelType() {
        return this.dragon().base.skullType;
    }

    /** O tipo é fixo: nem o NBT salvo ("Type") nem quem chamar trocam o modelo. */
    @Override
    public void setDragonType(int type) {
        super.setDragonType(this.modelType());
    }

    @Override
    public Item getDragonSkullItem() {
        return this.dragon().skullItem();
    }
}
