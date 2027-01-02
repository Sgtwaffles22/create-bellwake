package bellwake;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.network.chat.Component;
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
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import bellwake.Diving.Suit;

@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class Visor {
    public static boolean viewingSuit(){
        var mc=Minecraft.getInstance();
        return mc.player!=null && !mc.player.isShiftKeyDown()
            && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
            && hit.getEntity() instanceof net.minecraft.world.entity.decoration.ArmorStand stand
            && stand.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof Bellwake.Piece;
    }
    private static KeyMapping KEY,LAMP,RESCUE,RADAR,EQUIPMENT;
    private static final ResourceLocation ON=ResourceLocation.fromNamespaceAndPath("bellwake","textures/gui/helmet/lamp_on.png");
    private static final ResourceLocation OFF=ResourceLocation.fromNamespaceAndPath("bellwake","textures/gui/helmet/lamp_off.png");
    // The vanilla selection cube cuts across a joined bay, including its depth edges.
    // Keep it available when crouching, building or breaking a pane.
    @SubscribeEvent public static void windowHighlight(RenderHighlightEvent.Block event){
        var mc=Minecraft.getInstance();
        var player=mc.player;
        if(player==null || mc.level==null || player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()
                || mc.options.keyAttack.isDown())return;
        var state=mc.level.getBlockState(event.getTarget().getBlockPos());
        if(state.is(Bellwake.WINDOW.get()) && (state.getValue(ObservationWindow.TOP)
                || state.getValue(ObservationWindow.BOTTOM) || state.getValue(ObservationWindow.LEFT)
                || state.getValue(ObservationWindow.RIGHT)))event.setCanceled(true);
    }

    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){
        KEY=new KeyMapping("key.bellwake.tool",GLFW.GLFW_KEY_V,"key.categories.bellwake");
        e.register(KEY);
        LAMP=new KeyMapping("key.bellwake.lamp",GLFW.GLFW_KEY_N,"key.categories.bellwake");
        e.register(LAMP);
        RESCUE=new KeyMapping("key.bellwake.rescue",GLFW.GLFW_KEY_K,"key.categories.bellwake");
        e.register(RESCUE);
        EQUIPMENT=new KeyMapping("key.bellwake.equipment",GLFW.GLFW_KEY_PERIOD,"key.categories.bellwake");
        e.register(EQUIPMENT);
        RADAR=new KeyMapping("key.bellwake.radar",GLFW.GLFW_KEY_I,"key.categories.bellwake");
        e.register(RADAR);
    }
    static Component radarHint(){
        if(RADAR==null || RADAR.isUnbound())return Component.translatable("bellwake.radar.right_click");
        return Component.translatable("bellwake.radar.select",RADAR.getTranslatedKeyMessage());
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        Minecraft mc=Minecraft.getInstance();
        LocalPlayer p=mc.player;
        if(KEY==null || LAMP==null || RESCUE==null)return;
        while(EQUIPMENT.consumeClick()){
            if(mc.screen==null && p!=null && p.getVehicle() instanceof DivingBell bell)
                mc.setScreen(new EquipmentScreen(bell.anchor(),null));
        }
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
        if(press && mc.screen==null && (p.getVehicle() instanceof DivingBell || p.getItemInHand(Tools.hand(p)).getItem() instanceof DiveTool))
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
    record Surface(GuiGraphics g,Font font) implements Helmet.Canvas {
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
    @SubscribeEvent public static void layers(RegisterGuiLayersEvent event){
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS,Bellwake.id("visor"),Visor::draw);
    }
    private static void draw(GuiGraphics g,DeltaTracker delta){
        Minecraft mc=Minecraft.getInstance();
        LocalPlayer p=mc.player;
        if(KEY==null || LAMP==null || p==null || mc.getCameraEntity()!=p || p.isSpectator() || !p.isAlive()
            || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || p.isScoping())return;
        if(p.getVehicle() instanceof DivingBell bell){
            var pressure=Pressure.read(p,null);
            int x=(g.guiWidth()-146)/2;
            RenderSystem.enableBlend();
            var surface=new Surface(g,mc.font);
            int state=bell.state();
            boolean pilot=bell.getFirstPassenger()==p;
            String control=pilot && state!=DivingBell.EMERGENCY?"["+KEY.getTranslatedKeyMessage().getString()+"] ":"";
            String text=Component.translatable(bell.rescue.statusKey()).getString();
            if(state>=DockingCollar.CYCLING)control=state==DockingCollar.OPEN?"["+mc.options.keyShift.getTranslatedKeyMessage().getString()+"] ":"";
            String air=bell.air()==0?"CHECK TANK":"AIR "+bell.air()+"s";
            surface.sprite(Helmet.CONSOLE,x,7,146,17,170,228,146,17,320,320);
            String line=bell.cabinAtm()>BellAirlock.DRY?"Cabin "+Pressure.atm(bell.cabinAtm())+" atm":
                bell.released()?Component.translatable("bellwake.gear.free").getString():(int)bell.cable()+" m line";
            surface.text(pressure.depth()+" m  /  "+line,x+17,11,124,9,
                    pressure.over() || bell.cabinAtm()>BellAirlock.DRY?0xffff745c:0xfffbd09b);
            surface.sprite(Helmet.CONSOLE,x,24,146,17,170,pressure.over() || bell.air()<20?210:228,146,17,320,320);
            surface.text((pressure.over()?"ASCEND":air)+"   "+control+text,x+17,28,124,9,
                    pressure.over() || bell.air()<20?0xffff8166:0xff8fe6da);
            surface.sprite(Helmet.CONSOLE,x,41,146,17,170,228,146,17,320,320);
            if(bell.rescue.canCatch() && pilot && !KEY.isUnbound())
                surface.text("["+KEY.getTranslatedKeyMessage().getString()+"] "+Component.translatable("bellwake.gear.rehook").getString(),x+17,45,124,9,0xffffce76);
            else if(!bell.released() && state>=DockingCollar.CYCLING && pilot)
                surface.text("["+KEY.getTranslatedKeyMessage().getString()+"] "+Component.translatable("bellwake.bell.state.1").getString(),x+17,45,124,9,0xffffce76);
            else surface.text("["+EQUIPMENT.getTranslatedKeyMessage().getString()+"] "+Component.translatable("bellwake.bell.upgrades").getString(),
                x+17,45,124,9,0xffffce76);
            sonar(surface,p,63);
            RenderSystem.disableBlend();
            return;
        }
        // Unsealed divers have no reliable helmet display. Show a compact warning
        // without requiring a tank, a specific armor item or a visible breath bar.
        if(!p.isCreative() && Diving.suit(p)==null){
            var bare=Pressure.read(p,null);
            if(bare.near()){
                String text=(bare.over()?"ASCEND  ":"PRESSURE  ")+bare.meters();
                int x=g.guiWidth()/2-70, y=g.guiHeight()/2+19;
                RenderSystem.enableBlend();
                g.blit(Helmet.CONSOLE,x,y,170,250,140,20,320,320);
                RenderSystem.disableBlend();
                new Surface(g,mc.font).text(text,x+25,y+6,108,9,bare.over()?0xffff8166:0xffffcc77);
            }
        }
        if(!(p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof Bellwake.Piece helm)
            || helm.getEquipmentSlot()!=EquipmentSlot.HEAD)return;
        Suit suit=Suit.of(helm.suit);
        Oxygen oxygen=Oxygen.read(p);
        Pressure pressure=Pressure.read(p,oxygen.sealed()?suit:null);
        Helmet design=Helmet.DESIGNS[suit.ordinal()];
        int air=oxygen.air();
        boolean creative=oxygen.creative();
        boolean leaking=oxygen.sealed() && oxygen.cracks()>0 &&
            p.getEyeInFluidType()==net.neoforged.neoforge.common.NeoForgeMod.WATER_TYPE.value();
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
        boolean first=mc.options.getCameraType().isFirstPerson();
        if(!first && !oxygen.sealed())return;
        int width=Helmet.width(g.guiWidth(),g.guiHeight()),height=Helmet.height(g.guiWidth(),g.guiHeight());
        g.pose().pushPose();
        try{
            g.pose().scale(g.guiWidth()/(float)width,g.guiHeight()/(float)height,1);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            var surface=new Surface(g,mc.font);
            if(first){
                Helmet.glass(surface,width,height,oxygen.cracks());
                if(leaking)VisorLeak.water(surface,width,height,oxygen.cracks(),p.tickCount);
                design.rim(surface,width,height);
            }
            design.instruments(surface,oxygen,state,pressure);
            boolean lit=Headlamps.lit(p);
            surface.sprite(lit?ON:OFF,Helmet.LAMP_X,Helmet.LAMP_Y,30,14,0,0,30,14,30,14);
            String key=LAMP.getTranslatedKeyMessage().getString();
            int keyWidth=Math.min(36,Math.round(mc.font.width(key)*1.25f));
            surface.text(key,Helmet.LAMP_X+15-keyWidth/2,Helmet.LAMP_Y+18,36,10,lit?0xffffe7a8:0xffc5d2d2);
            var source=BellRig.source(p);
            if(source!=null){
                boolean live=source.rig.feeding();
                int meters=Mth.ceil(source.distanceTo(p));
                surface.text((live?"HOSE ":"NO FLOW ")+meters+" / 32 m",width/2-53,52,106,9,
                    live && meters<28?0xff73efcf:0xffff8166);
            }
            if(leaking)VisorLeak.warning(surface);
            if(!oxygen.sealed())return;
            if(first && !(mc.screen instanceof RadarScreen))
                RadarDisplay.draw(g.pose(),surface,p,height,delta.getGameTimeDeltaPartialTick(false));
            sonar(surface,p,Helmet.SONAR_Y+(leaking?26:0));
        }finally{
            g.pose().popPose();
            RenderSystem.disableBlend();
        }
    }

    private static void sonar(Surface surface,LocalPlayer p,int y){
        var scan=Signals.READINGS.get(p);
        if(scan==null || scan.until()<p.level().getGameTime())return;
        var marks=scan.echo().marks();
        if(marks.isEmpty())echo(surface,y,false,"No echoes within 48 m");
        for(var hit:marks){
            var delta=hit.position().getCenter().subtract(p.getEyePosition());
            int bearing=(int)Math.round(Mth.wrapDegrees(Math.toDegrees(Math.atan2(-delta.x,delta.z))-p.getYRot()));
            String dir=Math.abs(bearing)<7?"AHEAD":(bearing<0?"L":"R")+Math.abs(bearing)+"°";
            String label=(hit.wreck()?"Wreck ":"Cache ")+RadarDisplay.distance(delta)+"  "+dir;
            echo(surface,y,hit.wreck(),label);
            y+=17;
        }
    }

    private static void echo(Surface surface,int y,boolean wreck,String label){
        surface.sprite(Helmet.CONSOLE,Helmet.X,y,146,17,170,wreck?210:228,146,17,320,320);
        surface.text(label,Helmet.X+18,y+4,124,9,wreck?RadarDisplay.GOLD:RadarDisplay.MINT);
    }
}
