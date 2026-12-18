package de.rehleiin.flashbackhighlights.mixin;

import de.rehleiin.flashbackhighlights.Watcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Flashback hears your own microphone here while recording. */
@Mixin(targets = "com.moulberry.flashback.compat.simple_voice_chat.SimpleVoiceChatRecorder", remap = false)
public abstract class VoiceMixin {
    @Inject(method = "onSendSound", at = @At("HEAD"), remap = false, require = 0)
    private static void flashbackhighlights$voice(CallbackInfo ci) {
        Watcher.onOwnVoice();
    }
}
