package com.justgoatthings.boots.client;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.boots.client.GoatFurBootsCuffModel.Bounds;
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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renders the dipped-boot cuffs over a goat. The preferred path captures the animated world pose and real cube bounds
 * of the live legs from the renderer's current model, so the cuffs follow vanilla, EMF/Fresh Animations and other
 * resource packs. The cuff geometry is built from those bounds and cached by them. When no live legs are found, the
 * old self-contained cuff model is used as a fallback.
 */
public final class GoatFurBootsLayer extends RenderLayer<GoatRenderState, GoatModel> {
	private static final Identifier CUFF_TEXTURE = JustGoatThings.id(
		"textures/entity/goat/goat_fur_boots_cuffs.png"
	);
	private static final int MAX_LEGS = 4;
	private static final Map<Bounds, GoatFurBootsCuffModel> LIVE_MODELS = new ConcurrentHashMap<>();
	private final GoatFurBootsModel fallbackModel;

	public GoatFurBootsLayer(RenderLayerParent<GoatRenderState, GoatModel> renderer) {
		super(renderer);
		this.fallbackModel = new GoatFurBootsModel(GoatFurBootsModel.createBodyLayer().bakeRoot());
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
		if (state.isBaby || !((GoatBootsRenderState)state).jgt$hasGoatBoots()) {
			return;
		}

		LiveLegPoses live = LiveLegPoses.capture(this.getParentModel().root(), poseStack);

		if (!live.legs.isEmpty()) {
			for (CapturedLeg leg : live.legs) {
				submitLive(
					submitNodeCollector,
					lightCoords,
					state,
					liveModel(leg.bounds()),
					leg.pose()
				);
			}

			return;
		}

		// The live model did not expose recognizable leg cubes. Keep the old self-contained cuffs rather than making
		// the boots disappear.
		submitNodeCollector.order(1).submitModel(
			this.fallbackModel,
			state,
			poseStack,
			RenderTypes.entityCutout(CUFF_TEXTURE),
			lightCoords,
			LivingEntityRenderer.getOverlayCoords(state, 0.0F),
			-1,
			null,
			state.outlineColor,
			null
		);
	}

	private static GoatFurBootsCuffModel liveModel(Bounds bounds) {
		return LIVE_MODELS.computeIfAbsent(
			bounds,
			value -> new GoatFurBootsCuffModel(
				GoatFurBootsCuffModel.createBodyLayer(value).bakeRoot()
			)
		);
	}

	private static void submitLive(
		SubmitNodeCollector submitNodeCollector,
		int lightCoords,
		GoatRenderState state,
		GoatFurBootsCuffModel model,
		PoseStack.Pose legPose
	) {
		PoseStack overlayPose = new PoseStack();
		overlayPose.last().set(legPose);
		submitNodeCollector.order(1).submitModel(
			model,
			state,
			overlayPose,
			RenderTypes.entityCutout(CUFF_TEXTURE),
			lightCoords,
			LivingEntityRenderer.getOverlayCoords(state, 0.0F),
			-1,
			null,
			state.outlineColor,
			null
		);
	}

	/**
	 * Walks the live model and snapshots the accumulated pose and cube bounds of up to four leg cubes. Vanilla legs
	 * are the four {@code left_hind_leg}/{@code right_hind_leg}/{@code left_front_leg}/{@code right_front_leg} parts;
	 * Fresh Animations uses {@code leg1}..{@code leg4} with the real cube under {@code legN_2}, and EMF prefixes
	 * imported part names with {@code EMF_}.
	 */
	private static final class LiveLegPoses {
		private final List<CapturedLeg> legs = new ArrayList<>(MAX_LEGS);
		private final Set<String> seenParts = new HashSet<>();

		private static LiveLegPoses capture(ModelPart root, PoseStack poseStack) {
			LiveLegPoses poses = new LiveLegPoses();
			root.visit(poseStack, (pose, name, cubeIndex, cube) -> {
				if (poses.legs.size() >= MAX_LEGS) {
					return;
				}

				String last = lastSegment(name);
				String normalized = stripEmfPrefix(last);

				if (!isLegSegment(normalized)) {
					return;
				}

				if (!poses.seenParts.add(name)) {
					return;
				}

				poses.legs.add(new CapturedLeg(pose.copy(), boundsOf(cube)));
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

		private static boolean isLegSegment(String segment) {
			return segment.startsWith("left_hind_leg")
				|| segment.startsWith("right_hind_leg")
				|| segment.startsWith("left_front_leg")
				|| segment.startsWith("right_front_leg")
				|| (segment.length() > 3
					&& segment.startsWith("leg")
					&& Character.isDigit(segment.charAt(3)));
		}
	}

	private record CapturedLeg(PoseStack.Pose pose, Bounds bounds) {
	}
}
