package bellwake;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class SoundPanel extends Screen {

    private final Screen parent;
    private boolean dirty;
    private int left,top;
    private static Component text(String key){return Component.translatable("bellwake.mix."+key);}
    SoundPanel(Screen parent){super(text("title"));this.parent=parent;}

    record Slot(int x,int y,int width){}
    static Slot slot(int width,int height,List<? extends GuiEventListener> widgets,boolean terra){
        // Leave the bottom right row for Terra even when its listener runs second.
        for(int w:new int[]{112,30})for(boolean right:new boolean[]{true,false}){
            int x=right?width-6-w:6;
            if(x<6 || x+w>width-6)continue;
            for(int y=height-26-(terra && right?24:0);y>=6;y-=24){
                if(y<42 && x<width/2+64 && x+w>width/2-64)continue;
                boolean free=true;
                for(var target:widgets)if(target instanceof AbstractWidget a && a.visible
                    && x<a.getRight()+3 && x+w+3>a.getX() && y<a.getBottom()+3 && y+23>a.getY()){
                    free=false;break;
                }
                if(free)return new Slot(x,y,w);
            }
        }
        return null;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void pause(ScreenEvent.Init.Post event){
        if(!(event.getScreen() instanceof PauseScreen menu) || !menu.showsPauseMenu())return;
        var spot=slot(menu.width,menu.height,event.getListenersList(),ModList.get().isLoaded("terra") || ModList.get().isLoaded("descent"));
        if(spot==null)return;
        Button shortcut=new Button(spot.x,spot.y,spot.width,20,text(spot.width==30?"short":"title"),
            b->Minecraft.getInstance().setScreen(new SoundPanel(menu)),supplier->supplier.get()){
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
                var font=Minecraft.getInstance().font;
                new BellPanel(new Visor.Surface(g,font),g::fill,font::width)
                    .action(getX(),getY(),getWidth(),getMessage().getString(),true,true,isHoveredOrFocused());
            }
        };
        shortcut.setTooltip(Tooltip.create(text("help")));
        event.addListener(shortcut);
    }
    @Override protected void init(){
        left=(width-BellPanel.W)/2;top=(height-BellPanel.H)/2;
        for(var group:SoundMix.values()){
            int i=group.ordinal()-1;
            addRenderableWidget(new Fader(left+11+(i<0?0:i%2*143),top+28+(i<0?0:1+i/2)*22,group));
        }
        addRenderableWidget(Button.builder(text("reset"),b->{
            for(var group:SoundMix.values())group.set(100);
            dirty=true;rebuildWidgets();
        }).bounds(left+11,top+188,139,20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),b->onClose())
            .bounds(left+154,top+188,139,20).build());
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public void removed(){
        if(dirty && SoundMix.SPEC.isLoaded()){SoundMix.SPEC.save();dirty=false;}
    }
    private BellPanel panel(GuiGraphics g){return new BellPanel(new Visor.Surface(g,font),g::fill,font::width);}
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){
        g.fill(0,0,width,height,0xb0041018);
        var ui=panel(g);
        ui.frame(left,top,title.getString());
    }
    private final class Fader extends AbstractSliderButton {
        private final SoundMix group;
        Fader(int x,int y,SoundMix group){
            super(x,y,group==SoundMix.MASTER?282:139,21,Component.empty(),group.level()/100.);
            this.group=group;
            updateMessage();
            setTooltip(Tooltip.create(text(group.key()+"_tip")));
            setTooltipDelay(java.time.Duration.ofMillis(500));
        }
        @Override protected void applyValue(){
            group.set((int)Math.round(100*value));
            dirty=true;
        }
        @Override protected void updateMessage(){
            setMessage(text(group.key()).copy().append(" "+Math.round(100*value)+"%"));
        }
        @Override public void renderWidget(GuiGraphics g,int mx,int my,float partial){
            var ui=panel(g);
            int x=getX(),y=getY();
            ui.rim(x,y,width,height,isHoveredOrFocused()?BellPanel.GOLD:0x506069,0x0c1015,0x12242b);
            ui.label(getMessage().getString(),x+width/2,y+3,width-8,group.level()==0?BellPanel.FAINT:BellPanel.LIGHT);
            int w=(int)Math.round((width-8)*value);
            ui.rect(x+4,y+14,width-8,3,0x040e15);
            if(w>0)ui.rect(x+4,y+14,w,3,group==SoundMix.WARNINGS?BellPanel.ALERT:BellPanel.MINT);
            ui.rim(x+1+w,y+12,6,7,0xffde8b,0x71421b,0xd09847);
        }
    }
}
