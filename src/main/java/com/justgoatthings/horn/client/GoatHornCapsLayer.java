package com.justgoatthings.horn.client;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.horn.client.GoatHornCapsHornModel.Bounds;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.animal.goat.GoatModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.GoatRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Semi-transparent green caps rendered over each present horn.
 *
 * <p>The preferred path captures the animated world pose and real cube bounds of the live {@code left_horn}/
 * {@code right_horn} parts from the renderer's current model. The cap geometry is built from those bounds, so it wraps
 * the actual horn geometry of vanilla, EMF/Fresh Animations and other resource packs. The current model is the vanilla
 * model or the substituted one, so this works without adding any EMF dependency. When the expected part names or cubes
 * are absent, the old self-contained fallback layer is used.</p>
 */
public final class GoatHornCapsLayer extends RenderLayer<GoatRenderState, GoatModel> {
	private static final Identifier CAPS_TEXTURE = JustGoatThings.id(
		"textures/entity/goat/goat_horn_caps.png"
	);
	/**
	 * Horn geometry is static for a given resource pack, so the baked cap model is reused by cube bounds. A resource
	 * reload that changes the horn size produces new bounds and therefore a new cache entry; the old model is not
	 * rebuilt on subsequent frames.
	 */
	private static final Map<Bounds, GoatHornCapsHornModel> LIVE_MODELS = new ConcurrentHashMap<>();
	private final GoatHornCapsModel fallbackModel;

	public GoatHornCapsLayer(RenderLayerParent<GoatRenderState, GoatModel> renderer) {
		super(renderer);
		this.fallbackModel = new GoatHornCapsModel(GoatHornCapsModel.createBodyLayer().bakeRoot());
	}

	@Override
	public void submit(
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		GoatRenderState state,
		float yRot,
		float xRot
	) {
		if (state.isBaby
			|| !((GoatHornCapsRenderState)state).jgt$hasHornCaps()
			|| (!state.hasLeftHorn && !state.hasRightHorn)) {
			return;
		}

		LiveHornPoses live = LiveHornPoses.capture(this.getParentModel().root(), poseStack);
		boolean leftLive = state.hasLeftHorn && live.left != null;
		boolean rightLive = state.hasRightHorn && live.right != null;

		if (leftLive || rightLive) {
			if (leftLive) {
				submitLive(
					submitNodeCollector,
					lightCoords,
					state,
					liveModel(live.left.bounds()),
					live.left.pose()
				);
			}

			if (rightLive) {
				submitLive(
					submitNodeCollector,
					lightCoords,
					state,
					liveModel(live.right.bounds()),
					live.right.pose()
				);
			}

			return;
		}

		// The live model did not expose the expected horn parts/cubes. Keep the old self-contained rendering rather
		// than making the caps disappear.
		submitNodeCollector.order(1).submitModel(
			this.fallbackModel,
			state,
			poseStack,
			RenderTypes.entityTranslucent(CAPS_TEXTURE),
			lightCoords,
			LivingEntityRenderer.getOverlayCoords(state, 0.0F),
			-1,
			null,
			state.outlineColor,
			null
		);
	}

	private static GoatHornCapsHornModel liveModel(Bounds bounds) {
		return LIVE_MODELS.computeIfAbsent(
			bounds,
			value -> new GoatHornCapsHornModel(
				GoatHornCapsHornModel.createBodyLayer(value).bakeRoot()
			)
		);
	}

	private static void submitLive(
		SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		GoatRenderState state,
		GoatHornCapsHornModel model,
		PoseStack.Pose hornPose
	) {
		PoseStack overlayPose = new PoseStack();
		overlayPose.last().set(hornPose);
		submitNodeCollector.order(1).submitModel(
			model,
			state,
			overlayPose,
			RenderTypes.entityTranslucent(CAPS_TEXTURE),
			lightCoords,
			LivingEntityRenderer.getOverlayCoords(state, 0.0F),
			-1,
			null,
			state.outlineColor,
			null
		);
	}

	/**
	 * Walks the live model and snapshots the accumulated pose and cube bounds at each horn cube. Vanilla uses
	 * {@code left_horn}/{@code right_horn}; Fresh Animations keeps the actual geometry in
	 * {@code left_horn2}/{@code right_horn2} under a {@code body/EMF_body/EMF_head2} path, and EMF prefixes imported
	 * part names with {@code EMF_}. Stripping that prefix before matching the last path segment covers both.
	 */
	private static final class LiveHornPoses {
		private CapturedHorn left;
		private CapturedHorn right;

		private static LiveHornPoses capture(ModelPart root, PoseStack poseStack) {
			LiveHornPoses poses = new LiveHornPoses();
			root.visit(poseStack, (pose, name, cubeIndex, cube) -> {
				String last = lastSegment(name);
				if (poses.left == null && isHornSegment(last, true)) {
					poses.left = new CapturedHorn(pose.copy(), boundsOf(cube));
				} else if (poses.right == null && isHornSegment(last, false)) {
					poses.right = new CapturedHorn(pose.copy(), boundsOf(cube));
				}
			});
			return poses;
		}

		private static Bounds boundsOf(ModelPart.Cube cube) {
			return new Bounds(cube.minX, cube.minY, cube.minZ, cube.maxX, cube.maxY, cube.maxZ);
		}

		private static String lastSegment(String path) {
			int idx = path.lastIndexOf('/');
			return idx >= 0 ? path.substring(idx + 1) : path;
		}

		private static String stripEmfPrefix(String segment) {
			return segment.startsWith("EMF_") ? segment.substring(4) : segment;
		}

		private static boolean isHornSegment(String segment, boolean left) {
			String base = left ? "left_horn" : "right_horn";
			String normalized = stripEmfPrefix(segment);
			return normalized.equals(base) || normalized.startsWith(base);
		}
	}

	private record CapturedHorn(PoseStack.Pose pose, Bounds bounds) {
	}
}
