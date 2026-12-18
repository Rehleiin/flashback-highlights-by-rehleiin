package de.rehleiin.flashbackhighlights.mixin;

import com.moulberry.flashback.exporting.ExportJob;
import com.moulberry.flashback.exporting.ExportSettings;
import de.rehleiin.flashbackhighlights.PovSpectator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Makes POV highlight scenes spectate the player during export, also from the export queue. */
@Mixin(targets = "com.moulberry.flashback.exporting.ExportJob", remap = false)
public abstract class ExportJobMixin {
    @Inject(method = "run()V", at = @At("HEAD"), remap = false, require = 0)
    private void flashbackhighlights$povBeforeExport(CallbackInfo ci) {
        ExportSettings settings = ((ExportJob) (Object) this).getSettings();
        if (settings != null) PovSpectator.beforeExport(settings.editorState());
    }
}
