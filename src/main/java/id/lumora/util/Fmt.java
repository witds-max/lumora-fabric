package id.lumora.util;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/** Parser kode warna: &a, &l, &r, dan hex &#55ccff -> Component / JSON. */
public final class Fmt {
	private static final int[] LEGACY = {
			0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
			0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
	};

	private record Seg(String text, int color, boolean bold, boolean italic, boolean underline, boolean strike, boolean obf) {
	}

	private Fmt() {
	}

	private static List<Seg> parse(String in) {
		List<Seg> out = new ArrayList<>();
		if (in == null) {
			return out;
		}
		StringBuilder buf = new StringBuilder();
		int color = -1;
		boolean b = false, i = false, u = false, s = false, o = false;
		for (int idx = 0; idx < in.length(); idx++) {
			char c = in.charAt(idx);
			if ((c == '&' || c == '\u00a7') && idx + 1 < in.length()) {
				char n = in.charAt(idx + 1);
				int hex = -1;
				if (n == '#' && idx + 7 < in.length()) {
					try {
						hex = Integer.parseInt(in.substring(idx + 2, idx + 8), 16);
					} catch (NumberFormatException ignored) {
						hex = -1;
					}
				}
				if (hex >= 0) {
					flush(out, buf, color, b, i, u, s, o);
					color = hex;
					b = i = u = s = o = false;
					idx += 7;
					continue;
				}
				char l = Character.toLowerCase(n);
				int d = Character.digit(l, 16);
				if (d >= 0) {
					flush(out, buf, color, b, i, u, s, o);
					color = LEGACY[d];
					b = i = u = s = o = false;
					idx++;
					continue;
				}
				boolean handled = true;
				switch (l) {
					case 'l', 'o', 'n', 'm', 'k', 'r' -> flush(out, buf, color, b, i, u, s, o);
					default -> handled = false;
				}
				if (handled) {
					switch (l) {
						case 'l' -> b = true;
						case 'o' -> i = true;
						case 'n' -> u = true;
						case 'm' -> s = true;
						case 'k' -> o = true;
						default -> {
							color = -1;
							b = i = u = s = o = false;
						}
					}
					idx++;
					continue;
				}
			}
			buf.append(c);
		}
		flush(out, buf, color, b, i, u, s, o);
		return out;
	}

	private static void flush(List<Seg> out, StringBuilder buf, int color, boolean b, boolean i, boolean u, boolean s, boolean o) {
		if (buf.length() > 0) {
			out.add(new Seg(buf.toString(), color, b, i, u, s, o));
			buf.setLength(0);
		}
	}

	public static MutableComponent component(String in) {
		return build(in, false);
	}

	/** Untuk nama/lore item: italic default dimatikan. */
	public static MutableComponent item(String in) {
		return build(in, true);
	}

	private static MutableComponent build(String in, boolean noItalic) {
		MutableComponent root = Component.empty();
		if (noItalic) {
			root.withStyle(st -> st.withItalic(false));
		}
		for (Seg g : parse(in)) {
			Style st = Style.EMPTY;
			if (g.color() >= 0) {
				st = st.withColor(TextColor.fromRgb(g.color()));
			}
			if (g.bold()) {
				st = st.withBold(true);
			}
			if (g.italic()) {
				st = st.withItalic(true);
			}
			if (g.underline()) {
				st = st.withUnderlined(true);
			}
			if (g.strike()) {
				st = st.withStrikethrough(true);
			}
			if (g.obf()) {
				st = st.withObfuscated(true);
			}
			root.append(Component.literal(g.text()).setStyle(st));
		}
		return root;
	}

	/** Teks apa adanya (kode & di dalam text TIDAK diproses), diberi gaya dari kode di depan. */
	public static MutableComponent plain(String codes, String text) {
		List<Seg> segs = parse((codes == null ? "" : codes) + "x");
		Style st = Style.EMPTY;
		if (!segs.isEmpty()) {
			Seg g = segs.get(segs.size() - 1);
			if (g.color() >= 0) {
				st = st.withColor(TextColor.fromRgb(g.color()));
			}
			if (g.bold()) {
				st = st.withBold(true);
			}
			if (g.italic()) {
				st = st.withItalic(true);
			}
			if (g.underline()) {
				st = st.withUnderlined(true);
			}
			if (g.strike()) {
				st = st.withStrikethrough(true);
			}
		}
		return Component.literal(text).setStyle(st);
	}

	/** JSON text component (dipakai untuk command /title). */
	public static String json(String in) {
		StringBuilder sb = new StringBuilder("[\"\"");
		for (Seg g : parse(in)) {
			sb.append(",{\"text\":\"").append(esc(g.text())).append('"');
			if (g.color() >= 0) {
				sb.append(",\"color\":\"#").append(String.format("%06x", g.color())).append('"');
			}
			if (g.bold()) {
				sb.append(",\"bold\":true");
			}
			if (g.italic()) {
				sb.append(",\"italic\":true");
			}
			if (g.underline()) {
				sb.append(",\"underlined\":true");
			}
			if (g.strike()) {
				sb.append(",\"strikethrough\":true");
			}
			if (g.obf()) {
				sb.append(",\"obfuscated\":true");
			}
			sb.append('}');
		}
		return sb.append(']').toString();
	}

	private static String esc(String s) {
		StringBuilder sb = new StringBuilder();
		for (char c : s.toCharArray()) {
			switch (c) {
				case '\\' -> sb.append("\\\\");
				case '"' -> sb.append("\\\"");
				case '\n' -> sb.append("\\n");
				default -> {
					if (c < 0x20) {
						sb.append(String.format("\\u%04x", (int) c));
					} else {
						sb.append(c);
					}
				}
			}
		}
		return sb.toString();
	}
}
