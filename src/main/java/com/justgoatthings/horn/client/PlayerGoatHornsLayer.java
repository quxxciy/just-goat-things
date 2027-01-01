package com.justgoatthings.horn.client;

import com.justgoatthings.JustGoatThings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Draws the player's decorative goat horns as a separate mesh on the live head.
 *
 * <p>The layer walks the renderer's current {@link PlayerModel} instead of assuming vanilla coordinates. Fresh
 * Animations' Player Extension replaces the model through EMF and exposes the real head as {@code EMF_head}, so the
 * prefix is stripped before matching the part name. The captured pose already includes EMF's animations and all
 * ancestor transforms; only the head cube bounds are used to move the standalone horn mesh from the canonical
 * vanilla head space to the live part. No EMF class or dependency is used.</p>
 */
public final class PlayerGoatHornsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final Identifier TEXTURE = JustGoatThings.id("textures/entity/goat_horns.png");
	private final PlayerGoatHornsModel model;

	public PlayerGoatHornsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
		this.model = new PlayerGoatHornsModel(PlayerGoatHornsModel.createBodyLayer().bakeRoot());
	}

	@Override
	public void submit(
		PoseStack poseStack,
		SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		AvatarRenderState state,
		float yRot,
		float xRot
	) {
		if (!((PlayerGoatHornsRenderState)(Object)state).jgt$wearingGoatHorns()) {
			return;
		}

		HeadCapture head = HeadCapture.find(this.getParentModel().root(), poseStack);

		if (head == null) {
			return;
		}

		PoseStack hornsPose = new PoseStack();
		hornsPose.last().set(head.pose());
		// The model was built around the canonical vanilla head cube (-4,-8,-4)..(4,0,4). EMF parts can shift that
		// cube (the FA player model keeps it at -32..-24 and adds +24 through EMF_head), so move the mesh to the
		// cube's actual local position. Cube bounds are in model pixels while PoseStack.translate expects blocks:
		// the /16 is what was missing before and made the horns fly ~24 blocks away with FA Player Extension.
		hornsPose.translate(
			(head.minX() + 4.0F) / 16.0F,
			(head.minY() + 8.0F) / 16.0F,
			(head.minZ() + 4.0F) / 16.0F
		);

		submitNodeCollector.order(1).submitModel(
			this.model,
			state,
			hornsPose,
			RenderTypes.entityCutout(TEXTURE),
			lightCoords,
			LivingEntityRenderer.getOverlayCoords(state, 0.0F),
			-1,
			null,
			state.outlineColor,
			null
		);
	}

	private record HeadCapture(PoseStack.Pose pose, float minX, float minY, float minZ) {
		private static @Nullable HeadCapture find(ModelPart root, PoseStack poseStack) {
			HeadCapture[] best = new HeadCapture[1];
			double[] bestScore = {-1.0};
			root.visit(poseStack, (pose, name, cubeIndex, cube) -> {
				if (!stripEmfPrefix(lastSegment(name)).equals("head")) {
					return;
				}

				double volume = (double)(cube.maxX - cube.minX)
					* (double)(cube.maxY - cube.minY)
					* (double)(cube.maxZ - cube.minZ);
				// Prefer the vanilla 8x8x8 head cube over face/overlay cubes that EMF, 3D Skin Layers or a resource
				// pack may add under the same part name. Fall back to the largest head-named cube if sizes differ.
				double score = Math.abs(volume - 512.0) < 1.0e-3 ? Double.MAX_VALUE : volume;

				if (score > bestScore[0]) {
					bestScore[0] = score;
					best[0] = new HeadCapture(pose.copy(), cube.minX, cube.minY, cube.minZ);
				}
			});
			return best[0];
		}

		private static String lastSegment(String path) {
			int index = path.lastIndexOf('/');
			return index >= 0 ? path.substring(index + 1) : path;
		}

		private static String stripEmfPrefix(String segment) {
			return segment.startsWith("EMF_") ? segment.substring(4) : segment;
		}
	}
}
