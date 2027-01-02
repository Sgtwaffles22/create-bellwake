package bellwake;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import static bellwake.BellPanel.*;
import static bellwake.DockingPanel.*;

final class DockingScreen extends Screen {
    private final BlockPos pos;
    private Signals.Station reading;
    private int x,y,age;
    private static Component text(String key){return Component.translatable("bellwake.panel."+key);}
    private DockingScreen(BlockPos pos){super(text("title"));this.pos=pos.immutable();}
    static void open(BlockPos pos){
        var mc=Minecraft.getInstance();
        if(mc.screen==null)mc.setScreen(new DockingScreen(pos));
    }
    static void receive(Signals.Station v){
        if(Minecraft.getInstance().screen instanceof DockingScreen s && s.pos.equals(v.pos())){
            s.reading=v;
            s.age=0;
        }
    }
    @Override public boolean isPauseScreen(){return false;}
    private void send(Action action){
        if(action!=Action.READ)reading=null;
        PacketDistributor.sendToServer(new Signals.Panel(pos,action));
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        int index=key-org.lwjgl.glfw.GLFW.GLFW_KEY_1;
        if(index<0 || index>2)return super.keyPressed(key,scan,mods);
        if(reading!=null && (reading.flags() & (1<<index))!=0)send(Action.values()[index+1]);
        return true;
    }
    @Override protected void init(){
        x=(width-W)/2;y=(height-H)/2;
        for(var action:Action.values())if(action!=Action.READ)addRenderableWidget(new Key(action));
        send(Action.READ);
    }
    @Override public void tick(){
        var p=minecraft.player;
        if(p==null || !p.isAlive() || p.isSpectator() || p.isPassenger() || !p.canInteractWithBlock(pos,0)
            || !p.level().getBlockState(pos).is(Bellwake.PANEL.get())){onClose();return;}
        if(++age%10==0)send(Action.READ);
        if(age>40)reading=null;
    }
    private BellPanel panel(GuiGraphics g){return new BellPanel(new Visor.Surface(g,font),g::fill,font::width);}
    private final class Key extends Button {
        final int bit;
        Key(Action a){
            super(x+14+(a.ordinal()-1)*93,y+176,90,20,Component.literal("["+a.ordinal()+"] ").append(text(a.name().toLowerCase(java.util.Locale.ROOT))),
                b->send(a),DEFAULT_NARRATION);
            bit=1<<(a.ordinal()-1);
            active=false;
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            active=reading!=null && (reading.flags()&bit)!=0;
            panel(g).action(getX(),getY(),width,getMessage().getString(),bit==CALL,active,isHoveredOrFocused());
        }
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){
        g.fill(0,0,width,height,0x99031219);
        var b=panel(g);
        var r=reading;
        boolean live=r!=null && r.total()>0;
        b.console(x,y,title.getString(),text("station").getString(),live?r.rpm()+" RPM":"—",live && r.rpm()>0);
        String status=r==null?text("scan").getString():text("state."+r.state()).getString();
        int color=!live || r.state()==DivingBell.BLOCKED || r.state()==DockingCollar.OBSTRUCTED || r.state()==DockingCollar.UNPOWERED?
            ALERT:r.state()==DockingCollar.OPEN?MINT:GOLD;
        String[] labels={text("depth").getString(),text("line").getString(),text("air").getString()};
        String[] values=live?new String[]{r.depth()+" m",r.line()+" / "+r.total()+" m",r.air()+" s"}:new String[]{"—","—","—"};
        if(live && r.chamber()>=0 && r.line()>=r.total()-1){
            labels=new String[]{"Bell","Airlock","Station"};
            values=new String[]{Pressure.atm(r.cabin())+" atm",Pressure.atm(r.chamber())+" atm",Pressure.atm(r.room())+" atm"};
        }
        b.station(x,y,status,color,live?r.line():0,live?r.total():1,labels,values,
            text(!live?"link":r.state()==DockingCollar.OPEN?"board":"empty").getString());
    }
}
