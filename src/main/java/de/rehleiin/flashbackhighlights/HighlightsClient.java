package de.rehleiin.flashbackhighlights;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class HighlightsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("flashback_highlights", "main"));
        Watcher.highlightKey = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.flashback_highlights.highlight", 19, category));
        // Not the same key: P is Flashback's own pause key in the replay editor.
        ReplayHighlights.key = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.flashback_highlights.replay_highlight", 11, category));
    }
}
