package dev.anonvisual;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.RotationAxis;

/** CustomSword от третьего лица: рисует модель меча в основной руке игрока. */
public class SwordLayer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    public SwordLayer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        Integer index = CustomSword.chosen(state);
        if (index == null) return;
        boolean left = state.mainArm == Arm.LEFT;
        PlayerEntityModel model = getContextModel();
        matrices.push();
        (left ? model.leftArm : model.rightArm).rotate(matrices);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90f));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f));
        matrices.translate((left ? -1f : 1f) / 16f, 0.125f, -0.625f);
        CustomSword.display(matrices, false, left);
        CustomSword.draw(index, matrices, vertexConsumers, light);
        matrices.pop();
    }
}
