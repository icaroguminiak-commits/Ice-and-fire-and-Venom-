package com.glitchcat.poisondragons.mixin;

import com.github.alexthe666.iceandfire.entity.DragonType;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.entity.PoisonDragonType;
import com.glitchcat.poisondragons.entity.SculkDragonType;
import com.glitchcat.poisondragons.registry.PDEntities;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.glitchcat.poisondragons.entity.WaterDragonType;
import com.glitchcat.poisondragons.entity.BacteriaDragonType;
import com.glitchcat.poisondragons.entity.GhostDragonType;
import com.glitchcat.poisondragons.entity.WindDragonType;
import com.glitchcat.poisondragons.entity.EndDragonType;

/**
 * O DragonType do Ice and Fire só conhece 0/1/2; sem isso os tipos deste mod (veneno e sculk) cairiam em "fogo" (e as
 * forjas de fogo atrairiam esses dragões).
 */
@Mixin(value = DragonType.class, remap = false)
public abstract class DragonTypeMixin {

    @Inject(method = "getIntFromType", at = @At("HEAD"), cancellable = true)
    private void poisondragons$intFromType(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this == PoisonDragonType.POISON) {
            cir.setReturnValue(PoisonDragonType.INT_ID);
        } else if ((Object) this == SculkDragonType.SCULK) {
            cir.setReturnValue(SculkDragonType.INT_ID);
        } else if ((Object) this == WaterDragonType.WATER) {
            cir.setReturnValue(WaterDragonType.INT_ID);
        } else if ((Object) this == BacteriaDragonType.BACTERIA) {
            cir.setReturnValue(BacteriaDragonType.INT_ID);
        } else if ((Object) this == GhostDragonType.GHOST) {
            cir.setReturnValue(GhostDragonType.INT_ID);
        } else if ((Object) this == WindDragonType.WIND) {
            cir.setReturnValue(WindDragonType.INT_ID);
        } else if ((Object) this == EndDragonType.END) {
            cir.setReturnValue(EndDragonType.INT_ID);
        }
    }

    @Inject(method = "getNameFromInt", at = @At("HEAD"), cancellable = true)
    private static void poisondragons$nameFromInt(int type, CallbackInfoReturnable<String> cir) {
        if (type == PoisonDragonType.INT_ID) {
            cir.setReturnValue(PoisonDragonType.NAME);
        } else if (type == SculkDragonType.INT_ID) {
            cir.setReturnValue(SculkDragonType.NAME);
        } else if (type == WaterDragonType.INT_ID) {
            cir.setReturnValue(WaterDragonType.NAME);
        } else if (type == BacteriaDragonType.INT_ID) {
            cir.setReturnValue(BacteriaDragonType.NAME);
        } else if (type == GhostDragonType.INT_ID) {
            cir.setReturnValue(GhostDragonType.NAME);
        } else if (type == WindDragonType.INT_ID) {
            cir.setReturnValue(WindDragonType.NAME);
        } else if (type == EndDragonType.INT_ID) {
            cir.setReturnValue(EndDragonType.NAME);
        }
    }

    @Inject(method = "getEntity", at = @At("HEAD"), cancellable = true)
    private void poisondragons$entity(CallbackInfoReturnable<EntityType<? extends EntityDragonBase>> cir) {
        if ((Object) this == PoisonDragonType.POISON) {
            cir.setReturnValue(PDEntities.POISON_DRAGON.get());
        } else if ((Object) this == SculkDragonType.SCULK) {
            cir.setReturnValue(PDEntities.SCULK_DRAGON.get());
        } else if ((Object) this == WaterDragonType.WATER) {
            cir.setReturnValue(PDEntities.WATER_DRAGON.get());
        } else if ((Object) this == BacteriaDragonType.BACTERIA) {
            cir.setReturnValue(PDEntities.BACTERIA_DRAGON.get());
        } else if ((Object) this == GhostDragonType.GHOST) {
            cir.setReturnValue(PDEntities.GHOST_DRAGON.get());
        } else if ((Object) this == WindDragonType.WIND) {
            cir.setReturnValue(PDEntities.WIND_DRAGON.get());
        } else if ((Object) this == EndDragonType.END) {
            cir.setReturnValue(PDEntities.END_DRAGON.get());
        }
    }
}
