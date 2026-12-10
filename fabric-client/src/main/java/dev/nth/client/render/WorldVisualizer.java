package dev.nth.client.render;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.nth.client.NthClient;
import dev.nth.client.anim.Spring;
import dev.nth.client.module.Module;
import dev.nth.client.module.modules.HitboxModule;
import dev.nth.client.module.modules.HitRangeModule;
import dev.nth.client.module.modules.LookDirModule;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Read-only world visualizers: real bounding boxes, real interaction range, observable look
 *  direction. Depth-tested (never through walls). Never modifies hitboxes, reach or packets. */
public final class WorldVisualizer {
    private static final MinecraftClient MC = MinecraftClient.getInstance();
    private static final Spring REACH = Spring.smooth(0f);
    private static final Map<UUID, Vec3d> LOOK = new HashMap<>();

    public static void init() {
        WorldRenderEvents.AFTER_ENTITIES.register(WorldVisualizer::world);
        HudRenderCallback.EVENT.register(WorldVisualizer::hud);
    }
    private static boolean ok(boolean spOnly) { return !(spOnly && !MC.isInSingleplayer()); }
    private static float r(int c){return ((c>>16)&255)/255f;} private static float g(int c){return ((c>>8)&255)/255f;}
    private static float b(int c){return (c&255)/255f;} private static float a(int c){return ((c>>>24)&255)/255f;}
    private static int lerp(int x,int y,float t){t=Math.max(0,Math.min(1,t));
        int aa=(int)(a(x)*255+(a(y)*255-a(x)*255)*t),rr=(int)(r(x)*255+(r(y)*255-r(x)*255)*t),
        gg=(int)(g(x)*255+(g(y)*255-g(x)*255)*t),bb=(int)(b(x)*255+(b(y)*255-b(x)*255)*t);
        return (aa<<24)|(rr<<16)|(gg<<8)|bb;}

    private static void line(MatrixStack ms, VertexConsumer vc, Vec3d p, Vec3d q, int c, float alpha) {
        Matrix4f m = ms.peek().getPositionMatrix();
        Vec3d n = q.subtract(p); double len=n.length(); if(len<1e-6)return; n=n.multiply(1/len);
        vc.vertex(m,(float)p.x,(float)p.y,(float)p.z).color(r(c),g(c),b(c),alpha).normal(ms.peek(),(float)n.x,(float)n.y,(float)n.z);
        vc.vertex(m,(float)q.x,(float)q.y,(float)q.z).color(r(c),g(c),b(c),alpha).normal(ms.peek(),(float)n.x,(float)n.y,(float)n.z);
    }
    private static void filledBox(MatrixStack ms, VertexConsumer vc, Box bx, int c, float al) {
        Matrix4f m=ms.peek().getPositionMatrix();
        float x1=(float)bx.minX,y1=(float)bx.minY,z1=(float)bx.minZ,x2=(float)bx.maxX,y2=(float)bx.maxY,z2=(float)bx.maxZ;
        float R=r(c),G=g(c),B=b(c);
        vc.vertex(m,x1,y1,z1).color(R,G,B,al);vc.vertex(m,x2,y1,z1).color(R,G,B,al);vc.vertex(m,x2,y1,z2).color(R,G,B,al);vc.vertex(m,x1,y1,z2).color(R,G,B,al);
        vc.vertex(m,x1,y2,z1).color(R,G,B,al);vc.vertex(m,x1,y2,z2).color(R,G,B,al);vc.vertex(m,x2,y2,z2).color(R,G,B,al);vc.vertex(m,x2,y2,z1).color(R,G,B,al);
        vc.vertex(m,x1,y1,z1).color(R,G,B,al);vc.vertex(m,x1,y2,z1).color(R,G,B,al);vc.vertex(m,x2,y2,z1).color(R,G,B,al);vc.vertex(m,x2,y1,z1).color(R,G,B,al);
        vc.vertex(m,x1,y1,z2).color(R,G,B,al);vc.vertex(m,x2,y1,z2).color(R,G,B,al);vc.vertex(m,x2,y2,z2).color(R,G,B,al);vc.vertex(m,x1,y2,z2).color(R,G,B,al);
        vc.vertex(m,x1,y1,z1).color(R,G,B,al);vc.vertex(m,x1,y1,z2).color(R,G,B,al);vc.vertex(m,x1,y2,z2).color(R,G,B,al);vc.vertex(m,x1,y2,z1).color(R,G,B,al);
        vc.vertex(m,x2,y1,z1).color(R,G,B,al);vc.vertex(m,x2,y2,z1).color(R,G,B,al);vc.vertex(m,x2,y2,z2).color(R,G,B,al);vc.vertex(m,x2,y1,z2).color(R,G,B,al);
    }
    private static boolean filter(Entity e, HitboxModule hb) {
        if (hb.playerOnly.get() && !(e instanceof PlayerEntity)) return false;
        String f=hb.filter.get();
        if (f.equals("Players")) return e instanceof PlayerEntity;
        if (f.equals("Hostile")) return e instanceof Monster;
        if (f.equals("Passive")) return e instanceof PassiveEntity;
        return true;
    }
    private static double nearestBoxDist(Vec3d eye, Box bx) {
        double cx=Math.max(bx.minX,Math.min(eye.x,bx.maxX));
        double cy=Math.max(bx.minY,Math.min(eye.y,bx.maxY));
        double cz=Math.max(bx.minZ,Math.min(eye.z,bx.maxZ));
        return eye.distanceTo(new Vec3d(cx,cy,cz));
    }

