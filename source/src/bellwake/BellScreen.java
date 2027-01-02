package bellwake;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.neoforge.network.PacketDistributor;

final class BellScreen extends Screen {
    private final BlockPos pos;
    private BellFinish current,preview;
    private Button apply;
    private int left,top;

    private static Component text(String key){return Component.translatable("bellwake.bell."+key);}
    private BellScreen(BlockPos pos,BellFinish finish){
        super(text("title"));
        this.pos=pos.immutable();
        current=preview=finish;
    }
    static void open(BlockPos pos,BellFinish finish){
        var mc=Minecraft.getInstance();
        if(mc.screen==null && mc.player!=null && !mc.player.isSpectator() && !mc.player.isPassenger())
            mc.setScreen(new EquipmentScreen(pos,new BellScreen(pos,finish)));
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public boolean keyPressed(int key,int scan,int mods){
        return shortcut(InputConstants.getKey(key,scan)) || super.keyPressed(key,scan,mods);
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button>=2 && shortcut(InputConstants.Type.MOUSE.getOrCreate(button)))return true;
        return super.mouseClicked(x,y,button);
    }
    private boolean shortcut(InputConstants.Key press){
        if(BellGuide.shortcut(Visor.EQUIPMENT,press)){minecraft.setScreen(new EquipmentScreen(pos,this));return true;}
        if(BellGuide.shortcut(Visor.KEY,press)){send(Signals.Winch.CONTROL);return true;}
        return false;
    }
    @Override protected void init(){
        left=(width-BellPanel.W)/2;
        top=(height-BellPanel.H)/2;
        for(var finish:BellFinish.values())addRenderableWidget(new Option(finish));
        var back=addRenderableWidget(new Action(232,60,"upgrades",b->minecraft.setScreen(new EquipmentScreen(pos,this))));
        back.setTooltip(Tooltip.create(Component.literal(BellGuide.title(Visor.EQUIPMENT,text("upgrades").getString()))));
        var control=addRenderableWidget(new Action(10,108,"control",b->send(Signals.Winch.CONTROL)));
        control.setTooltip(Tooltip.create(text("operate")));
        addRenderableWidget(new Action(124,70,"close",b->onClose()));
        apply=addRenderableWidget(new Action(198,96,"apply",b->send(preview.ordinal())));
        tick();
    }
    @Override public void tick(){
        var p=minecraft.player;
        if(p==null || !p.isAlive() || p.isSpectator() || !p.canInteractWithBlock(pos,0)){onClose();return;}
        var state=p.level().getBlockState(pos);
        if(!(state.getBlock() instanceof BellWinch)){onClose();return;}
        current=state.getValue(BellWinch.FINISH);
        apply.active=p.mayBuild() && preview!=current;
    }
    private void send(int choice){
        PacketDistributor.sendToServer(new Signals.Winch(pos,choice));
        onClose();
    }
    private BellPanel panel(GuiGraphics g){
        return new BellPanel(new Visor.Surface(g,font),g::fill,font::width);
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){
        g.fill(0,0,width,height,0x99031219);
        panel(g).plate(left,top,title.getString(),preview.getSerializedName(),preview.label().getString(),
            text(preview==current?"current":"preview").getString(),preview==current);
    }
    private final class Option extends Button {
        private final BellFinish finish;
        Option(BellFinish f){
            super(left+124+58*(f.ordinal()%3),top+27+54*(f.ordinal()/3),56,51,f.label(),
                b->{preview=f;BellScreen.this.tick();},DEFAULT_NARRATION);
            finish=f;
            setTooltip(Tooltip.create(f.label()));
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            panel(g).option(getX(),getY(),finish.ordinal(),finish.getSerializedName(),
                finish==current,finish==preview,isHoveredOrFocused());
        }
        @Override protected MutableComponent createNarrationMessage(){
            var name=super.createNarrationMessage();
            if(finish==current || finish==preview)name.append(", ").append(text(finish==current?"current":"preview"));
            return name;
        }
    }
    private final class Action extends Button {
        Action(int x,int w,String key,OnPress press){
            super(left+x,top+(key.equals("upgrades")?5:190),w,20,Component.literal(BellGuide.title(
                key.equals("control")?Visor.KEY:null,text(key).getString())),press,DEFAULT_NARRATION);
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            panel(g).action(getX(),getY(),width,getMessage().getString(),this==apply,active,active&&isHoveredOrFocused());
        }
    }
}
