package com.justgoatthings.climb;

import com.justgoatthings.climb.GoatClimbData.Step;
import com.justgoatthings.climb.GoatClimbData.StepType;
import com.justgoatthings.config.JustGoatThingsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.goat.Goat;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * A small A* over a local 3D grid.
 *
 * <p>Nodes are either normal stand cells or "hang" cells next to a block from
 * {@code #minecraft:goats_spawnable_on}. Vertical edges only exist along such walls. A goat can climb a tag wall
 * in one-block bursts, skip a non-tag block (grabbing the tag block above it), and vault from a wall onto a nearby
 * solid top. Without a tag wall or a tag support, only normal vanilla walking/one-block steps are generated, so a
 * wall made of blocks outside the tag is not climbable.</p>
 */
public final class ClimbPathPlanner {
	private static final Direction[] HORIZONTAL = Direction.Plane.HORIZONTAL.stream().toArray(Direction[]::new);

	private ClimbPathPlanner() {
	}

	public static @Nullable List<Step> findPath(
		ServerLevel level,
		Goat goat,
		BlockPos start,
		BlockPos goal,
		boolean goalHang
	) {
		if (!GoatClimb.isStandable(level, start)) {
			return null;
		}

		if (goalHang ? !GoatClimb.isHangable(level, goal) : !GoatClimb.isStandable(level, goal)) {
			return null;
		}

		int horizontal = JustGoatThingsConfig.climbSearchRadius();
		int vertical = JustGoatThingsConfig.climbSearchVerticalRadius();
		int minX = Math.min(start.getX(), goal.getX()) - horizontal;
		int maxX = Math.max(start.getX(), goal.getX()) + horizontal;
		int minZ = Math.min(start.getZ(), goal.getZ()) - horizontal;
		int maxZ = Math.max(start.getZ(), goal.getZ()) + horizontal;
		int minY = Math.min(start.getY(), goal.getY()) - vertical;
		int maxY = Math.max(start.getY(), goal.getY()) + vertical;

		PriorityQueue<SearchNode> open = new PriorityQueue<>(Comparator.comparingDouble(node -> node.f));
		Map<Key, SearchNode> best = new HashMap<>();
		Set<Key> closed = new HashSet<>();
		Key startKey = new Key(start, false);
		SearchNode startNode = new SearchNode(startKey, 0.0F, heuristic(start, goal), null);
		best.put(startKey, startNode);
		open.add(startNode);

		int maxNodes = JustGoatThingsConfig.climbMaxSearchNodes();
		int visited = 0;

		while (!open.isEmpty() && visited < maxNodes) {
			SearchNode current = open.poll();

			if (current != best.get(current.key)) {
				continue;
			}

			if (!closed.add(current.key)) {
				continue;
			}

			visited++;

			if (current.key.hang == goalHang && current.key.pos.equals(goal)) {
				return reconstruct(current);
			}

			if (!current.key.hang) {
				expandStandNode(level, goat, current, goal, open, best, closed, minX, maxX, minY, maxY, minZ, maxZ);
			} else {
				expandHangNode(level, goat, current, goal, open, best, closed, minX, maxX, minY, maxY, minZ, maxZ);
			}
		}

		return null;
	}

	private static void expandStandNode(
		ServerLevel level,
		Goat goat,
		SearchNode current,
		BlockPos goal,
		PriorityQueue<SearchNode> open,
		Map<Key, SearchNode> best,
		Set<Key> closed,
		int minX,
		int maxX,
		int minY,
		int maxY,
		int minZ,
		int maxZ
	) {
		BlockPos pos = current.key.pos;

		for (Direction direction : HORIZONTAL) {
			BlockPos same = pos.relative(direction);
			consider(level, same, false, 1.0F, current, goal, open, best, closed, minX, maxX, minY, maxY, minZ, maxZ);

			BlockPos up = same.above();
			consider(level, up, false, 1.0F, current, goal, open, best, closed, minX, maxX, minY, maxY, minZ, maxZ);

			for (int drop = 1; drop <= 3; drop++) {
				BlockPos down = same.below(drop);
				consider(
					level,
					down,
					false,
					1.0F + drop * 0.5F,
					current,
					goal,
					open,
					best,
					closed,
					minX,
					maxX,
					minY,
					maxY,
					minZ,
					maxZ
				);
			}
		}

		// Jump up onto a higher support. The climb must be justified by a tag wall or by tag supports at both ends,
		// so jumping over blocks that are not climbable (ice, diorite, ...) works inside a tag climb.
		int maxJump = JustGoatThingsConfig.climbMaxJumpBlocks();

		for (int dy = 2; dy <= maxJump; dy++) {
			for (Direction direction : HORIZONTAL) {
				BlockPos target = pos.relative(direction).above(dy);

				if (!canClimbJump(level, pos, target)) {
					continue;
				}

				if (!hasClearance(level, pos, pos.getY() + 1, target.getY() + 1)) {
					continue;
				}

				consider(
					level,
					target,
					false,
					4.0F + dy * 3.0F,
					current,
					goal,
					open,
					best,
					closed,
					minX,
					maxX,
					minY,
					maxY,
					minZ,
					maxZ
				);
			}
		}

		// Leave the ground to grab a tag wall above. Jumping to a higher grip is only allowed when the wall between
		// has no climbable grip of its own: on a tag wall the goat must climb burst by burst, and higher grips are
		// for skipping non-climbable blocks.
		for (int dy = 1; dy <= maxJump; dy++) {
			BlockPos target = pos.above(dy);

			if (!GoatClimb.isHangable(level, target)) {
				continue;
			}

			if (dy > 1 && hasHangableBetween(level, pos, dy)) {
				continue;
			}

			if (!hasClearance(level, pos, pos.getY() + 1, target.getY() + 1)) {
				continue;
			}

			consider(
				level,
				target,
				true,
				2.0F + dy,
				current,
				goal,
				open,
				best,
				closed,
				minX,
				maxX,
				minY,
				maxY,
				minZ,
				maxZ
			);
		}
	}

	private static void expandHangNode(
		ServerLevel level,
		Goat goat,
		SearchNode current,
		BlockPos goal,
		PriorityQueue<SearchNode> open,
		Map<Key, SearchNode> best,
		Set<Key> closed,
		int minX,
		int maxX,
		int minY,
		int maxY,
		int minZ,
		int maxZ
	) {
		BlockPos pos = current.key.pos;

		for (int dy = 1; dy <= 2; dy++) {
			BlockPos target = pos.above(dy);

			if (!GoatClimb.isHangable(level, target)) {
				continue;
			}

			// Two-block skip only when there is no grip at the intermediate level (a non-climbable block).
			if (dy == 2 && hasHangableBetween(level, pos, dy)) {
				continue;
			}

			if (!hasClearance(level, pos, pos.getY() + 1, target.getY() + 1)) {
				continue;
			}

			consider(
				level,
				target,
				true,
				dy,
				current,
				goal,
				open,
				best,
				closed,
				minX,
				maxX,
				minY,
				maxY,
				minZ,
				maxZ
			);
		}

		BlockPos below = pos.below();

		if (GoatClimb.isHangable(level, below)) {
			consider(
				level,
				below,
				true,
				1.0F,
				current,
				goal,
				open,
				best,
				closed,
				minX,
				maxX,
				minY,
				maxY,
				minZ,
				maxZ
			);
		}

		// Vault from the wall onto a solid top or ledge. The launch has a tag wall, so landing on a block outside
		// the tag (calcite, diorite, salt) is allowed as long as it is a normal solid support.
		int maxJump = JustGoatThingsConfig.climbMaxJumpBlocks();

		for (Direction direction : HORIZONTAL) {
			for (int dy = 0; dy <= maxJump; dy++) {
				BlockPos target = pos.relative(direction).above(dy);

				if (!hasClearance(level, pos, pos.getY() + 1, target.getY() + 1)) {
					continue;
				}

				consider(
					level,
					target,
					false,
					2.0F + dy * 2.0F,
					current,
					goal,
					open,
					best,
					closed,
					minX,
					maxX,
					minY,
					maxY,
					minZ,
					maxZ
				);
			}
		}
	}

	private static void consider(
		ServerLevel level,
		BlockPos pos,
		boolean hang,
		float cost,
		SearchNode current,
		BlockPos goal,
		PriorityQueue<SearchNode> open,
		Map<Key, SearchNode> best,
		Set<Key> closed,
		int minX,
		int maxX,
		int minY,
		int maxY,
		int minZ,
		int maxZ
	) {
		if (pos.getX() < minX || pos.getX() > maxX || pos.getY() < minY || pos.getY() > maxY
			|| pos.getZ() < minZ || pos.getZ() > maxZ) {
			return;
		}

		if (!level.isLoaded(pos)) {
			return;
		}

		if (hang ? !GoatClimb.isHangable(level, pos) : !GoatClimb.isStandable(level, pos)) {
			return;
		}

		Key key = new Key(pos, hang);

		if (closed.contains(key)) {
			return;
		}

		float nextG = current.g + cost;
		SearchNode known = best.get(key);

		if (known != null && known.g <= nextG) {
			return;
		}

		SearchNode node = new SearchNode(key, nextG, heuristic(pos, goal), current);
		best.put(key, node);
		open.add(node);
	}

	private static boolean canClimbJump(ServerLevel level, BlockPos from, BlockPos to) {
		if (GoatClimb.hasTagWall(level, from)) {
			return true;
		}

		// Staircase-like chains: the support the goat jumps from and the support it lands on both belong to the tag,
		// while the intermediate block may be outside it. A wall of non-tag blocks has neither condition.
		return GoatClimb.supportIsClimbable(level, from) && GoatClimb.supportIsClimbable(level, to);
	}

	private static boolean hasHangableBetween(ServerLevel level, BlockPos pos, int dy) {
		for (int i = 1; i < dy; i++) {
			if (GoatClimb.isHangable(level, pos.above(i))) {
				return true;
			}
		}

		return false;
	}

	private static boolean hasClearance(ServerLevel level, BlockPos pos, int fromY, int toYInclusive) {
		for (int y = fromY; y <= toYInclusive; y++) {
			if (!GoatClimb.isPassable(level, new BlockPos(pos.getX(), y, pos.getZ()))) {
				return false;
			}
		}

		return true;
	}

	private static float heuristic(BlockPos from, BlockPos to) {
		double dx = from.getX() - to.getX();
		double dy = from.getY() - to.getY();
		double dz = from.getZ() - to.getZ();
		return (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	private static List<Step> reconstruct(SearchNode end) {
		List<Step> steps = new ArrayList<>();

		for (SearchNode node = end; node != null; node = node.parent) {
			steps.add(new Step(node.key.pos, node.key.hang ? StepType.HANG : StepType.STAND));
		}

		Collections.reverse(steps);
		return steps;
	}

	private record Key(BlockPos pos, boolean hang) {
	}

	private static final class SearchNode {
		private final Key key;
		private final float g;
		private final float f;
		private final @Nullable SearchNode parent;

		private SearchNode(Key key, float g, float h, @Nullable SearchNode parent) {
			this.key = key;
			this.g = g;
			this.f = g + h;
			this.parent = parent;
		}
	}
}
