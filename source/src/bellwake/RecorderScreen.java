package bellwake;

import java.io.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import static bellwake.BellPanel.*;
import static bellwake.BlackBoxReader.*;

/** The needle runs on the same 20 Hz clock as the server spring. Each trace is its own recording. */
final class RecorderScreen extends Screen {
    private static final int COLUMNS=88;
    private static final byte[] WAVE=waves();
    private static final int[][] LINES={{0,94,160},{0,92,184},{0,124,200},{0,71,200},{0,80,180}};
    private final Deck deck;
    private int x,y,track;
    private Key play;
    private static byte[] waves(){
        try(var in=RecorderScreen.class.getResourceAsStream("/assets/bellwake/models/recordings.bin")){
            if(in!=null){
                byte[] data=in.readAllBytes();
                if(data.length==COLUMNS*TRACKS.size())return data;
            }
        }catch(IOException ignored){}
        return new byte[COLUMNS*TRACKS.size()];
    }
    private RecorderScreen(Deck deck){super(text("title"));this.deck=deck;track=deck.slot;}
    static void open(Deck d){
        var mc=Minecraft.getInstance();
        if(mc.screen==null)mc.setScreen(new RecorderScreen(d));
    }
    private boolean busy(){return deck.playing>0 || deck.armed;}
    private void refresh(){
        if(busy())track=deck.slot;
        play.active=busy() || deck.has(track);
        play.setMessage(text(busy()?"stop":"play"));
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        int index=key-org.lwjgl.glfw.GLFW.GLFW_KEY_1;
        if(index>=0 && index<TRACKS.size()){
            if(!busy()){track=index;refresh();}
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override protected void init(){
        x=(width-W)/2;y=(height-H)/2;
        for(int i=0;i<TRACKS.size();i++){
            int slot=i;
            var key=addRenderableWidget(new Key(14+56*i,35,52,text("slot",i+1),i,b->track=slot));
            key.setTooltip(Tooltip.create(caption(i,"ship")));
        }
        play=addRenderableWidget(new Key(191,179,99,text("play"),-1,b->
            PacketDistributor.sendToServer(new Signals.Replay(deck.getBlockPos(),busy()?STOP:track))));
        refresh();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){
        var p=minecraft.player;
        if(deck.isRemoved() || p==null || !p.isAlive() || p.isSpectator() ||
            !p.canInteractWithBlock(deck.getBlockPos(),0) || p.level()!=deck.getLevel()){onClose();return;}
        refresh();
    }
    private BellPanel panel(GuiGraphics g){return new BellPanel(new Visor.Surface(g,font),g::fill,font::width);}
    private final class Key extends Button {
        final int index;
        Key(int dx,int dy,int width,Component label,int slot,OnPress action){
            super(x+dx,y+dy,width,20,label,action,DEFAULT_NARRATION);index=slot;
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            var b=panel(g);
            if(index>=0)active=!busy();
            // Lock the buttons during playback but keep the playing reel visible.
            boolean selected=index==track;
            b.action(getX(),getY(),width,getMessage().getString(),index<0?busy():selected,
                active || selected,isHoveredOrFocused());
            if(index>=0)b.rect(getX()+4,getY()+8,4,4,deck.has(index)?selected?0x0b6354:MINT:0x142126);
        }
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){
        g.fill(0,0,width,height,0x9c031219);
        var b=panel(g);
        boolean has=deck.has(track);
        int elapsed=DURATION-deck.playing;
        b.console(x,y,title.getString(),text("count",Integer.bitCount(deck.copies)).getString(),
            deck.getSpeed()==0?text("local").getString():Math.round(Math.abs(deck.getSpeed()))+" RPM",true);
        b.rim(x+14,y+59,276,114,0x10141a,0x92714b,0x06191f);
        b.label(caption(track,"ship").getString(),x+152,y+65,258,GOLD);
        boolean loaded=deck.armed && !has;
        Component role=has?caption(track,"role"):text(loaded?"loaded":"missing");
        b.label(role.getString(),x+152,y+77,262,loaded?MINT:FAINT);
        int row=y+90;
        for(int i=0;i<3;i++){
            int ink=deck.playing==0?LIGHT:elapsed<LINES[track][i]?FAINT:i==2 || elapsed<LINES[track][i+1]?MINT:LIGHT;
            Component line;
            if(has)line=caption(track,"line"+i);
            else if(loaded)line=text(i==0?"turn":i==1?"automatic":"keep");
            else line=i==0?caption(track,"hint"):text(i==1?"media":"keep");
            for(var part:font.split(line,255)){
                if(row<=y+141)g.drawString(font,part,x+152-font.width(part)/2,row,ink,false);
                row+=10;
            }
        }
        int head=deck.playing>0?Math.min(COLUMNS-1,elapsed*COLUMNS/DURATION):-1;
        for(int i=0;i<COLUMNS;i++){
            int h=has?Math.clamp((int)WAVE[track*COLUMNS+i],0,8):0;
            int ink=i<=head?MINT:has?0x367b78:0x3b4744;
            b.rect(x+21+3*i,y+160-h,2,h*2+1,ink);
        }
        if(head>=0)b.rect(x+21+3*head,y+151,1,19,GOLD);
        Component note;
        if(deck.playing>0)note=text("time",elapsed/20);
        else if(!deck.armed)note=text(has?"ready":"locked");
        else note=text("wind",Math.round(deck.wound*100/WIND));
        b.label(note.getString(),x+102,y+185,167,deck.armed?GOLD:MINT);
    }
}
