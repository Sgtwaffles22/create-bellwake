package bellwake;

import java.util.Locale;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import bellwake.Diving.Suit;

@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class Visor {
    private static KeyMapping KEY,LAMP;
    private static final ResourceLocation ON=ResourceLocation.fromNamespaceAndPath("bellwake","textures/gui/helmet/lamp_on.png");
    private static final ResourceLocation OFF=ResourceLocation.fromNamespaceAndPath("bellwake","textures/gui/helmet/lamp_off.png");
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){
        KEY=new KeyMapping("key.bellwake.tool",GLFW.GLFW_KEY_V,"key.categories.bellwake");
        e.register(KEY);
        LAMP=new KeyMapping("key.bellwake.lamp",GLFW.GLFW_KEY_N,"key.categories.bellwake");
        e.register(LAMP);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        Minecraft mc=Minecraft.getInstance();
        LocalPlayer p=mc.player;
        if(KEY==null || LAMP==null)return;
        boolean press=false,light=false;
        while(LAMP.consumeClick())light=true;
        while(KEY.consumeClick())press=true;
        if(p==null || p.isSpectator() || mc.isPaused() || !p.isAlive())return;
        if(light && mc.screen==null && Headlamps.helmet(p)!=null)
            PacketDistributor.sendToServer(Signals.SwitchLamp.PRESS);
        if(press && mc.screen==null && p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof Bellwake.Piece)
            PacketDistributor.sendToServer(Signals.Activate.PRESS);
        if(!p.isInWater() || p.getAbilities().flying || p.isPassenger() || p.isFallFlying())return;
        Suit suit=Diving.suit(p);
        if(suit==null)return;
        var v=p.getDeltaMovement();
        double y=trim(suit,v.y,p.input.jumping,p.input.shiftKeyDown,p.isSwimming(),p.onGround());
        if(y!=v.y)p.setDeltaMovement(v.x,y,v.z);
    }
    // Apply only to the local player, like vanilla swimming input. Do not cancel external impulses.
    static double trim(Suit s,double y,boolean up,boolean down,boolean swim,boolean grounded){
        if(Math.abs(y)>.32)return y;
        if(up && !down)return Math.min(.32,y+(s==Suit.BREAKER?.012:.019));
        if(down && !up)return Math.max(-.32,y-.028);
        if(swim || grounded)return y;
        if(s==Suit.BREAKER && y<=.02)return Math.max(-.32,y-.032);
        if(s==Suit.LINEMAN && Math.abs(y)<.08)return 0;
        return y;
    }
    private record Surface(GuiGraphics g,Font font) implements Helmet.Canvas {
        public void sprite(ResourceLocation sheet,int x,int y,int w,int h,int u,int v,int sw,int sh,int tw,int th){
            g.blit(sheet,x,y,w,h,(float)u,(float)v,sw,sh,tw,th);
        }
        public void text(String value,int x,int y,int width,int size,int color){
            float scale=Math.min(size/8f,width/(float)Math.max(1,font.width(value)));
            var pose=g.pose();
            pose.pushPose();
            pose.translate(x,y+(size-8*scale)/2,0);
            pose.scale(scale,scale,1);
            g.drawString(font,value,0,0,color,false);
            pose.popPose();
        }
    }
    @SubscribeEvent public static void draw(RenderGuiEvent.Pre event){
        Minecraft mc=Minecraft.getInstance();
        LocalPlayer p=mc.player;
        if(KEY==null || LAMP==null || p==null || mc.getCameraEntity()!=p || p.isSpectator() || !p.isAlive()
            || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || p.isScoping())return;
        if(!(p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof Bellwake.Piece helm)
            || helm.getEquipmentSlot()!=EquipmentSlot.HEAD)return;
        Suit suit=Suit.of(helm.suit);
        GuiGraphics g=event.getGuiGraphics();
        Oxygen oxygen=Oxygen.read(p);
        int air=oxygen.air(),cap=oxygen.capacity();
        int aqua=0xff81e7d3,gold=0xffffca76,red=0xffff8264;
        boolean creative=oxygen.creative();
        int shade=oxygen.level()>10?aqua:red;
        String time=oxygen.display();
        String name=switch(suit){case SOUNDER->"SOUNDER";case BREAKER->"BREAKER";case LINEMAN->"LINEMAN";};
        String tool=switch(suit){case SOUNDER->"Sonar";case BREAKER->"Pry";case LINEMAN->"Power";};
        var item=p.getItemBySlot(EquipmentSlot.CHEST).getItem();
        float cd=p.getCooldowns().getCooldownPercent(item,0);
        String state=!oxygen.sealed()?"Match armor":!p.getItemInHand(suit.hand(p)).isEmpty()?(suit==Suit.LINEMAN?"Free left hand":"Free right hand")
            :cd>0?tool+"  "+Mth.ceil(cd*suit.cooldown/20f)+"s"
            :air<suit.cost&&!creative?"Low air":"["+KEY.getTranslatedKeyMessage().getString()+"] "+tool+(creative?"":"  -"+suit.cost+"s");
        int y=45,left=6;
        if(mc.options.getCameraType().isFirstPerson()){
            int width=Helmet.width(g.guiWidth(),g.guiHeight()),height=Helmet.height(g.guiWidth(),g.guiHeight());
            float sx=g.guiWidth()/(float)width,sy=g.guiHeight()/(float)height;
            g.pose().pushPose();
            try{
                g.pose().scale(sx,sy,1);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                var surface=new Surface(g,mc.font);
                Helmet.DESIGNS[suit.ordinal()].draw(surface,width,height,oxygen,state);
                boolean lit=Headlamps.lit(p);
                surface.sprite(lit?ON:OFF,32,79,62,26,0,0,62,26,62,26);
                String key=LAMP.getTranslatedKeyMessage().getString();
                int keyWidth=Math.min(21,Math.round(mc.font.width(key)*1.5f));
                surface.text(key,76-keyWidth/2,84,21,12,lit?0xffffe7a8:0xffc5d2d2);
            }finally{
                g.pose().popPose();
                RenderSystem.disableBlend();
            }
            if(!oxygen.sealed())return;
            y=Math.round(110*sy);
            left=Math.round(20*sx);
        }else{
            if(!oxygen.sealed())return;
            int w=Math.max(137,Math.max(mc.font.width(state)+14,mc.font.width(name)+mc.font.width(time)+28));
            g.fill(6,6,w+6,42,0xcf071b23);
            g.fill(6,6,8,42,gold);
            g.drawString(mc.font,name,13,10,gold);
            g.drawString(mc.font,time,w-mc.font.width(time),10,shade);
            g.fill(13,22,w,25,0xff42575d);
            g.fill(13,22,13+(creative?w-13:(int)((w-13)*(double)air/Math.max(1,cap))),25,shade);
            g.drawString(mc.font,state,13,29,0xffefebd5);
        }
        var scan=Signals.READINGS.get(p);
        if(suit!=Suit.SOUNDER || scan==null || scan.until()<p.level().getGameTime())return;
        var marks=scan.echo().marks();
        if(marks.isEmpty())g.drawString(mc.font,"No echoes within 48 m",left+4,y,aqua);
        for(var hit:marks) {
            var delta=hit.position().getCenter().subtract(p.getEyePosition());
            int bearing=(int)Math.round(Mth.wrapDegrees(Math.toDegrees(Math.atan2(-delta.x,delta.z))-p.getYRot()));
            String dir=Math.abs(bearing)<7?"AHEAD":(bearing<0?"L":"R")+Math.abs(bearing)+"°";
            String label=String.format(Locale.ROOT,"%s %dm  %s  Y%+d",hit.wreck()?"Wreck":"Cache",Math.round(delta.length()),dir,Math.round(delta.y));
            g.fill(left,y,left+10+mc.font.width(label),y+12,0xc4071b23);
            g.drawString(mc.font,label,left+5,y+2,hit.wreck()?gold:aqua);
            y+=13;
        }
    }
}
