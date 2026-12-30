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
    private static KeyMapping KEY,LAMP,RESCUE,RADAR;
    private static final ResourceLocation ON=ResourceLocation.fromNamespaceAndPath("bellwake","textures/gui/helmet/lamp_on.png");
    private static final ResourceLocation OFF=ResourceLocation.fromNamespaceAndPath("bellwake","textures/gui/helmet/lamp_off.png");
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){
        KEY=new KeyMapping("key.bellwake.tool",GLFW.GLFW_KEY_V,"key.categories.bellwake");
        e.register(KEY);
        LAMP=new KeyMapping("key.bellwake.lamp",GLFW.GLFW_KEY_N,"key.categories.bellwake");
        e.register(LAMP);
        RESCUE=new KeyMapping("key.bellwake.rescue",GLFW.GLFW_KEY_K,"key.categories.bellwake");
        e.register(RESCUE);
        RADAR=new KeyMapping("key.bellwake.radar",GLFW.GLFW_KEY_I,"key.categories.bellwake");
        e.register(RADAR);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        Minecraft mc=Minecraft.getInstance();
        LocalPlayer p=mc.player;
        if(KEY==null || LAMP==null || RESCUE==null)return;
        RadarDisplay.tick(p);
        while(RADAR.consumeClick())RadarScreen.open();
        boolean press=false,light=false,rescue=false;
        while(RESCUE.consumeClick())rescue=true;
        while(LAMP.consumeClick())light=true;
        while(KEY.consumeClick())press=true;
        if(p==null || p.isSpectator() || mc.isPaused() || !p.isAlive())return;
        if(rescue && mc.screen==null && p.isUnderWater() && Diving.suit(p)!=null)
            PacketDistributor.sendToServer(Signals.Rescue.PRESS);
        if(light && mc.screen==null && Headlamps.helmet(p)!=null)
            PacketDistributor.sendToServer(Signals.SwitchLamp.PRESS);
        if(press && mc.screen==null && p.getItemInHand(Tools.hand(p)).getItem() instanceof DiveTool)
            PacketDistributor.sendToServer(Signals.Activate.PRESS);
        if(Signals.lifting(p) || !p.isInWater() || p.getAbilities().flying || p.isPassenger() || p.isFallFlying())return;
        Suit suit=Diving.suit(p);
        if(suit==null)return;
        var v=p.getDeltaMovement();
        double y=trim(suit,v.y,p.input.jumping,p.input.shiftKeyDown,p.isSwimming(),p.onGround());
        if(y!=v.y)p.setDeltaMovement(v.x,y,v.z);
    }
    // Apply only to the local player, like vanilla swimming input. Do not cancel external impulses.
    static double trim(Suit s,double y,boolean up,boolean down,boolean swim,boolean grounded){
        // Keep launch velocity and other large impulses intact. Jump also brakes a weighted dive.
        if(y>.42 || y<-.72)return y;
        if(s==Suit.BREAKER){
            if(up)return y<0?Math.min(0,y+.16):Math.min(.32,y+.012);
            if(grounded)return y;
            // The weight still acts during a level sprint-swim, including while looking up.
            return Math.max(-.72,y-(down?.20:.16));
        }
        double limit=s==Suit.SOUNDER?.42:.38;
        if(up && !down)return y>=limit?y:Math.min(limit,y+.041);
        if(down && !up)return y<=-limit?y:Math.max(-limit,y-.055);
        if(!swim && !grounded && s==Suit.LINEMAN && Math.abs(y)<.08)return 0;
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
        // Unsealed divers have no reliable helmet display. Show a compact warning
        // without requiring a tank, a specific armor item or a visible breath bar.
        if(!p.isCreative() && Diving.suit(p)==null){
            var bare=Pressure.read(p,null);
            if(bare.near()){
                var gui=event.getGuiGraphics();
                String text=(bare.over()?"ASCEND  ":"PRESSURE  ")+bare.meters();
                int x=(gui.guiWidth()-mc.font.width(text))/2;
                int y=gui.guiHeight()/2+22;
                gui.fill(x-4,y-3,x+mc.font.width(text)+4,y+11,0xdd071b23);
                gui.drawString(mc.font,text,x,y,bare.over()?0xffff7154:0xffffb13d);
            }
        }
        if(!(p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof Bellwake.Piece helm)
            || helm.getEquipmentSlot()!=EquipmentSlot.HEAD)return;
        Suit suit=Suit.of(helm.suit);
        GuiGraphics g=event.getGuiGraphics();
        Oxygen oxygen=Oxygen.read(p);
        Pressure pressure=Pressure.read(p,oxygen.sealed()?suit:null);
        Helmet design=Helmet.DESIGNS[suit.ordinal()];
        int air=oxygen.air(),cap=oxygen.capacity();
        int aqua=0xff81e7d3,gold=0xffffca76,red=0xffff8264;
        boolean creative=oxygen.creative();
        int shade=oxygen.level()>10?aqua:red;
        boolean leaking=oxygen.sealed() && oxygen.cracks()>0 &&
            p.getEyeInFluidType()==net.neoforged.neoforge.common.NeoForgeMod.WATER_TYPE.value();
        String time=oxygen.display();
        String name=switch(suit){case SOUNDER->"SOUNDER";case BREAKER->"BREAKER";case LINEMAN->"LINEMAN";};
        String state;
        if(!oxygen.sealed())state="Match armor";
        else if(p.getMainHandItem().getItem() instanceof PneumaticDrill)
            state=!PneumaticDrill.submerged(p)?"Submerge drill":air==0&&!creative?"Low air":creative?"Drill":"Drill  -1s";
        else if(!(p.getItemInHand(Tools.hand(p)).getItem() instanceof DiveTool tool))state="Hold a tool";
        else {
            float cd=p.getCooldowns().getCooldownPercent(tool,0);
            state=cd>0?tool.action+"  "+Mth.ceil(cd*tool.cooldown/20f)+"s"
                :air<tool.cost&&!creative?"Low air":"["+KEY.getTranslatedKeyMessage().getString()+"] "+tool.action+(creative?"":"  -"+tool.cost+"s");
        }
        int y=58,left=6;
        if(mc.options.getCameraType().isFirstPerson()){
            int width=Helmet.width(g.guiWidth(),g.guiHeight()),height=Helmet.height(g.guiWidth(),g.guiHeight());
            float sx=g.guiWidth()/(float)width,sy=g.guiHeight()/(float)height;
            g.pose().pushPose();
            try{
                g.pose().scale(sx,sy,1);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                var surface=new Surface(g,mc.font);
                Helmet.glass(surface,width,height,oxygen.cracks());
                if(leaking)VisorLeak.water(surface,width,height,oxygen.cracks(),p.tickCount);
                design.draw(surface,width,height,oxygen,state);
                design.depth(surface,pressure,oxygen.sealed());
                if(leaking)VisorLeak.warning(surface);
                if(oxygen.sealed())RadarDisplay.draw(g.pose(),surface,p,height,event.getPartialTick().getGameTimeDeltaPartialTick(false));
                boolean lit=Headlamps.lit(p);
                surface.sprite(lit?ON:OFF,Helmet.LAMP_X,Helmet.LAMP_Y,62,26,0,0,62,26,62,26);
                String key=LAMP.getTranslatedKeyMessage().getString();
                int keyWidth=Math.min(21,Math.round(mc.font.width(key)*1.5f));
                surface.text(key,Helmet.LAMP_X+44-keyWidth/2,Helmet.LAMP_Y+5,21,12,lit?0xffffe7a8:0xffc5d2d2);
            }finally{
                g.pose().popPose();
                RenderSystem.disableBlend();
            }
            if(!oxygen.sealed())return;
            y=Math.round(Helmet.SONAR_Y*sy);
            left=Math.round(20*sx);
        }else{
            if(!oxygen.sealed())return;
            if(leaking)name+="  LEAK";
            int w=Math.max(137,Math.max(mc.font.width(state)+14,mc.font.width(name)+mc.font.width(time)+28));
            String depth=(pressure.over()?"ASCEND ":pressure.near()?"LIMIT ":"Depth ")+pressure.meters()+"  "+pressure.atmosphere();
            w=Math.max(w,mc.font.width(depth)+14);
            g.fill(6,6,w+6,54,0xcf071b23);
            g.fill(6,6,8,54,gold);
            g.drawString(mc.font,name,13,10,gold);
            g.drawString(mc.font,time,w-mc.font.width(time),10,shade);
            g.fill(13,22,w,25,0xff42575d);
            g.fill(13,22,13+(creative?w-13:(int)((w-13)*(double)air/Math.max(1,cap))),25,shade);
            g.drawString(mc.font,state,13,29,0xffefebd5);
            g.drawString(mc.font,depth,13,42,design.statusColor(pressure));
        }
        var scan=Signals.READINGS.get(p);
        if(scan==null || scan.until()<p.level().getGameTime())return;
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
