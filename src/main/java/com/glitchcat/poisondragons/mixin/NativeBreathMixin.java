package com.glitchcat.poisondragons.mixin;

import com.github.alexthe666.iceandfire.IceAndFire;
import com.github.alexthe666.iceandfire.api.event.DragonFireEvent;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityFireDragon;
import com.github.alexthe666.iceandfire.entity.EntityIceDragon;
import com.github.alexthe666.iceandfire.entity.EntityLightningDragon;
import com.github.alexthe666.iceandfire.message.MessageDragonSyncFire;
import com.glitchcat.poisondragons.transcend.AscendedBreath;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.transcend.Transcendence;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Os três dragões do Ice and Fire, depois de transcender, sopram pela forma: o jato vira o de {@link AscendedBreath}, com o
 * mesmo evento e o mesmo protocolo de rede do original (1/2 = um lado avisa o outro). O ataque carregado não passa por
 * aqui: a carga deles é trocada ao entrar no mundo ({@code TranscendenceEvents}).
 */
@Mixin(value = {EntityFireDragon.class, EntityIceDragon.class, EntityLightningDragon.class}, remap = false)
public abstract class NativeBreathMixin {
    @Inject(method = "stimulateFire", at = @At("HEAD"), cancellable = true)
    private void poisondragons$ascendedBreath(double x, double y, double z, int syncType, CallbackInfo ci) {
        EntityDragonBase dragon = (EntityDragonBase) (Object) this;
        Ascension form = syncType > 2 && syncType < 6 ? null : Transcendence.form(dragon);
        if (form == null) {
            return;
        }
        ci.cancel();
        if (MinecraftForge.EVENT_BUS.post(new DragonFireEvent(dragon, x, y, z))) {
            return;
        }
        boolean client = dragon.level().isClientSide;
        if (syncType == 1 && !client) {
            IceAndFire.sendMSGToAll(new MessageDragonSyncFire(dragon.getId(), x, y, z, 0));
        } else if (syncType == 2 && client) {
            IceAndFire.NETWORK_WRAPPER.sendToServer(new MessageDragonSyncFire(dragon.getId(), x, y, z, 0));
        }
        AscendedBreath.nativeStream(form, dragon, x, y, z);
    }
}
