package de.rehleiin.flashbackhighlights.mixin;

import de.rehleiin.flashbackhighlights.MarkerType;
import de.rehleiin.flashbackhighlights.Markers;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.components.toasts.ToastManager", remap = false)
public abstract class ToastMixin {
    @Inject(method = "addToast(Lnet/minecraft/client/gui/components/toasts/Toast;)V", at = @At("HEAD"), remap = false, require = 1)
    private void flashbackhighlights$advancement(Toast toast, CallbackInfo ci) {
        if (toast instanceof AdvancementToast) Markers.set(MarkerType.ADVANCEMENT, "Advancement");
    }
}
