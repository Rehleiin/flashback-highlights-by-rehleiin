package de.rehleiin.flashbackhighlights.mixin;

import de.rehleiin.flashbackhighlights.Markers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Short on-screen confirmation. Drawn locally, so it never ends up in a replay. */
@Mixin(targets = "net.minecraft.client.gui.Gui", remap = false)
public abstract class GuiMixin {
    @ModifyVariable(method = "extractRenderState(Lnet/minecraft/client/DeltaTracker;ZZ)V", at = @At("STORE"), ordinal = 0, remap = false, require = 1)
    private GuiGraphicsExtractor flashbackhighlights$overlay(GuiGraphicsExtractor graphics) {
        String text = Markers.overlayText;
        if (text != null && System.currentTimeMillis() < Markers.overlayUntil) {
            graphics.centeredText(Minecraft.getInstance().font, text, graphics.guiWidth() / 2, 24, 0xFFFFD54F);
        }
        return graphics;
    }
}
