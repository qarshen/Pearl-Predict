package hu.pearlpredict;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Ender pearl fizika: leérkezési pont előrejelzése és célzás számítása. */
public final class Predictor {
	private Predictor() {}

	private static final double GRAVITY = 0.03;
	private static final double DRAG = 0.99;
	private static final double THROW_SPEED = 1.5;

	public record Aim(float yaw, float pitch, double miss) {}

	/** Hol fog becsapódni a levegőben lévő pearl? (null, ha a végtelenbe/void-ba repül) */
	public static Vec3 predictLanding(ClientLevel level, Entity pearl) {
		Vec3 pos = pearl.position();
		Vec3 vel = pearl.getDeltaMovement();
		for (int t = 0; t < 400; t++) {
			Vec3 next = pos.add(vel);
			BlockHitResult hit = level.clip(new ClipContext(
				pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pearl));
			if (hit.getType() != HitResult.Type.MISS) {
				return hit.getLocation();
			}
			pos = next;
			vel = new Vec3(vel.x * DRAG, vel.y * DRAG - GRAVITY, vel.z * DRAG);
			if (pos.y < -128) return null;
		}
		return null;
	}

	/**
	 * Kiszámolja, milyen yaw/pitch-csel kell eldobni a saját pearlt, hogy a célpont közelébe érjen.
	 * Több megoldás esetén a laposabb (gyorsabb) ívet választja.
	 */
	public static Aim solveAim(Vec3 eye, Vec3 target) {
		Vec3 start = new Vec3(eye.x, eye.y - 0.1, eye.z);
		double dx = target.x - start.x;
		double dz = target.z - start.z;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));

		Aim best = null;
		double bestMiss = Double.MAX_VALUE;
		Aim flat = null;
		int flatTicks = Integer.MAX_VALUE;

		for (int i = -890; i <= 890; i++) {
			float pitch = i / 10.0f;
			double[] r = simulate(start, yaw, pitch, target); // {legkisebb távolság, tick}
			if (r[0] < bestMiss) {
				bestMiss = r[0];
				best = new Aim(yaw, pitch, r[0]);
			}
			if (r[0] < 0.6 && r[1] < flatTicks) {
				flatTicks = (int) r[1];
				flat = new Aim(yaw, pitch, r[0]);
			}
		}
		return flat != null ? flat : best;
	}

	private static double[] simulate(Vec3 start, float yaw, float pitch, Vec3 target) {
		double yr = Math.toRadians(yaw);
		double pr = Math.toRadians(pitch);
		double cp = Math.cos(pr);
		Vec3 vel = new Vec3(-Math.sin(yr) * cp, -Math.sin(pr), Math.cos(yr) * cp).scale(THROW_SPEED);
		Vec3 pos = start;
		double minDist = Double.MAX_VALUE;
		int minTick = 0;
		for (int t = 1; t <= 160; t++) {
			Vec3 next = pos.add(vel);
			double d = distToSegment(target, pos, next);
			if (d < minDist) {
				minDist = d;
				minTick = t;
			}
			pos = next;
			vel = new Vec3(vel.x * DRAG, vel.y * DRAG - GRAVITY, vel.z * DRAG);
			if (vel.y < 0 && pos.y < target.y - 4) break;
		}
		return new double[] { minDist, minTick };
	}

	private static double distToSegment(Vec3 p, Vec3 a, Vec3 b) {
		Vec3 ab = b.subtract(a);
		double len2 = ab.lengthSqr();
		double t = len2 == 0 ? 0 : p.subtract(a).dot(ab) / len2;
		t = Math.max(0, Math.min(1, t));
		return p.distanceTo(a.add(ab.scale(t)));
	}
}
