package bellwake;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import static bellwake.BellPanel.*;
import static bellwake.PressureConsole.*;

/** A live, non-pausing panel. A selection follows a pump, never an array index. */
final class PressureScreen extends Screen {
    private final BlockPos pos;
    private List<Room> rooms=List.of();
    private Room room;
    private int x,y,age;
    private boolean linked;
    private Key left,right,shutter,test;
    private static Component t(String key,Object... args){return Component.translatable("bellwake.control."+key,args);}
    private static String s(String key,Object... args){return t(key,args).getString();}
    private PressureScreen(BlockPos pos){super(t("title"));this.pos=pos.immutable();}
    static void open(BlockPos pos){
        var mc=Minecraft.getInstance();
        if(mc.screen==null)mc.setScreen(new PressureScreen(pos));
    }
    static void receive(Snapshot v){
        if(Minecraft.getInstance().screen instanceof PressureScreen screen && screen.pos.equals(v.pos()))
            screen.update(v.rooms(),true);
    }
    private void update(List<Room> fresh,boolean connected){
        rooms=fresh;linked=connected;age=0;
        var last=room;
        room=null;
        for(var r:rooms){
            if(last!=null && last.pump().equals(r.pump())){room=r;break;}
            if(room==null || r.priority()>room.priority())room=r;
        }
        buttons();
    }
    private void buttons(){
        left.active=right.active=rooms.size()>1;
        boolean enabled=room!=null && room.has(READY|CONTROL);
        boolean held=room!=null && room.has(HOLD);
        shutter.active=enabled && (held || room.shutters()>0);
        shutter.setMessage(t(held?"auto":"hold"));
        shutter.selected=held;
        test.active=enabled && !room.alarm() && room.has(TEST);
        test.setMessage(t(room!=null && room.has(DRILL)?"testing":"test"));
    }
    private void step(int delta){
        if(room==null || rooms.isEmpty())return;
        room=rooms.get(Math.floorMod(rooms.indexOf(room)+delta,rooms.size()));
        buttons();
    }
    private void send(Action a){
        if(a!=Action.READ && room==null)return;
        PacketDistributor.sendToServer(new Request(pos,room==null?pos:room.pump(),a));
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT || key==org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT){
            step(key==org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT?-1:1);
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override protected void init(){
        x=(width-W)/2;y=(height-H)/2;
        left=addRenderableWidget(new Key(15,34,24,Component.literal("←"),"prev",b->step(-1)));
        right=addRenderableWidget(new Key(265,34,24,Component.literal("→"),"next",b->step(1)));
        shutter=addRenderableWidget(new Key(14,178,135,t("hold"),"shutter_tip",b->send(room.has(HOLD)?Action.AUTO:Action.HOLD)));
        test=addRenderableWidget(new Key(155,178,135,t("test"),"test_tip",b->send(Action.DRILL)));
        buttons();
        send(Action.READ);
    }
    @Override public void tick(){
        var p=minecraft.player;
        if(p==null || !p.isAlive() || p.isSpectator() || p.isPassenger() || !p.canInteractWithBlock(pos,0)
            || !p.level().getBlockState(pos).is(Bellwake.CONSOLE.get())){onClose();return;}
        if(++age%10==0)send(Action.READ);
        if(age>40)update(List.of(),false);
    }
    private BellPanel panel(GuiGraphics g){return new BellPanel(new Visor.Surface(g,font),g::fill,font::width);}
    private final class Key extends Button {
        boolean selected;
        Key(int dx,int dy,int w,Component text,String tip,OnPress action){
            super(x+dx,y+dy,w,20,text,action,DEFAULT_NARRATION);
            setTooltip(Tooltip.create(t(tip)));
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            panel(g).action(getX(),getY(),width,getMessage().getString(),selected,active,isHoveredOrFocused());
        }
    }
    private String state(){
        if(!linked)return s("scan");
        if(room==null)return s("missing");
        if(!room.has(SURVEYED))return s("survey");
        if(!room.has(READY))return s("waiting");
        if(room.has(DRILL))return s("drill");
        return switch(room.fault()){
            case OPEN->s("open");
            case LEAK->s("leak");
            case CRACK->s("crack");
            case PATCH->s("patch",room.seconds());
            case HELD,HELD_LEAK->s("held");
            case SOUND->s(room.wet()==0?"sound":"draining");
        };
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){
        g.fill(0,0,width,height,0x9c031219);
        var b=panel(g);
        boolean live=room!=null && room.has(READY);
        int danger=0;
        for(var r:rooms)if(r.alarm())danger++;
        b.console(x,y,title.getString(),danger==0?s("pump"):s("alerts",danger),
            !live?"—":room.rpm()>0?room.rpm()+" RPM":s("local"),live);
        b.rim(x+42,y+34,220,20,0x10141a,0x86683f,0x071a20);
        String where=room==null?s("offline"):s("room."+room.name())+"   "+(rooms.indexOf(room)+1)+" / "+rooms.size();
        b.label(where,x+152,y+40,208,room!=null && room.alarm()?ALERT:LIGHT);
        float flood=live?room.wet()/(float)Math.max(1,room.capacity()):0;
        int integrity=live?room.integrity():0;
        int percent=live?(room.wet()*100+Math.max(1,room.capacity())-1)/Math.max(1,room.capacity()):0;
        b.gauge(x+57,y+97,s("atm"),live?Pressure.atm(room.pressure())+" atm":"—",
            live?(room.pressure()-10)/1800f:0,live && room.pressure()>10);
        b.gauge(x+152,y+97,s("water"),live?percent+"%":"—",flood,flood>0);
        b.gauge(x+247,y+97,s("hull"),live?integrity+"%":"—",integrity/100f,live && integrity<100);
        int ink=!live || room.has(DRILL)?GOLD:room.alarm()?ALERT:integrity<100?GOLD:MINT;
        b.rim(x+14,y+131,276,43,0x141316,0x8a6d45,0x06181e);
        b.label(state(),x+152,y+136,260,ink);
        String hint=!live?s("link"):s(room.fault()==Fault.SOUND?"pump_at":"fault_at",room.locus().toShortString());
        b.label(hint,x+152,y+148,264,LIGHT);
        String blinds=!live?s("range",RANGE):room.shutters()==0?s("none"):
            s(room.moving()>0?"drive":"shutters",room.shut(),room.shutters());
        if(live && room.reserve()>=0){
            b.label(blinds,x+91,y+160,143,FAINT);
            b.rect(x+166,y+159,1,10,0x685437);
            String key=room.has(BRAKED)?"brake":room.has(BACKUP)?"backup":"reserve";
            b.label(s(key,room.reserve()),x+226,y+160,111,
                room.has(BRAKED)?GOLD:room.reserve()==0?ALERT:MINT);
        }else b.label(blinds,x+152,y+160,264,FAINT);
    }
}
