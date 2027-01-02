package bellwake;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.neoforge.network.PacketDistributor;
import static bellwake.RadarModule.*;

final class RadarScreen extends Screen {
    private static final int GOLD=0xffffce76, TEAL=0xff7cf7dc;
    private static final int W=300,H=186;
    private final Channel[] buttons=new Channel[4];
    private int selected;

    private RadarScreen(){super(text("title"));}
    private static Component text(String key){return Component.translatable("bellwake.radar."+key);}

    static void open(){
        Minecraft mc=Minecraft.getInstance();
        if(mc.player!=null && mc.screen==null && !mc.player.isSpectator() && bands(mc.player,true)!=0)
            mc.setScreen(new RadarScreen());
    }

    @Override public boolean isPauseScreen(){return false;}

    @Override protected void init(){
        String[] names={"off","ores","mobs","both"};
        for(int i=0;i<4;i++){
            int mode=(i+1)%4;
            buttons[mode]=addRenderableWidget(new Channel((width-W)/2+126,(height-H)/2+34+i*29,mode,text(names[mode])));
        }
        tick();
    }

    @Override public void tick(){
        var player=minecraft.player;
        int available=player==null?0:bands(player,true);
        if(available==0 || !player.isAlive() || player.isSpectator()){onClose();return;}
        selected=bands(player,false);
        for(Channel button:buttons){
            boolean enabled=(available & button.mask)==button.mask;
            if(button.active!=enabled){
                button.active=enabled;
                button.setTooltip(enabled?null:net.minecraft.client.gui.components.Tooltip.create(text("footer")));
            }
        }
    }

    private void choose(int mask){
        HelmetAudio.play(minecraft.getSoundManager(),DiveAudio.SELECT.get(),.40f,mask==0?.84f:1);
        PacketDistributor.sendToServer(new Signals.RadarMode(mask));
        onClose();
    }

    @Override public void renderBackground(GuiGraphics g,int mouseX,int mouseY,float partial){
        int x=(width-W)/2,y=(height-H)/2;
        g.fill(0,0,width,height,0x88020d15);
        var surface=new Visor.Surface(g,font);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        surface.sprite(Helmet.CONSOLE,x,y,W,H,0,0,W,H,320,320);
        var pose=g.pose();
        pose.pushPose();
        try{
            pose.translate(x+66,y+84,0);
            pose.scale(.8f,.8f,1);
            RadarDisplay.scope(pose,surface,minecraft.player,0,0,partial,false);
        }finally{
            pose.popPose();
            RenderSystem.disableBlend();
        }
        boolean live=selected!=0 && RadarDisplay.channels()!=0;
        centered(surface,title,x+W/2,y+12,88,0xff341d16);
        centered(surface,text(selected==0?"off":live?"live":"standby"),x+66,y+133,84,live?TEAL:GOLD);
        if(live){
            RenderSystem.enableBlend();
            legend(surface,x+48,y+160,0,"ore",RadarDisplay.GOLD);
            legend(surface,x+121,y+160,1,"life",RadarDisplay.MINT);
            legend(surface,x+194,y+160,2,"threat",RadarDisplay.RED);
            RenderSystem.disableBlend();
        }else{
            centered(surface,text(selected==0?"power":"dive"),x+W/2,y+161,246,0xffe6d5ad);
        }
    }

    private void legend(Visor.Surface surface,int x,int y,int shape,String key,int color){
        RadarDisplay.symbol(surface,x,y,shape);
        surface.text(text(key).getString(),x+14,y+1,54,8,color);
    }

    private void centered(Visor.Surface surface,Component label,int cx,int y,int limit,int color){
        String value=label.getString();
        surface.text(value,cx-Math.min(limit,font.width(value))/2,y,limit,8,color);
    }

    private final class Channel extends Button {
        final int mask;
        Channel(int x,int y,int mask,Component label){
            super(x,y,162,27,label,b->choose(mask),DEFAULT_NARRATION);
            this.mask=mask;
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            int x=getX(),y=getY();
            boolean focus=active && isHoveredOrFocused(),on=selected==mask;
            int finish=!active?3:focus?2:on?1:0;
            int color=!active?0xff9caead:focus?GOLD:on?TEAL:0xfff4ead2;
            var surface=new Visor.Surface(g,font);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            surface.sprite(Helmet.CONSOLE,x,y,width,height,0,190+28*finish,width,height,320,320);
            if(mask==0)surface.sprite(Helmet.CONSOLE,x+14,y+5,16,16,172,190,16,16,320,320);
            if(on)surface.sprite(Helmet.CONSOLE,x+144,y+7,13,13,196,190,13,13,320,320);
            RenderSystem.disableBlend();
            if((mask&ORE)!=0)g.renderItem(Bellwake.ORE_RADAR.toStack(),x+(mask==BOTH?6:14),y+5);
            if((mask&MOB)!=0)g.renderItem(Bellwake.MOB_RADAR.toStack(),x+(mask==BOTH?22:14),y+5);
            boolean single=mask==ORE || mask==MOB;
            surface.text(getMessage().getString(),x+48,y+9,single?58:94,8,color);
            if(single){
                var range=Component.translatable("bellwake.radar.range",mask==ORE?ORE_RANGE:MOB_RANGE);
                centered(surface,range,x+124,y+9,32,active?GOLD:color);
            }
        }
        @Override protected MutableComponent createNarrationMessage(){
            var label=super.createNarrationMessage().copy();
            if(mask==ORE || mask==MOB)
                label.append(", ").append(Component.translatable("bellwake.radar.range",mask==ORE?ORE_RANGE:MOB_RANGE));
            if(!active || selected==mask)label.append(", ").append(text(active?"selected":"missing"));
            return label;
        }
    }
}
