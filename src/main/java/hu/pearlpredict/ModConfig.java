package hu.pearlpredict;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

public class ModConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ModConfig instance = new ModConfig();

	/** Be van-e kapcsolva a mod. */
	public boolean enabled = true;
	/** Késleltetés tickben (20 tick = 1 mp). Alapból 10 = fél másodperc. */
	public int delayTicks = 10;
	/** Csak a boss baron szereplő játékosra dobjon (ha ki van kapcsolva, bárkire). */
	public boolean onlyBossBarTarget = true;
	/** Üzenetek az actionbaron. */
	public boolean messages = true;
	/** Ha a számított dobás ennyi blokknál jobban elmegy mellette, nem dob. */
	public double maxMiss = 3.0;

	public static ModConfig get() {
		return instance;
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("pearlpredict.json");
	}

	public static void load() {
		try {
			Path p = path();
			if (Files.exists(p)) {
				try (Reader r = Files.newBufferedReader(p)) {
					ModConfig c = GSON.fromJson(r, ModConfig.class);
					if (c != null) instance = c;
				}
			}
		} catch (Exception e) {
			System.err.println("[PearlPredict] Config betöltési hiba: " + e);
		}
		save();
	}

	public static void save() {
		try (Writer w = Files.newBufferedWriter(path())) {
			GSON.toJson(instance, w);
		} catch (Exception e) {
			System.err.println("[PearlPredict] Config mentési hiba: " + e);
		}
	}
}
