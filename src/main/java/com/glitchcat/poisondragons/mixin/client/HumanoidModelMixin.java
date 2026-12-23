package com.glitchcat.poisondragons.mixin.client;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.bond.BondHolder;
import com.glitchcat.poisondragons.bond.DragonBond;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pego pela gola, o dono fica como filhote de gato: braços e pernas encolhidos à frente, balançando. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Shadow
    @Final
    public ModelPart head;
    @Shadow
    @Final
    public ModelPart hat;
    @Shadow
    @Final
    public ModelPart rightArm;
    @Shadow
    @Final
    public ModelPart leftArm;
    @Shadow
    @Final
    public ModelPart rightLeg;
    @Shadow
    @Final
    public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"), require = 0)
    private void poisondragons$kitten(LivingEntity entity, float swing, float swingAmount, float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (!(entity.getVehicle() instanceof EntityDragonBase dragon)) {
            return;
        }
        DragonBond bond = ((BondHolder) dragon).poisondragons$bondIfPresent();
        if (bond == null || !bond.hauling()) {
            return;
        }
        float sway = 0.08F * Mth.sin(age * 0.13F);
        this.rightLeg.xRot = -1.05F + sway;
        this.leftLeg.xRot = -0.85F - sway;
        this.rightLeg.yRot = 0.12F;
        this.leftLeg.yRot = -0.12F;
        this.rightLeg.zRot = this.leftLeg.zRot = 0.0F;
        this.rightArm.xRot = -0.95F - sway;
        this.leftArm.xRot = -0.95F + sway;
        this.rightArm.yRot = -0.35F;
        this.leftArm.yRot = 0.35F;
        this.rightArm.zRot = this.leftArm.zRot = 0.0F;
        this.head.xRot = Math.max(this.head.xRot, 0.15F);
        this.hat.copyFrom(this.head);
    }
}
