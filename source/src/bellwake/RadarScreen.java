package bellwake;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import static bellwake.RadarModule.*;

final class RadarScreen extends Screen {
    private static final int GOLD=0xffffce76, TEAL=0xff7cf7dc;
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
            buttons[mode]=addRenderableWidget(new Channel(width/2-100,height/2-53+i*27,mode,text(names[mode])));
        }
        tick();
    }

    @Override public void tick(){
        var player=minecraft.player;
        int available=player==null?0:bands(player,true);
        if(available==0 || !player.isAlive() || player.isSpectator()){onClose();return;}
        selected=bands(player,false);
        for(Channel button:buttons)button.active=(available & button.mask)==button.mask;
    }

    private void choose(int mask){
        HelmetAudio.play(minecraft.getSoundManager(),DiveAudio.SELECT.get(),.40f,mask==0?.84f:1);
        PacketDistributor.sendToServer(new Signals.RadarMode(mask));
        onClose();
    }

    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){
        int cx=width/2,cy=height/2;
        g.fill(cx-114,cy-82,cx+114,cy+82,0xff1d1010);
        g.fill(cx-112,cy-80,cx+112,cy+80,0xffae6332);
        g.fill(cx-110,cy-78,cx+110,cy+78,0xff0b1d22);
        for(int x:new int[]{cx-106,cx+102})for(int y:new int[]{cy-74,cy+70})
            g.fill(x,y,x+4,y+4,GOLD);
        g.drawCenteredString(font,title,cx,cy-69,GOLD);
        g.drawCenteredString(font,text("footer"),cx,cy+60,0xffb3cdc7);
        super.render(g,mouseX,mouseY,partial);
    }

    private final class Channel extends Button {
        final int mask;
        Channel(int x,int y,int mask,Component label){
            super(x,y,200,24,label,b->choose(mask),DEFAULT_NARRATION);
            this.mask=mask;
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            int x=getX(),y=getY();
            boolean focus=active && isHoveredOrFocused();
            int color=!active?0xff819092:focus?GOLD:selected==mask?TEAL:0xffe1ece6;
            g.fill(x,y,x+width,y+height,focus?GOLD:selected==mask?TEAL:0xff3d5659);
            g.fill(x+1,y+1,x+width-1,y+height-1,focus?0xff25464a:0xff10292f);
            if((mask&ORE)!=0)g.renderItem(Bellwake.ORE_RADAR.toStack(),x+5,y+4);
            if((mask&MOB)!=0)g.renderItem(Bellwake.MOB_RADAR.toStack(),x+(mask==BOTH?22:5),y+4);
            g.drawString(font,getMessage(),x+43,y+8,color,false);
            String status=(!active?text("missing"):selected==mask?text("selected"):Component.empty()).getString();
            g.drawString(font,status,x+width-7-font.width(status),y+8,color,false);
        }
    }
}
