package com.justgoatthings.horn.client;

import com.justgoatthings.JustGoatThings;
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

/**
 * Semi-transparent green caps rendered over each present horn.
 *
 * <p>The preferred path captures the animated world poses of the live {@code left_horn}/{@code right_horn} parts
 * from the renderer's current model and renders the cap geometry with those poses. The current model is the vanilla
 * model or the model substituted by EMF/resource packs, so the caps follow Fresh Animations and other CEM animations
 * without adding any EMF dependency. When those part names or cubes are absent (for example a heavily custom model),
 * the old self-contained fallback layer is used.</p>
 */
public final class GoatHornCapsLayer extends RenderLayer<GoatRenderState, GoatModel> {
	private static final Identifier CAPS_TEXTURE = JustGoatThings.id(
		"textures/entity/goat/goat_horn_caps.png"
	);
	private final GoatHornCapsModel fallbackModel;
	private final GoatHornCapsHornModel leftHornModel;
	private final GoatHornCapsHornModel rightHornModel;

	public GoatHornCapsLayer(RenderLayerParent<GoatRenderState, GoatModel> renderer) {
		super(renderer);
		this.fallbackModel = new GoatHornCapsModel(GoatHornCapsModel.createBodyLayer().bakeRoot());
		this.leftHornModel = new GoatHornCapsHornModel(
			GoatHornCapsHornModel.createBodyLayer(true).bakeRoot()
		);
		this.rightHornModel = new GoatHornCapsHornModel(
			GoatHornCapsHornModel.createBodyLayer(false).bakeRoot()
		);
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
				submitLive(submitNodeCollector, lightCoords, state, this.leftHornModel, live.left);
			}

			if (rightLive) {
				submitLive(submitNodeCollector, lightCoords, state, this.rightHornModel, live.right);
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
			state.outlineColor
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
			state.outlineColor
		);
	}

	/**
	 * Walks the live model and snapshots the accumulated pose at each horn cube. Vanilla uses {@code left_horn} and
	 * {@code right_horn}; Fresh Animations keeps the actual horn geometry in {@code left_horn2}/{@code right_horn2}
	 * under a {@code body/EMF_body/EMF_head2} path, and EMF prefixes every imported part name with {@code EMF_}.
	 * Stripping that prefix before matching the last path segment covers both vanilla and EMF names.
	 */
	private static final class LiveHornPoses {
		private PoseStack.Pose left;
		private PoseStack.Pose right;

		private static LiveHornPoses capture(ModelPart root, PoseStack poseStack) {
			LiveHornPoses poses = new LiveHornPoses();
			root.visit(poseStack, (pose, name, cubeIndex, cube) -> {
				String last = lastSegment(name);
				if (poses.left == null && isHornSegment(last, true)) {
					poses.left = pose.copy();
				} else if (poses.right == null && isHornSegment(last, false)) {
					poses.right = pose.copy();
				}
			});
			return poses;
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
}
