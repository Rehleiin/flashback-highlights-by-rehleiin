package de.rehleiin.flashbackhighlights.mixin;

import de.rehleiin.flashbackhighlights.Watcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.Minecraft", remap = false)
public abstract class MinecraftMixin {
    @Inject(method = "tick()V", at = @At("TAIL"), remap = false, require = 1)
    private void flashbackhighlights$tick(CallbackInfo ci) {
        Watcher.tick();
        de.rehleiin.flashbackhighlights.SceneBuilder.tick();
        de.rehleiin.flashbackhighlights.ReplayHighlights.tick();
        de.rehleiin.flashbackhighlights.PovSpectator.tick();
    }
}
