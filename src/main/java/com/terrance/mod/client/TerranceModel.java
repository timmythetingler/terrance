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

/** Generated cube layout; texture offsets match terrance.png. */
public class TerranceModel extends EntityModel<Terrance> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(TerranceMod.ID, "terrance"), "main");

    private final ModelPart whole, head, body, leftLeg, rightLeg, orbit;

    public TerranceModel(ModelPart root) {
        this.whole = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
        this.orbit = root.getChild("orbit");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-7.5F, -12.0F, -5.0F, 15.0F, 12.0F, 10.0F)
                .texOffs(8, 37).addBox(-5.0F, -10.0F, -6.0F, 5.0F, 5.0F, 1.0F)
                .texOffs(44, 37).addBox(2.0F, -9.0F, -6.0F, 5.0F, 3.0F, 1.0F)
                .texOffs(56, 37).addBox(-6.0F, -11.5F, -6.5F, 7.0F, 2.0F, 2.0F)
                .texOffs(74, 37).addBox(1.5F, -10.5F, -6.5F, 6.0F, 2.0F, 2.0F)
                .texOffs(114, 27).addBox(-8.5F, -8.0F, -1.0F, 1.0F, 4.0F, 3.0F)
                .texOffs(114, 27).addBox(7.5F, -8.0F, -1.0F, 1.0F, 4.0F, 3.0F),
                PartPose.offset(0.0F, -5.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, 0.0F, -5.0F, 18.0F, 17.0F, 10.0F)
                .texOffs(20, 37).addBox(-8.0F, 2.0F, -6.0F, 7.0F, 5.0F, 1.0F)
                .texOffs(20, 37).addBox(1.0F, 2.0F, -6.0F, 7.0F, 5.0F, 1.0F)
                .texOffs(34, 27).addBox(-6.0F, 9.0F, -6.0F, 12.0F, 7.0F, 1.0F)
                .texOffs(0, 27).addBox(-11.0F, 0.0F, -3.0F, 3.0F, 4.0F, 6.0F)
                .texOffs(0, 27).addBox(8.0F, 0.0F, -3.0F, 3.0F, 4.0F, 6.0F),
                PartPose.offset(0.0F, -5.0F, 0.0F));
        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(106, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F)
                .texOffs(60, 27).addBox(-2.5F, 4.0F, -2.5F, 5.0F, 3.0F, 5.0F)
                .texOffs(80, 27).addBox(-6.0F, 9.0F, -2.5F, 8.0F, 3.0F, 5.0F)
                .texOffs(90, 37).addBox(-5.5F, 10.0F, -3.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(90, 37).addBox(-4.0F, 10.0F, -3.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(90, 37).addBox(-2.5F, 10.0F, -3.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(-5.0F, 12.0F, 0.0F));
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(106, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F)
                .texOffs(60, 27).addBox(-2.5F, 4.0F, -2.5F, 5.0F, 3.0F, 5.0F)
                .texOffs(80, 27).addBox(-2.0F, 9.0F, -2.5F, 8.0F, 3.0F, 5.0F)
                .texOffs(90, 37).addBox(1.5F, 10.0F, -3.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(90, 37).addBox(3.0F, 10.0F, -3.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(90, 37).addBox(4.5F, 10.0F, -3.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(5.0F, 12.0F, 0.0F));
        PartDefinition orbit = root.addOrReplaceChild("orbit", CubeListBuilder.create()
                .texOffs(0, 37).addBox(16.0F, -3.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(0, 37).addBox(-18.0F, -3.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(0, 37).addBox(-1.0F, -3.0F, 16.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(0, 37).addBox(-1.0F, -3.0F, -18.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offset(0.0F, 2.0F, 0.0F));
        PartDefinition crown0 = head.addOrReplaceChild("crown0", CubeListBuilder.create()
                .texOffs(0, 37).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(-5.0F, -11.5F, 1.0F, -0.2F, 0.0F, -0.45F));
        PartDefinition crown1 = head.addOrReplaceChild("crown1", CubeListBuilder.create()
                .texOffs(26, 27).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -11.5F, 1.0F, -0.2F, 0.0F, 0.05F));
        PartDefinition crown2 = head.addOrReplaceChild("crown2", CubeListBuilder.create()
                .texOffs(0, 37).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(5.0F, -11.5F, 1.0F, -0.2F, 0.0F, 0.45F));
        PartDefinition back0 = body.addOrReplaceChild("back0", CubeListBuilder.create()
                .texOffs(106, 27).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                PartPose.offsetAndRotation(-5.0F, 3.0F, 4.5F, -1.1F, 0.0F, -0.3F));
        PartDefinition back1 = body.addOrReplaceChild("back1", CubeListBuilder.create()
                .texOffs(106, 27).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                PartPose.offsetAndRotation(5.0F, 3.0F, 4.5F, -1.1F, 0.0F, 0.3F));
        PartDefinition back2 = body.addOrReplaceChild("back2", CubeListBuilder.create()
                .texOffs(18, 27).addBox(-1.0F, -8.0F, -1.0F, 2.0F, 8.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 7.0F, 4.5F, -1.1F, 0.0F, 0.0F));
        PartDefinition back3 = body.addOrReplaceChild("back3", CubeListBuilder.create()
                .texOffs(36, 37).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(-4.0F, 12.0F, 4.5F, -1.1F, 0.0F, -0.24F));
        PartDefinition back4 = body.addOrReplaceChild("back4", CubeListBuilder.create()
                .texOffs(36, 37).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(4.0F, 12.0F, 4.5F, -1.1F, 0.0F, 0.24F));
        PartDefinition shoulderR = body.addOrReplaceChild("shoulderR", CubeListBuilder.create()
                .texOffs(0, 37).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(-10.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6F));
        PartDefinition shoulderL = body.addOrReplaceChild("shoulderL", CubeListBuilder.create()
                .texOffs(0, 37).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(10.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(Terrance entity, float limbSwing, float limbSwingAmount, float age,
                          float headYaw, float headPitch) {
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.zRot = Mth.sin(age * 0.05F) * 0.06F;
        rightLeg.xRot = Mth.cos(limbSwing * 0.5F) * limbSwingAmount;
        leftLeg.xRot = Mth.cos(limbSwing * 0.5F + Mth.PI) * limbSwingAmount;
        float breathe = Mth.sin(age * 0.08F) * 0.35F;
        body.y = -5F + breathe;
        head.y = -5F + breathe * 1.6F;
        body.xRot = 0;
        int attack = entity.getAttack();
        if (attack == Terrance.BELLY) body.xRot = -0.15F;          // leans back
        if (attack == Terrance.SLAM) body.xRot = 0.25F;
        if (attack == Terrance.GRAVITY) head.xRot = -0.5F;         // looks to the sky
        orbit.yRot = age * (attack == 0 ? 0.05F : 0.3F);
        orbit.y = 2F + Mth.sin(age * 0.1F) * 2F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                               float r, float g, float b, float a) {
        whole.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
