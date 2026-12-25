package de.kiwi.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.kiwi.modules.ItemModelModule;
import de.kiwi.modules.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item Model: verschiebt/dreht/skaliert das Item in der Hand (nur die Darstellung). */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandMixin {
    @Inject(method = "applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V", at = @At("TAIL"))
    private void kiwi$transform(PoseStack poseStack, HumanoidArm arm, float equip, CallbackInfo ci) {
        ItemModelModule m = Modules.ITEM_MODEL;
        if (m == null || !m.enabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean rightArm = arm == HumanoidArm.RIGHT;
        boolean mainIsRight = mc.player.getMainArm() == HumanoidArm.RIGHT;
        ItemStack stack = (rightArm == mainIsRight) ? mc.player.getMainHandItem() : mc.player.getOffhandItem();
        ItemModelModule.Pose p = m.poseFor(rightArm, stack);
        if (p.isDefault()) return;
        int side = rightArm ? 1 : -1;
        poseStack.translate(p.x * side, p.y, p.z);
        poseStack.mulPose(new Quaternionf().rotationXYZ((float) Math.toRadians(p.rx), (float) Math.toRadians(p.ry * side), (float) Math.toRadians(p.rz * side)));
        poseStack.scale(p.scale, p.scale, p.scale);
    }
}
