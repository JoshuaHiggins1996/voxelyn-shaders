package net.irisshaders.iris.platform;

import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.gui.screen.ShaderPackScreen;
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
import net.voxelyn.api.client.render.ShaderStatus;

/**
 * Voxelyn: this mod's client entry point. The renderer itself starts from its mixins; this registers the key bindings,
 * makes the shader pack screen the mod's settings screen in the Mods menu, and tells other mods whether a pack is on.
 */
public final class VoxelynClient implements ClientModInitializer {
	@Override
	public void onInitializeClient(ClientContext ctx) {
		IrisFabricHelpers.keyRegistrar = key -> {
			ctx.keyMapping(key);
			return key;
		};
		Iris.createKeybinds();
		ctx.configScreen(ShaderPackScreen::new);
		ctx.services().provide(ShaderStatus.class, new Status());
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

	/**
	 * Voxelyn: what other mods hear from {@code ctx.shaders()}. Iris's own API keeps a pipeline ready outside a world and
	 * the game's own one when a pack fails to load; neither counts as a pack drawing the world.
	 */
	private static final class Status implements ShaderStatus {
		@Override
		public boolean active() {
			return Minecraft.getInstance().level != null && IrisApi.getInstance().isShaderPackInUse();
		}

		@Override
		public boolean drawingShadows() {
			return IrisApi.getInstance().isRenderingShadowPass();
		}
	}
}
