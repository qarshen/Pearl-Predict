package hu.pearlpredict;

import java.util.Map;
import java.util.UUID;

import hu.pearlpredict.mixin.BossHealthOverlayAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.player.AbstractClientPlayer;

public final class BossBarReader {
	private BossBarReader() {}

	/**
	 * A képernyő tetején lévő boss bar(ok) szövegében keresi egy betöltött játékos nevét.
	 * A leghosszabb egyező nevet választja (hogy a "Bob" ne vegye el a "Bobby" elől).
	 */
	public static AbstractClientPlayer findTarget(Minecraft mc) {
		if (mc.level == null || mc.player == null) return null;
		Map<UUID, LerpingBossEvent> events =
			((BossHealthOverlayAccessor) mc.gui.getBossOverlay()).pearlpredict$getEvents();
		if (events.isEmpty()) return null;

		AbstractClientPlayer best = null;
		int bestLen = 0;
		for (LerpingBossEvent event : events.values()) {
			String text = event.getName().getString();
			for (AbstractClientPlayer p : mc.level.players()) {
				if (p == mc.player) continue;
				String name = p.getName().getString();
				if (name.length() > bestLen && text.contains(name)) {
					best = p;
					bestLen = name.length();
				}
			}
		}
		return best;
	}
}
