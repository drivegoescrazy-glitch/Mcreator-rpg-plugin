package net.mcreator.rpgstats.design;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Generates the 16x16 item texture of an imported weapon. The blade is tinted with the rarity colour, so every
 * imported weapon is immediately visible in the MCreator item list and in game without an external texture file.
 */
public final class ItemTexture {

	public static final int SIZE = 16;

	private ItemTexture() {
	}

	/** Creates a 16x16 pixel sword icon and writes it as PNG. */
	public static void writePng(File target, String rarityColor) throws IOException {
		File parent = target.getParentFile();
		if (parent != null && !parent.isDirectory() && !parent.mkdirs() && !parent.isDirectory())
			throw new IOException("Could not create folder " + parent);

		BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		Color base = parseColor(rarityColor);
		Color bladeLight = mix(base, Color.WHITE, 0.55);
		Color bladeMid = mix(base, Color.WHITE, 0.2);
		Color edge = mix(base, Color.BLACK, 0.35);
		Color guard = new Color(0x4A4A52);
		Color guardLight = new Color(0x7A7A85);
		Color handle = new Color(0x6B4423);
		Color handleLight = new Color(0x8B5A2B);
		Color pommel = new Color(0xE0B040);

		// blade (2 pixels wide, tip at the top)
		for (int y = 0; y <= 9; y++) {
			int left = bladeLight.getRGB();
			int right = y == 0 ? bladeLight.getRGB() : bladeMid.getRGB();
			image.setRGB(7, y, left);
			image.setRGB(8, y, right);
			if (y >= 1 && y <= 8) {
				image.setRGB(6, y, edge.getRGB());
				image.setRGB(9, y, edge.getRGB());
			}
		}
		// crossguard
		for (int x = 4; x <= 11; x++) {
			image.setRGB(x, 10, guardLight.getRGB());
			image.setRGB(x, 11, guard.getRGB());
		}
		// handle
		for (int y = 12; y <= 14; y++) {
			image.setRGB(7, y, handle.getRGB());
			image.setRGB(8, y, handleLight.getRGB());
		}
		// pommel
		image.setRGB(7, 15, pommel.getRGB());
		image.setRGB(8, 15, pommel.darker().getRGB());

		ImageIO.write(image, "png", target);
	}

	private static Color parseColor(String hex) {
		try {
			String value = hex == null ? "" : hex.trim();
			if (value.startsWith("#"))
				value = value.substring(1);
			return new Color(Integer.parseInt(value, 16) & 0xFFFFFF);
		} catch (Exception e) {
			return new Color(0xFFFFFF);
		}
	}

	private static Color mix(Color a, Color b, double ratio) {
		double r = 1.0 - ratio;
		return new Color((int) Math.round(a.getRed() * r + b.getRed() * ratio),
				(int) Math.round(a.getGreen() * r + b.getGreen() * ratio),
				(int) Math.round(a.getBlue() * r + b.getBlue() * ratio));
	}
}
