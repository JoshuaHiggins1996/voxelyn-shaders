package net.irisshaders.iris.helpers;

/**
 * Packs and unpacks colours stored as 0xAABBGGRR, the byte order NativeImage uses.
 */
public final class ColorABGR {
	private ColorABGR() {
	}

	public static int pack(int r, int g, int b, int a) {
		return (a & 0xFF) << 24 | (b & 0xFF) << 16 | (g & 0xFF) << 8 | (r & 0xFF);
	}

	public static int unpackRed(int color) {
		return color & 0xFF;
	}

	public static int unpackGreen(int color) {
		return color >> 8 & 0xFF;
	}

	public static int unpackBlue(int color) {
		return color >> 16 & 0xFF;
	}

	public static int unpackAlpha(int color) {
		return color >> 24 & 0xFF;
	}
}
