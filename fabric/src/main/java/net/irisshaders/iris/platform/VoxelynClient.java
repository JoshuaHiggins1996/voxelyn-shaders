package net.irisshaders.iris.platform;

import net.irisshaders.iris.Iris;
import net.irisshaders.iris.gui.screen.ShaderPackScreen;
import net.minecraft.client.KeyMapping;
import net.voxelyn.api.client.ClientContext;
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
