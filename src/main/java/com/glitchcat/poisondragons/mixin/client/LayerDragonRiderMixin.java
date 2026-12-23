package com.glitchcat.poisondragons.mixin.client;

import com.github.alexthe666.iceandfire.client.ClientProxy;
import com.github.alexthe666.iceandfire.client.render.entity.layer.LayerDragonRider;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.bond.BondHolder;
import com.glitchcat.poisondragons.bond.DragonBond;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O dono levado pela gola: pendurado de pé sob o focinho, balançando de leve, em vez de atravessado nele como uma presa. */
@Mixin(value = LayerDragonRider.class, remap = false)
public abstract class LayerDragonRiderMixin {
    @Shadow
    protected abstract void translateToBody(PoseStack stack);

    @Shadow
    protected abstract void translateToHead(PoseStack stack);

    @Shadow
    public abstract <E extends Entity> void renderEntity(E entity, int x, int y, int z, float yaw, float partialTicks, PoseStack stack, MultiBufferSource buffers, int light);

    @Inject(method = {
            "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILcom/github/alexthe666/iceandfire/entity/EntityDragonBase;FFFFFF)V",
            "m_6494_(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILcom/github/alexthe666/iceandfire/entity/EntityDragonBase;FFFFFF)V"},
            at = @At("HEAD"), cancellable = true, require = 0)
    private void poisondragons$byTheScruff(PoseStack stack, MultiBufferSource buffers, int light, EntityDragonBase dragon, float swing, float swingAmount,
                                           float partial, float age, float headYaw, float headPitch, CallbackInfo ci) {
        DragonBond bond = ((BondHolder) dragon).poisondragons$bondIfPresent();
        if (bond == null || !bond.hauling() || dragon.getPassengers().isEmpty()) {
            return;
        }
        ci.cancel();
        Entity owner = dragon.getFirstPassenger();
        Minecraft mc = Minecraft.getInstance();
        ClientProxy.currentDragonRiders.remove(owner.getUUID());
        if (owner != mc.player || !mc.options.getCameraType().isFirstPerson()) {
            float scale = Math.max(0.05F, dragon.getRenderSize() / 3.0F);
            // só o lugar da boca, sem a inclinação da cabeça: ele pende reto
            stack.pushPose();
            Matrix4f body = new Matrix4f(stack.last().pose());
            this.translateToBody(stack);
            this.translateToHead(stack);
            Vector3f mouth = body.invert().mul(stack.last().pose()).transformPosition(new Vector3f(0.0F, 0.12F, -0.62F));
            stack.popPose();
            stack.pushPose();
            stack.translate(mouth.x, mouth.y, mouth.z);
            stack.mulPose(Axis.ZP.rotationDegrees(180.0F));
            stack.scale(1.0F / scale, 1.0F / scale, 1.0F / scale);
            float speed = (float) dragon.getDeltaMovement().horizontalDistance();
            stack.mulPose(Axis.XP.rotationDegrees(Mth.clamp(speed * 40.0F, 0.0F, 30.0F) + 3.0F * Mth.sin(age * 0.13F)));
            stack.mulPose(Axis.ZP.rotationDegrees(5.0F * Mth.sin(age * 0.09F)));
            float yaw = Mth.rotLerp(partial, owner.yRotO, owner.getYRot());
            if (owner instanceof net.minecraft.world.entity.LivingEntity living) {
                yaw = Mth.rotLerp(partial, living.yBodyRotO, living.yBodyRot);
            }
            stack.mulPose(Axis.YP.rotationDegrees(yaw + 180.0F)); // de costas para o peito do dragão: olha para onde ele vai
            stack.translate(0.0F, -owner.getBbHeight() * 0.80F, 0.0F);
            this.renderEntity(owner, 0, 0, 0, 0.0F, partial, stack, buffers, light);
            stack.popPose();
        }
        ClientProxy.currentDragonRiders.add(owner.getUUID());
    }
}
