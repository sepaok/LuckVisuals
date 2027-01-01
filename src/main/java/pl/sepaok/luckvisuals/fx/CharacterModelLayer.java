package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Custom local-player geometry; remote players and GhostPlayer are untouched. */
public final class CharacterModelLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private CharacterModelLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }
    @SuppressWarnings("unchecked")
    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?>)
                helper.register(new CharacterModelLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) renderer));
        });
    }
    @Override public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible || !SkinFx.local(state)) return;
        NeonLayer.ensureWhite();
        PlayerModel m = getParentModel();
        switch (PlayerModel3D.selected()) {
            case 1 -> sweetie(pose,nodes,m);
            case 2 -> sponge(pose,nodes,m);
            case 3 -> luffy(pose,nodes,m);
            case 4 -> sahur(pose,nodes,m);
            default -> { }
        }
    }
    private static void sweetie(PoseStack p,SubmitNodeCollector n,PlayerModel m) {
        part(p,n,m.body,-4,-12,-2,4,0,2,0xFFE9A7C8);
        part(p,n,m.body,-3,-10,-2,3,-2,-2.1f,0xFFFFE6EF);
        part(p,n,m.body,3,-5,2,5,-1,5,0xFFE9A7C8);
        part(p,n,m.head,-4,-8,-4,4,0,4,0xFFFFD8E6);
        part(p,n,m.head,-4.5f,-11,-1,-2,-6.5f,2.2f,0xFFE9A7C8);
        part(p,n,m.head,2,-11,-1,4.5f,-6.5f,2.2f,0xFFE9A7C8);
        part(p,n,m.head,-4,-8,-4,4,-6,-3.9f,0xFF6D3E55);
        part(p,n,m.head,-2.5f,-4.8f,-4.4f,-1.2f,-3.3f,-4.05f,0xFF382638);
        part(p,n,m.head,1.2f,-4.8f,-4.4f,2.5f,-3.3f,-4.05f,0xFF382638);
        arms(p,n,m,0xFFFFD8E6); legs(p,n,m,0xFFB65D91);
    }
    private static void sponge(PoseStack p,SubmitNodeCollector n,PlayerModel m) {
        part(p,n,m.body,-4.7f,-12,-2.5f,4.7f,0,2.5f,0xFFFFD928);
        part(p,n,m.body,-4.8f,-4.2f,-2.6f,4.8f,0,2.6f,0xFFF7F1E5);
        part(p,n,m.body,-4.8f,-1.5f,-2.7f,4.8f,0.2f,2.7f,0xFF9B5B2C);
        part(p,n,m.head,-4,-8,-4,4,0,4,0xFFFFD928);
        part(p,n,m.head,-2.8f,-5.7f,-4.4f,-0.5f,-3,-4.05f,0xFFFFFFFF);
        part(p,n,m.head,0.5f,-5.7f,-4.4f,2.8f,-3,-4.05f,0xFFFFFFFF);
        part(p,n,m.head,-2,-5,-4.55f,-1,-3.7f,-4.3f,0xFF238BD0);
        part(p,n,m.head,1,-5,-4.55f,2,-3.7f,-4.3f,0xFF238BD0);
        part(p,n,m.head,-0.6f,-4.7f,-4.6f,0.6f,-2.5f,-3.9f,0xFFFFB52E);
        part(p,n,m.head,-1.5f,-1.7f,-4.5f,1.5f,-1.1f,-4.1f,0xFF6B3B20);
        arms(p,n,m,0xFFFFD928); legs(p,n,m,0xFFB66B31);
    }
    private static void luffy(PoseStack p,SubmitNodeCollector n,PlayerModel m) {
        part(p,n,m.body,-4,-12,-2,4,0,2,0xFFB92826);
        part(p,n,m.body,-2,-10,-2.1f,2,-1,-2.2f,0xFFF2C49A);
        part(p,n,m.head,-4,-8,-4,4,0,4,0xFFF2C49A);
        part(p,n,m.head,-4.2f,-8.6f,-4.2f,4.2f,-7.2f,4.2f,0xFFD8A94F);
        part(p,n,m.head,-3.2f,-12.5f,-3.2f,3.2f,-8.2f,3.2f,0xFFD8A94F);
        part(p,n,m.head,-3.3f,-9.2f,-3.3f,3.3f,-8.5f,3.3f,0xFFB72C24);
        part(p,n,m.head,-4,-8,-4,4,-6,-3.8f,0xFF201A19);
        arms(p,n,m,0xFFF2C49A); legs(p,n,m,0xFF2452A2);
    }
    private static void sahur(PoseStack p,SubmitNodeCollector n,PlayerModel m) {
        part(p,n,m.body,-4,-12,-2,4,0,2,0xFF8A512D);
        part(p,n,m.body,-3,-11,-2.1f,3,-1,-2.2f,0xFFB77A42);
        part(p,n,m.head,-4,-8,-4,4,0,4,0xFF9B6037);
        part(p,n,m.head,-2.8f,-5.5f,-4.4f,-1.5f,-4,-4.1f,0xFF17120E);
        part(p,n,m.head,1.5f,-5.5f,-4.4f,2.8f,-4,-4.1f,0xFF17120E);
        part(p,n,m.head,-1.4f,-2.2f,-4.4f,1.4f,-1.6f,-4.1f,0xFF28150D);
        arms(p,n,m,0xFF8A512D);
        part(p,n,m.rightArm,0,5,-1,2,13,1,0xFF6B3B22);
        legs(p,n,m,0xFF704126);
    }
    private static void arms(PoseStack p,SubmitNodeCollector n,PlayerModel m,int c) {
        part(p,n,m.rightArm,-3,-2,-2,1,10,2,c); part(p,n,m.leftArm,-3,-2,-2,1,10,2,c);
    }
    private static void legs(PoseStack p,SubmitNodeCollector n,PlayerModel m,int c) {
        part(p,n,m.rightLeg,-2,0,-2,2,12,2,c); part(p,n,m.leftLeg,-2,0,-2,2,12,2,c);
    }
    private static void part(PoseStack pose,SubmitNodeCollector nodes,ModelPart part,float x1,float y1,float z1,float x2,float y2,float z2,int color) {
        pose.pushPose(); part.translateAndRotate(pose);
        nodes.submitCustomGeometry(pose,RenderTypes.entityTranslucentEmissive(NeonLayer.WHITE),
            (entry,buffer)->cube(entry,buffer,x1/16f,y1/16f,z1/16f,x2/16f,y2/16f,z2/16f,color));
        pose.popPose();
    }
    private static void v(PoseStack.Pose p,VertexConsumer b,float x,float y,float z,int c,float nx,float ny,float nz) {
        b.addVertex(p,x,y,z).setColor(c).setUv(.5f,.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p,nx,ny,nz);
    }
    private static void q(PoseStack.Pose p,VertexConsumer b,float[] a,float[] c,float[] d,float[] e,int col,float nx,float ny,float nz) {
        v(p,b,a[0],a[1],a[2],col,nx,ny,nz); v(p,b,c[0],c[1],c[2],col,nx,ny,nz);
        v(p,b,d[0],d[1],d[2],col,nx,ny,nz); v(p,b,e[0],e[1],e[2],col,nx,ny,nz);
    }
    private static void cube(PoseStack.Pose p,VertexConsumer b,float x1,float y1,float z1,float x2,float y2,float z2,int c) {
        q(p,b,new float[]{x1,y1,z1},new float[]{x1,y2,z1},new float[]{x2,y2,z1},new float[]{x2,y1,z1},c,0,0,-1);
        q(p,b,new float[]{x2,y1,z2},new float[]{x2,y2,z2},new float[]{x1,y2,z2},new float[]{x1,y1,z2},c,0,0,1);
        q(p,b,new float[]{x1,y1,z2},new float[]{x1,y2,z2},new float[]{x1,y2,z1},new float[]{x1,y1,z1},c,-1,0,0);
        q(p,b,new float[]{x2,y1,z1},new float[]{x2,y2,z1},new float[]{x2,y2,z2},new float[]{x2,y1,z2},c,1,0,0);
        q(p,b,new float[]{x1,y1,z2},new float[]{x1,y1,z1},new float[]{x2,y1,z1},new float[]{x2,y1,z2},c,0,-1,0);
        q(p,b,new float[]{x1,y2,z1},new float[]{x1,y2,z2},new float[]{x2,y2,z2},new float[]{x2,y2,z1},c,0,1,0);
    }
}