package de.kiwi.mixin;

import de.kiwi.modules.Modules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Schimmer pro Item an/aus (nur Darstellung auf deinem PC). */
@Mixin(ItemStack.class)
public abstract class ItemFoilMixin {
    @Inject(method = "hasFoil()Z", at = @At("HEAD"), cancellable = true)
    private void kiwi$foil(CallbackInfoReturnable<Boolean> cir) {
        if (Modules.GLINT == null || !Modules.GLINT.enabled || Modules.GLINT.perItem.isEmpty()) return;
        ItemStack self = (ItemStack) (Object) this;
        if (self.isEmpty()) return;
        Boolean o = Modules.GLINT.override(BuiltInRegistries.ITEM.getKey(self.getItem()).toString());
        if (o != null) cir.setReturnValue(o);
    }
}
