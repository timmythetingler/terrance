package com.terrance.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.terrance.mod.Terrance;
import com.terrance.mod.TerranceMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class TerranceModel extends EntityModel<Terrance> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(TerranceMod.ID, "terrance"), "main");

    private final ModelPart root, head, leftLeg, rightLeg;

    public TerranceModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.5F, -12F, -5F, 15, 12, 10), PartPose.offset(0, -5, 0));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-9F, 0F, -5F, 18, 17, 10), PartPose.offset(0, -5, 0));
        // skinny legs with big feet pointing outwards, like the drawing
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-2F, 0F, -2F, 4, 12, 4)
                .texOffs(64, 24).addBox(-6F, 9F, -2.5F, 8, 3, 5), PartPose.offset(-5, 12, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(64, 0).mirror().addBox(-2F, 0F, -2F, 4, 12, 4)
                .texOffs(64, 24).addBox(-2F, 9F, -2.5F, 8, 3, 5), PartPose.offset(5, 12, 0));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(Terrance entity, float limbSwing, float limbSwingAmount, float age,
                          float headYaw, float headPitch) {
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        rightLeg.xRot = Mth.cos(limbSwing * 0.5F) * limbSwingAmount;
        leftLeg.xRot = Mth.cos(limbSwing * 0.5F + Mth.PI) * limbSwingAmount;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                               float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