    private static void world(WorldRenderContext ctx) {
        if (MC.world==null||MC.player==null) return;
        HitboxModule hb=(HitboxModule)NthClient.get().modules().get("hitbox");
        HitRangeModule hr=(HitRangeModule)NthClient.get().modules().get("hitrange");
        LookDirModule ld=(LookDirModule)NthClient.get().modules().get("lookdir");
        boolean hbOn=hb!=null&&hb.isEnabled()&&ok(hb.serverCompliance.get());
        boolean hrOn=hr!=null&&hr.isEnabled()&&ok(hr.serverCompliance.get());
        boolean ldOn=ld!=null&&ld.isEnabled()&&ok(ld.serverCompliance.get());
        if(!hbOn&&!hrOn&&!ldOn)return;
        float dt=Math.min(0.05f,ctx.tickCounter().getLastFrameDuration()/1000f);
        MatrixStack ms=ctx.matrixStack(); Vec3d cam=ctx.camera().getPos();
        VertexConsumerProvider vcp=ctx.consumers();
        ms.push(); ms.translate(-cam.x,-cam.y,-cam.z);
        VertexConsumer lines=vcp.getBuffer(RenderLayer.getLines());
        if(hbOn){
            RenderSystem.lineWidth(hb.thickness.get().floatValue());
            int oc=hb.outlineColor.get(); float oa=a(oc);
            for(Entity e:MC.world.getEntities()){
                if(e==MC.player||e.isInvisible())continue;
                if(!filter(e,hb))continue;
                if(MC.player.getEyePos().distanceTo(e.getEyePos())>hb.maxDistance.get())continue;
                Box bx=e.getBoundingBox();
                WorldRenderer.drawBox(ms,lines,bx,r(oc),g(oc),b(oc),oa);
                if(hb.fillOpacity.get()>0.003) filledBox(ms,vcp.getBuffer(RenderLayer.getDebugFilledBox()),bx,hb.fillColor.get(),hb.fillOpacity.get().floatValue());
                if(hb.showEye.get()){Vec3d ep=e.getEyePos();double s=0.08;
                    line(ms,lines,ep.add(-s,0,0),ep.add(s,0,0),0xFFFFFFFF,0.9f);
                    line(ms,lines,ep.add(0,-s,0),ep.add(0,s,0),0xFFFFFFFF,0.9f);
                    line(ms,lines,ep.add(0,0,-s),ep.add(0,0,s),0xFFFFFFFF,0.9f);}
            }
            RenderSystem.lineWidth(1f);
        }
        if(hrOn){
            double range=MC.player.getEntityInteractionRange();
            boolean in=false; double td=-1; Vec3d near=null;
            if(MC.crosshairTarget instanceof EntityHitResult ehr){Entity t=ehr.getEntity();
                td=nearestBoxDist(MC.player.getEyePos(),t.getBoundingBox()); in=td<=range;
                Box bx=t.getBoundingBox();
                near=new Vec3d(Math.max(bx.minX,Math.min(MC.player.getEyePos().x,bx.maxX)),Math.max(bx.minY,Math.min(MC.player.getEyePos().y,bx.maxY)),Math.max(bx.minZ,Math.min(MC.player.getEyePos().z,bx.maxZ)));}
            REACH.target(in?1f:0f); float mix=REACH.update(dt);
            int col=lerp(hr.outRange.get(),hr.inRange.get(),mix); float al=hr.opacity.get().floatValue();
            RenderSystem.lineWidth(hr.thickness.get().floatValue());
            Vec3d p=MC.player.getPos();
            if(hr.shape.get().equals("Sphere")){
                for(int lat=-2;lat<=2;lat++){double phi=lat*Math.PI/6;double rr=Math.cos(phi)*range;double yy=Math.sin(phi)*range;
                    ring(ms,lines,p.x,p.y+1.0+yy,p.z,rr,col,al);}
                for(int lon=0;lon<6;lon++){double th=lon*Math.PI/6; ringV(ms,lines,p.x,p.y+1.0,p.z,range,th,col,al);}
            } else ring(ms,lines,p.x,p.y+0.02,p.z,range,col,al);
            if(hr.nearestPoint.get()&&near!=null) line(ms,lines,MC.player.getEyePos(),near,col,al);
            RenderSystem.lineWidth(1f);
        }
        if(ldOn){
            RenderSystem.lineWidth(ld.width.get().floatValue());
            int col=ld.color.get(); float al=ld.opacity.get().floatValue();
            for(PlayerEntity pl:MC.world.getPlayers()){
                if(pl==MC.player)continue;
                Vec3d eye=pl.getEyePos(); Vec3d rot=pl.getRotationVec(ctx.tickCounter().getTickDelta(true));
                Vec3d prev=LOOK.get(pl.getUuid()); if(prev==null)prev=rot;
                double k=Math.min(1,dt*12); Vec3d sm=prev.add(rot.subtract(prev).multiply(k)).normalize(); LOOK.put(pl.getUuid(),sm);
                double len=ld.length.get(); Vec3d end=eye.add(sm.multiply(len));
                line(ms,lines,eye,end,col,al);
                if(ld.arrowhead.get()){Vec3d back=sm.multiply(-0.3);Vec3d up=new Vec3d(0,1,0);Vec3d side=sm.crossProduct(up).normalize().multiply(0.15);
                    line(ms,lines,end,end.add(back).add(side),col,al); line(ms,lines,end,end.add(back).subtract(side),col,al);}
                if(ld.cone.get()){double half=Math.toRadians(ld.coneAngle.get()/2);Vec3d up=new Vec3d(0,1,0);Vec3d side=sm.crossProduct(up).normalize();Vec3d upv=side.crossProduct(sm).normalize();
                    for(int i=0;i<8;i++){double ang=i*Math.PI/4;Vec3d off=side.multiply(Math.cos(ang)).add(upv.multiply(Math.sin(ang))).multiply(Math.tan(half));
                        line(ms,lines,eye,eye.add(sm.add(off).normalize().multiply(len)),col,al*0.4f);}}
            }
            RenderSystem.lineWidth(1f);
        }
        ms.pop();
        if(vcp instanceof VertexConsumerProvider.Immediate imm){imm.draw(RenderLayer.getLines());imm.draw(RenderLayer.getDebugFilledBox());}
    }
    private static void ring(MatrixStack ms,VertexConsumer vc,double x,double y,double z,double rad,int c,float al){
        int seg=64; for(int i=0;i<seg;i++){double a1=i*2*Math.PI/seg,a2=(i+1)*2*Math.PI/seg;
            line(ms,vc,new Vec3d(x+Math.cos(a1)*rad,y,z+Math.sin(a1)*rad),new Vec3d(x+Math.cos(a2)*rad,y,z+Math.sin(a2)*rad),c,al);}
    }
    private static void ringV(MatrixStack ms,VertexConsumer vc,double x,double y,double z,double rad,double th,int c,float al){
        int seg=48; for(int i=0;i<seg;i++){double a1=i*2*Math.PI/seg,a2=(i+1)*2*Math.PI/seg;
            Vec3d p1=new Vec3d(x+Math.cos(a1)*rad*Math.cos(th),y+Math.sin(a1)*rad,z+Math.cos(a1)*rad*Math.sin(th));
            Vec3d p2=new Vec3d(x+Math.cos(a2)*rad*Math.cos(th),y+Math.sin(a2)*rad,z+Math.cos(a2)*rad*Math.sin(th));
            line(ms,vc,p1,p2,c,al);}
    }

