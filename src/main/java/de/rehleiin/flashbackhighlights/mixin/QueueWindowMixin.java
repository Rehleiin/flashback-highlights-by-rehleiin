package de.rehleiin.flashbackhighlights.mixin;

import de.rehleiin.flashbackhighlights.QueueFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Opening the export queue brings the highlight entries up to date with the scenes. */
@Mixin(targets = "com.moulberry.flashback.editor.ui.windows.ExportQueueWindow", remap = false)
public abstract class QueueWindowMixin {
    @Inject(method = "open()V", at = @At("HEAD"), remap = false, require = 0)
    private static void flashbackhighlights$refresh(CallbackInfo ci) {
        QueueFiller.refresh();
    }
}
