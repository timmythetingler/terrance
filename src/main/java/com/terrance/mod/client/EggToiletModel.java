package com.terrance.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.terrance.mod.EggToilet;
import com.terrance.mod.TerranceMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class EggToiletModel extends EntityModel<EggToilet> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(TerranceMod.ID, "egg_toilet"), "main");
    private final ModelPart body;

    public EggToiletModel(ModelPart root) {
        this.body = root.getChild("body");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8F, 21F, -8F, 16F, 3F, 15F)
                .texOffs(0, 18).addBox(-9F, 16F, -9F, 18F, 5F, 17F)
                .texOffs(0, 40).addBox(-10F, 11F, -10F, 20F, 5F, 19F)
                .texOffs(78, 40).addBox(-5F, 4F, -7F, 11F, 7F, 10F)
                .texOffs(0, 64).addBox(-4F, 1F, -6F, 9F, 3F, 8F)
                .texOffs(34, 64).addBox(-3F, 0F, -5F, 7F, 1F, 6F)
                .texOffs(60, 64).addBox(-9F, 0F, 3F, 18F, 11F, 6F)
                .texOffs(0, 81).addBox(-8F, -3F, 2F, 16F, 3F, 7F)
                .texOffs(46, 81).addBox(-9F, 2F, -1F, 3F, 9F, 4F)
                .texOffs(60, 81).addBox(6F, 2F, -1F, 3F, 9F, 4F)
                .texOffs(74, 81).addBox(-12F, 1F, 4F, 3F, 1F, 2F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(EggToilet egg, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        body.y = Mth.sin(age * 0.15F) * 1.2F;                                   // floating bob
        boolean ramming = egg.getState() == EggToilet.RAM;
        body.zRot = ramming ? Mth.sin(age * 1.5F) * 0.1F : Mth.sin(age * 0.07F) * 0.05F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                               float r, float g, float b, float a) {
        body.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
