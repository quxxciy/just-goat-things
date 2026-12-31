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
	 * siblings inside {@code body}. Matching the last path segment by its base name covers both.
	 */
	private static final class LiveHornPoses {
		private PoseStack.Pose left;
		private PoseStack.Pose right;

		private static LiveHornPoses capture(ModelPart root, PoseStack poseStack) {
			LiveHornPoses poses = new LiveHornPoses();
			root.visit(poseStack, (pose, name, cubeIndex, cube) -> {
				String partName = name.substring(name.lastIndexOf('/') + 1);
				if (poses.left == null && partName.startsWith("left_horn")) {
					poses.left = pose.copy();
				} else if (poses.right == null && partName.startsWith("right_horn")) {
					poses.right = pose.copy();
				}
			});
			return poses;
		}
	}
}
