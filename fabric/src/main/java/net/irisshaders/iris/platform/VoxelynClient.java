package net.irisshaders.iris.platform;

import net.irisshaders.iris.Iris;
import net.irisshaders.iris.gui.screen.ShaderPackScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.voxelyn.api.client.ClientContext;
import net.voxelyn.api.client.ClientEvents;
import net.voxelyn.api.client.ClientModInitializer;

/**
 * Voxelyn: this mod's client entry point. The renderer itself starts from its mixins; this registers the key bindings
 * and makes the shader pack screen the mod's settings screen in the Mods menu.
 */
public final class VoxelynClient implements ClientModInitializer {
	private static ClientContext context;

	@Override
	public void onInitializeClient(ClientContext ctx) {
		context = ctx;
		Iris.createKeybinds();
		context = null;
		ctx.configScreen(ShaderPackScreen::new);
		ctx.events().listen(ClientEvents.ScreenInit.class, e -> {
			if (e.screen() instanceof TitleScreen || e.screen() instanceof PauseScreen) {
				addButton(e);
			}
		});
	}

	/** Voxelyn: a "Shaders" button in the title screen and pause menu, sharing the space of the loader's "Mods" button. */
	private static void addButton(ClientEvents.ScreenInit e) {
		Screen screen = e.screen();
		for (GuiEventListener child : screen.children()) {
			if (child instanceof AbstractWidget mods && mods.getMessage().getContents() instanceof TranslatableContents text
				&& text.getKey().equals("voxelyn.mods.button")) {
				// "Shaders" is the longer word, so on the narrow title screen button it gets the bigger share.
				int gap = 4;
				int width = mods.getWidth() >= 160 ? (mods.getWidth() - gap) / 2 : (mods.getWidth() - gap) * 58 / 100;
				mods.setWidth(mods.getWidth() - gap - width);
				e.addWidget(Button.builder(Component.translatable("options.iris.menuButton"),
						b -> Minecraft.getInstance().gui.setScreen(new ShaderPackScreen(screen)))
					.bounds(mods.getX() + mods.getWidth() + gap, mods.getY(), width, 20).build());
				return;
			}
		}
	}

	/** Called by {@link Iris#createKeybinds()} through the platform helpers. */
	static KeyMapping register(KeyMapping key) {
		if (context == null) {
			throw new IllegalStateException("Voxelyn Shaders needs the Voxelyn loader: its client entry point did not run");
		}
		context.keyMapping(key);
		return key;
	}
}