    private static void hud(DrawContext ctx, net.minecraft.client.render.RenderTickCounter tc) {
        if(MC.player==null||MC.world==null||MC.options.hudHidden)return;
        int cx=ctx.getScaledWidth()/2, cy=ctx.getScaledHeight()/2;
        HitRangeModule hr=(HitRangeModule)NthClient.get().modules().get("hitrange");
        if(hr!=null&&hr.isEnabled()&&ok(hr.serverCompliance.get())&&hr.crosshair.get()){
            double range=MC.player.getEntityInteractionRange(); boolean in=false; double td=-1;
            if(MC.crosshairTarget instanceof EntityHitResult ehr){td=nearestBoxDist(MC.player.getEyePos(),ehr.getEntity().getBoundingBox());in=td<=range;}
            int col=in?hr.inRange.get():hr.outRange.get();
            ctx.fill(cx-1,cy+8,cx+1,cy+10,col);
            if(hr.showDistance.get()&&td>=0) ctx.drawText(MC.textRenderer,String.format("%.2f / %.2f",td,range),cx+8,cy+6,col,false);
        }
        LookDirModule ld=(LookDirModule)NthClient.get().modules().get("lookdir");
        if(ld!=null&&ld.isEnabled()&&ld.showYawPitch.get()&&MC.crosshairTarget instanceof EntityHitResult ehr2&&ehr2.getEntity() instanceof PlayerEntity pl2){
            ctx.drawText(MC.textRenderer,String.format("yaw %.1f  pitch %.1f",pl2.getYaw(),pl2.getPitch()),cx+8,cy+16,ld.color.get(),false);
        }
        HitboxModule hb=(HitboxModule)NthClient.get().modules().get("hitbox");
        if(hb!=null&&hb.isEnabled()&&(hb.showDimensions.get()||hb.showDistance.get())&&MC.crosshairTarget instanceof EntityHitResult ehr3){
            Entity e=ehr3.getEntity(); Box bx=e.getBoundingBox(); String s="";
            if(hb.showDimensions.get())s+=String.format("%.2fx%.2f ",bx.getLengthX(),bx.getLengthY());
            if(hb.showDistance.get())s+=String.format("%.2fm",nearestBoxDist(MC.player.getEyePos(),bx));
            ctx.drawText(MC.textRenderer,s,cx+8,cy+26,hb.outlineColor.get(),false);
        }
    }
    private WorldVisualizer(){}
}
