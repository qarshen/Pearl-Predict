package hu.pearlpredict;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class PearlAutoThrower {
	private PearlAutoThrower() {}

	/** Már feldolgozott pearl entitások. */
	private static final Set<Integer> seen = new HashSet<>();

	private static int pendingId = -1;
	private static int ticksLeft = 0;
	private static Vec3 lastLanding = null;
	private static AbstractClientPlayer pendingThrower = null;

	private static void reset() {
		seen.clear();
		pendingId = -1;
		lastLanding = null;
		pendingThrower = null;
	}

	public static void tick(Minecraft mc) {
		ModConfig cfg = ModConfig.get();
		if (mc.level == null || mc.player == null || mc.gameMode == null || !cfg.enabled) {
			reset();
			return;
		}

		AbstractClientPlayer target = BossBarReader.findTarget(mc);

		Set<Integer> present = new HashSet<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e.getType() != EntityType.ENDER_PEARL) continue;
			present.add(e.getId());
			if (seen.contains(e.getId())) continue;
			if (e.getDeltaMovement().lengthSqr() < 0.01) continue; // még nincs sebessége

			seen.add(e.getId());
			AbstractClientPlayer thrower = nearestPlayer(mc, e.position(), 4.0);
			if (thrower == null || thrower == mc.player) continue; // a saját pearlünk kihagyva
			if (cfg.onlyBossBarTarget && thrower != target) continue;

			pendingId = e.getId();
			pendingThrower = thrower;
			ticksLeft = cfg.delayTicks;
			lastLanding = Predictor.predictLanding(mc.level, e);
			message(mc, "§e" + thrower.getName().getString() + " pearlt dobott...");
		}
		seen.retainAll(present);

		if (pendingId != -1) {
			Entity pearl = mc.level.getEntity(pendingId);
			boolean inFlight = pearl != null && !pearl.isRemoved();
			if (inFlight) {
				Vec3 l = Predictor.predictLanding(mc.level, pearl);
				if (l != null) lastLanding = l;
			}
			if (ticksLeft-- <= 0) {
				fire(mc, cfg, inFlight);
				pendingId = -1;
				pendingThrower = null;
			}
		}
	}

	private static AbstractClientPlayer nearestPlayer(Minecraft mc, Vec3 pos, double maxDist) {
		AbstractClientPlayer best = null;
		double bestD = maxDist;
		for (AbstractClientPlayer p : mc.level.players()) {
			double d = p.getEyePosition().distanceTo(pos);
			if (d < bestD) {
				bestD = d;
				best = p;
			}
		}
		return best;
	}

	private static void fire(Minecraft mc, ModConfig cfg, boolean pearlStillInFlight) {
		if (lastLanding == null) {
			message(mc, "§cNem sikerült kiszámolni, hova esik a pearl.");
			return;
		}
		Vec3 aimPoint = lastLanding.add(0, 1.0, 0);
		// Ha a pearl már leért és a játékos tényleg ott van, rá célzunk.
		if (!pearlStillInFlight && pendingThrower != null && !pendingThrower.isRemoved()
			&& pendingThrower.position().distanceTo(lastLanding) < 5.0) {
			aimPoint = pendingThrower.position().add(0, 0.9, 0);
		}

		Predictor.Aim aim = Predictor.solveAim(mc.player.getEyePosition(), aimPoint);
		if (aim == null || aim.miss() > cfg.maxMiss) {
			message(mc, "§cTúl messze van, nem érem el.");
			return;
		}
		throwPearl(mc, aim);
	}

	private static void throwPearl(Minecraft mc, Predictor.Aim aim) {
		LocalPlayer p = mc.player;

		InteractionHand hand = null;
		int slot = -1;
		if (p.getOffhandItem().is(Items.ENDER_PEARL)) {
			hand = InteractionHand.OFF_HAND;
		} else {
			int selected = p.getInventory().getSelectedSlot();
			if (p.getInventory().getItem(selected).is(Items.ENDER_PEARL)) {
				slot = selected;
			} else {
				for (int i = 0; i < 9; i++) {
					if (p.getInventory().getItem(i).is(Items.ENDER_PEARL)) {
						slot = i;
						break;
					}
				}
			}
			if (slot != -1) hand = InteractionHand.MAIN_HAND;
		}
		if (hand == null) {
			message(mc, "§cNincs ender pearl a hotbaron / off-handben.");
			return;
		}

		ItemStack stack = hand == InteractionHand.OFF_HAND ? p.getOffhandItem() : p.getInventory().getItem(slot);
		if (p.getCooldowns().isOnCooldown(stack)) {
			message(mc, "§cAz ender pearl cooldownon van.");
			return;
		}

		int oldSlot = p.getInventory().getSelectedSlot();
		float oldYaw = p.getYRot();
		float oldPitch = p.getXRot();

		if (hand == InteractionHand.MAIN_HAND) p.getInventory().setSelectedSlot(slot);
		p.setYRot(aim.yaw());
		p.setXRot(aim.pitch());
		mc.gameMode.useItem(p, hand);
		p.setYRot(oldYaw);
		p.setXRot(oldPitch);
		p.getInventory().setSelectedSlot(oldSlot);

		message(mc, "§aPearl eldobva!");
	}

	private static void message(Minecraft mc, String text) {
		if (ModConfig.get().messages && mc.player != null) {
			mc.player.displayClientMessage(Component.literal(text), true);
		}
	}
}
