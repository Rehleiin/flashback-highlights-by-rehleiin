package de.rehleiin.flashbackhighlights.mixin;

import com.moulberry.flashback.Flashback;
import de.rehleiin.flashbackhighlights.QueueFiller;
import de.rehleiin.flashbackhighlights.ReplayHighlights;
import imgui.moulberry90.ImGui;
import net.minecraft.client.resources.language.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds "Set highlight here" and "Export highlights (n)" to Flashback's menu bar. */
@Mixin(targets = "com.moulberry.flashback.editor.ui.windows.MainMenuBar", remap = false)
public abstract class MenuBarMixin {
    @Inject(method = "renderInner()V", at = @At("RETURN"), remap = false, require = 0)
    private static void flashbackhighlights$buttons(CallbackInfo ci) {
        if (!Flashback.isInReplay() || Flashback.isExporting()) return;
        ReplayHighlights.checkEditorKey();
        if (ImGui.menuItem(I18n.get("flashback_highlights.menu.add") + "##flashback_highlights_add")) {
            ReplayHighlights.request();
        }
        int count = QueueFiller.highlightScenes();
        if (count <= 0) return;
        if (ImGui.menuItem(I18n.get("flashback_highlights.menu.export", count) + "##flashback_highlights_export")) {
            QueueFiller.exportAll();
        }
    }
}
