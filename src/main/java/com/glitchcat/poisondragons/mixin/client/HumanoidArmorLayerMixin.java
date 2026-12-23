package com.glitchcat.poisondragons.mixin.client;

import com.glitchcat.poisondragons.client.gear.GearLook;
import com.glitchcat.poisondragons.client.gear.GearSheen;
import com.glitchcat.poisondragons.client.gear.TrimUv;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraftforge.client.ForgeHooksClient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Na armadura vestida: o reflexo do aço, o pulsar da Liga e o acabamento no lugar certo nos modelos do Ice and Fire. */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin<T extends LivingEntity, A extends HumanoidModel<T>> {
    @Shadow
    @Final
    private TextureAtlas armorTrimAtlas;

    @Inject(method = "renderArmorPiece", at = @At("RETURN"), require = 0)
    private void poisondragons$sheen(PoseStack pose, MultiBufferSource buffers, T entity, EquipmentSlot slot, int light, A model, CallbackInfo ci) {
        ItemStack stack = entity.getItemBySlot(slot);
        if (stack.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot && GearLook.hasSheen(armor)) {
            GearSheen.armor(entity, stack, slot, ForgeHooksClient.getArmorModel(entity, stack, slot, model), pose, buffers);
        }
    }

    @Inject(method = "renderTrim(Lnet/minecraft/world/item/ArmorMaterial;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/item/armortrim/ArmorTrim;Lnet/minecraft/client/model/Model;Z)V",
            at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void poisondragons$trim(ArmorMaterial material, PoseStack pose, MultiBufferSource buffers, int light, ArmorTrim trim, Model model, boolean inner, CallbackInfo ci) {
        if (model.getClass().getName().startsWith("com.github.alexthe666.iceandfire.")) {
            model.renderToBuffer(pose, new TrimUv(this.armorTrimAtlas.getSprite(inner ? trim.innerTexture(material) : trim.outerTexture(material))
                    .wrap(buffers.getBuffer(Sheets.armorTrimsSheet()))), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            ci.cancel();
        }
    }
}
