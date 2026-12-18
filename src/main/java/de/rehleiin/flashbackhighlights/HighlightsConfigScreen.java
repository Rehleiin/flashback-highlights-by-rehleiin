package de.rehleiin.flashbackhighlights;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class HighlightsConfigScreen extends Screen {
    private final Screen parent;
    private final boolean cameraPage;

    public HighlightsConfigScreen(Screen parent) {
        this(parent, false);
    }

    private HighlightsConfigScreen(Screen parent, boolean cameraPage) {
        super(Component.translatable("flashback_highlights.config.title"));
        this.parent = parent;
        this.cameraPage = cameraPage;
    }

    @Override
    protected void init() {
        Button markers = Button.builder(Component.translatable("flashback_highlights.config.tab_markers"),
                b -> this.minecraft.gui.setScreen(new HighlightsConfigScreen(this.parent, false)))
            .bounds(this.width / 2 - 125, 10, 122, 20).build();
        Button cameras = Button.builder(Component.translatable("flashback_highlights.config.tab_scenes"),
                b -> this.minecraft.gui.setScreen(new HighlightsConfigScreen(this.parent, true)))
            .bounds(this.width / 2 + 3, 10, 122, 20).build();
        markers.active = cameraPage;
        cameras.active = !cameraPage;
        this.addRenderableWidget(markers);
        this.addRenderableWidget(cameras);

        Component on = Component.translatable("flashback_highlights.config.on");
        Component off = Component.translatable("flashback_highlights.config.off");
        int y = 40;
        if (!cameraPage) {
            for (MarkerType type : MarkerType.ALL) {
                this.addRenderableWidget(CycleButton.booleanBuilder(on, off, HighlightsConfig.enabled(type))
                    .create(this.width / 2 - 125, y, 250, 20, Component.translatable(type.translationKey()),
                        (button, value) -> HighlightsConfig.set(type, value)));
                y += 24;
            }
        } else {
            for (CameraStyle style : CameraStyle.ALL) {
                this.addRenderableWidget(CycleButton.booleanBuilder(on, off, HighlightsConfig.enabled(style))
                    .create(this.width / 2 - 125, y, 250, 20, Component.translatable(style.translationKey()),
                        (button, value) -> HighlightsConfig.set(style, value)));
                y += 24;
            }
            this.addRenderableWidget(CycleButton.builder(HighlightsConfigScreen::seconds, HighlightsConfig.secondsBefore())
                .withValues(5, 10, 15, 20, 30)
                .create(this.width / 2 - 125, y, 250, 20, Component.translatable("flashback_highlights.config.before"),
                    (button, value) -> HighlightsConfig.setSecondsBefore(value)));
            y += 24;
            this.addRenderableWidget(CycleButton.builder(HighlightsConfigScreen::seconds, HighlightsConfig.secondsAfter())
                .withValues(3, 5, 10, 15)
                .create(this.width / 2 - 125, y, 250, 20, Component.translatable("flashback_highlights.config.after"),
                    (button, value) -> HighlightsConfig.setSecondsAfter(value)));
        }

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
            .bounds(this.width / 2 - 100, this.height - 27, 200, 20).build());
    }

    private static Component seconds(Integer s) {
        return Component.literal(s + " s");
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
