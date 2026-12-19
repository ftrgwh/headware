package com.headware.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.headware.network.RemoteModels;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.entity.Entity;

public final class EarRenderLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final int[][] DIRECTIONS = {
            {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1},
    };
    private static final int[][][] CORNERS = {
            {{1, 0, 0}, {1, 1, 0}, {1, 1, 1}, {1, 0, 1}},
            {{0, 0, 1}, {0, 1, 1}, {0, 1, 0}, {0, 0, 0}},
            {{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}},
            {{0, 0, 0}, {1, 0, 0}, {1, 0, 1}, {0, 0, 1}},
            {{1, 0, 1}, {1, 1, 1}, {0, 1, 1}, {0, 0, 1}},
            {{0, 0, 0}, {0, 1, 0}, {1, 1, 0}, {1, 0, 0}},
    };
    private static final float[] SHADE = {0.78F, 0.78F, 0.5F, 1.0F, 0.9F, 0.72F};
    private static final RenderType RENDER_TYPE = HeadwareRenderTypes.get();
    private final EarConfig config;

    public EarRenderLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent,
            EarConfig config) {
        super(parent);
        this.config = config;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
            AvatarRenderState state, float yRot, float xRot) {
        if (!config.enabled() || state.isInvisible) {
            return;
        }
        double distance = config.distance();
        if (state.distanceToCameraSq > distance * distance) {
            return;
        }
        if (config.selfOnly()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || state.id != minecraft.player.getId()) {
                return;
            }
        }
        EarModel model = modelFor(state);
        if (model == null) {
            return;
        }
        poseStack.pushPose();
        getParentModel().head.translateAndRotate(poseStack);
        collector.submitCustomGeometry(poseStack, RENDER_TYPE,
                (pose, consumer) -> draw(model, pose, consumer));
        poseStack.popPose();
    }

    private static EarModel modelFor(AvatarRenderState state) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            Entity entity = level.getEntity(state.id);
            if (entity != null) {
                EarModel shared = RemoteModels.get(entity.getUUID());
                if (shared != null) {
                    return shared;
                }
            }
        }
        return EarState.model();
    }

    private static void draw(EarModel model, PoseStack.Pose pose, VertexConsumer consumer) {
        Map<Long, Integer> voxels = model.voxels();
        int[] palette = model.palette();
        float unit = model.unit();
        for (Map.Entry<Long, Integer> entry : voxels.entrySet()) {
            long key = entry.getKey();
            int x = (int) (key >> 32 & 0xFFFF) - 32768;
            int y = (int) (key >> 16 & 0xFFFF) - 32768;
            int z = (int) (key & 0xFFFF) - 32768;
            int color = palette[entry.getValue()];
            for (int direction = 0; direction < DIRECTIONS.length; direction++) {
                int[] offset = DIRECTIONS[direction];
                if (voxels.containsKey(EarModel.pack(x + offset[0], y + offset[1], z + offset[2]))) {
                    continue;
                }
                float red = (color >> 16 & 255) / 255.0F * SHADE[direction];
                float green = (color >> 8 & 255) / 255.0F * SHADE[direction];
                float blue = (color & 255) / 255.0F * SHADE[direction];
                for (int[] corner : CORNERS[direction]) {
                    consumer.addVertex(pose, (x + corner[0]) * unit, (y + corner[1]) * unit,
                            (z + corner[2]) * unit).setColor(red, green, blue, 1.0F);
                }
            }
        }
    }
}
