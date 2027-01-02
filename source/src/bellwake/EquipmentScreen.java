package bellwake;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;
import static bellwake.BellEquipment.*;
import static bellwake.BellPanel.W;
import static bellwake.BellPanel.H;
import static bellwake.BellPanel.GOLD;
import static bellwake.BellPanel.MINT;
import static bellwake.BellPanel.FAINT;
import static bellwake.BellPanel.ALERT;

/** The same ten positions are used for the service bench and the cabin.
 * Emergency actions have a separate confirmation and never share a hotkey. */
final class EquipmentScreen extends Screen {
    private static final int EXTRA=COUNT;
    private static final int[] ORDER={DIALS,CLAW,SONAR,LOCKER,LIGHT,HOSE,LEGS,BLACKOUT,BALLAST,EXTRA};
    private enum Page { CONTROLS, INSTRUMENTS, SAFETY }
    private final BlockPos anchor;
    private final BellScreen parent;
    private final Control[] grid=new Control[COUNT+1];
    private Control cargo,operate,detail,close,release,blow;
    private DivingBell cabin;
    private BellEquipment gear;
    private boolean pilot,docked,aligned;
    private InteractionHand source;
    private int left,top,confirmTicks,lastKey=-1;
    private Page page=Page.CONTROLS;
    private Action confirm;
    private static Component text(String name,Object... args){return Component.translatable("bellwake.gear."+name,args);}
    private static Component label(String name,Object... args){return BellGuide.text(name,args);}
    EquipmentScreen(BlockPos pos,BellScreen parent){
        super(text(parent==null?"console":"title"));
        anchor=pos.immutable();
        this.parent=parent;
    }
    @Override public boolean isPauseScreen(){return false;}
    private boolean aboard(){return parent==null;}
    private boolean free(){return aboard() && cabin!=null && cabin.released();}
    private BellPanel panel(GuiGraphics g){return new BellPanel(new Visor.Surface(g,font),g::fill,font::width);}
    private ItemStack icon(int slot){
        if(slot!=EXTRA)return Bellwake.BELL_MODULES.get(slot).toStack();
        return aboard()?new ItemStack(com.simibubi.create.AllItems.COPPER_BACKTANK.get()):Bellwake.COUPLING.toStack();
    }
    @Override protected void init(){
        left=(width-W)/2;top=(height-H)/2;
        for(int i=0;i<ORDER.length;i++){
            int slot=ORDER[i];
            grid[slot]=addRenderableWidget(new Control(11+(i%2)*143,56+(i/2)*26,139,slot,b->choose(slot)));
        }
        cargo=addRenderableWidget(new Control(11,188,98,-1,b->send(Action.OPEN,LOCKER)));
        operate=addRenderableWidget(new Control(112,188,68,-1,b->operate()));
        operate.setMessage(Component.literal(BellGuide.title(Visor.KEY,label("operate").getString())));
        operate.setTooltip(Tooltip.create(Component.translatable("bellwake.bell.operate")));
        detail=addRenderableWidget(new Control(aboard()?125:183,188,aboard()?98:62,-1,b->{
            if(aboard())page(page==Page.CONTROLS?Page.INSTRUMENTS:Page.CONTROLS);
            else minecraft.setScreen(parent);
        }));
        close=addRenderableWidget(new Control(aboard()?230:248,188,aboard()?63:45,-1,b->onClose()));
        close.setMessage(text("close"));
        release=addRenderableWidget(new Control(206,62,84,-1,b->emergency(free()?Action.REATTACH:Action.RELEASE)));
        blow=addRenderableWidget(new Control(206,94,84,-1,b->emergency(Action.BLOW)));
        tick();
    }
    private void page(Page next){
        page=next;confirm=null;confirmTicks=0;
        setFocused(null);
        tick();
    }
    @Override public boolean keyPressed(int k,int scan,int modifiers){
        if(k==lastKey && k!=-1)return true;
        if(k==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && page!=Page.CONTROLS && !free()){
            page(Page.CONTROLS);return true;
        }
        if(shortcut(InputConstants.getKey(k,scan))){
            lastKey=k;
            return true;
        }
        return super.keyPressed(k,scan,modifiers);
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button>=2 && shortcut(InputConstants.Type.MOUSE.getOrCreate(button)))return true;
        return super.mouseClicked(x,y,button);
    }
    private boolean shortcut(InputConstants.Key press){
        if(BellGuide.shortcut(Visor.EQUIPMENT,press)){onClose();return true;}
        if(page==Page.SAFETY)return false;
        if(!aboard() && BellGuide.shortcut(Visor.KEY,press)){operate();return true;}
        if(!aboard() && cargo.active && BellGuide.shortcut(Visor.LOCKER,press)){
            send(Action.OPEN,LOCKER);return true;
        }
        if(aboard())for(int slot:ORDER){
            if(BellGuide.shortcut(BellGuide.key(slot),press)){
                if(grid[slot].active)choose(slot);
                return true;
            }
        }
        return false;
    }
    @Override public boolean keyReleased(int k,int scan,int modifiers){
        if(k==lastKey)lastKey=-1;
        return super.keyReleased(k,scan,modifiers);
    }
    @Override public void tick(){
        var p=minecraft.player;
        if(p==null || !p.isAlive() || p.isSpectator()){onClose();return;}
        gear=p.level().hasChunkAt(anchor) && p.level().getBlockEntity(anchor) instanceof BellWinch.Drive drive?drive.gear:null;
        if(aboard()){
            if(!(p.getVehicle() instanceof DivingBell b) || !b.anchor().equals(anchor)){onClose();return;}
            cabin=b;pilot=b.getFirstPassenger()==p;docked=b.docked();
            source=DivingBell.tankAir(p,InteractionHand.MAIN_HAND)>0?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND;
            if(free())page=Page.SAFETY;
            else if(gear==null){onClose();return;}
            else if(page==Page.INSTRUMENTS && !gear.has(DIALS))page=Page.CONTROLS;
            aligned=!free() && !gear.freight && b.rig.stroke()==0 && b.rig.caseBelow()!=null;
        }else{
            if(gear==null || !p.canInteractWithBlock(anchor,0) || p.isPassenger()){onClose();return;}
            docked=!p.level().getEntitiesOfClass(DivingBell.class,new AABB(anchor.below(2)).inflate(5),
                b->b.anchor().equals(anchor) && b.docked()).isEmpty();
        }
        if(confirm!=null && (--confirmTicks<=0 || !pilot || docked || free() || gear.percent()<100))confirm=null;
        boolean normal=page==Page.CONTROLS;
        for(int slot:ORDER){
            var button=grid[slot];
            button.visible=normal;
            if(!free()){
                if(aboard())flight(button,slot);
                else service(button,slot);
            }
        }
        operate.visible=cargo.visible=!aboard();
        cargo.active=!aboard() && docked && gear.has(LOCKER);
        cargo.setMessage(Component.literal(BellGuide.title(Visor.LOCKER,label("locker").getString())));
        detail.visible=!free() && (!aboard() || !normal || gear.has(DIALS));
        detail.setMessage(!aboard()?label("paint"):normal?label("instruments"):text("back"));
        release.visible=page==Page.SAFETY;
        blow.visible=release.visible && !free();
        if(aboard() && !free())grid[EXTRA].setPosition(left+154,top+160);
        if(!release.visible)return;
        release.active=pilot && (free()?cabin.rescue.canCatch():gear.charged() && cabin.cable()>.001 &&
            cabin.getY()<p.level().getSeaLevel()-.25);
        release.setMessage(text(!pilot?"pilot":free()?"rehook":confirm==Action.RELEASE?"cut_confirm":"cut"));
        release.setTooltip(Tooltip.create(text(free()?"rehook_tip":"cut_tip")));
        if(free()){
            // Refill remains available after cable release.
            var refill=grid[EXTRA];
            flight(refill,EXTRA);
            refill.visible=true;
            refill.setPosition(left+125,top+156);
        }else{
            blow.active=pilot && !docked && gear.has(BALLAST) && gear.percent()==100;
            blow.setMessage(text(!pilot?"pilot":confirm==Action.BLOW?"confirm":"blow"));
            blow.setTooltip(Tooltip.create(text("help3")));
        }
    }
    private void service(Control button,int slot){
        var item=icon(slot);
        boolean fitted=slot==EXTRA?gear.coupling:gear.has(slot);
        boolean blocked=slot==LOCKER && gear.hasCargo();
        var p=minecraft.player;
        button.active=docked && p.mayBuild() && !blocked && (fitted || p.getInventory().contains(item));
        var action=!docked?text("away"):blocked?text("unload"):button.active?text(fitted?"remove":"fit"):label("missing");
        button.describe(item.getHoverName(),action,slot==EXTRA?text("pin_tip"):text("help"+slot),fitted?MINT:button.active?GOLD:FAINT);
    }
    private void flight(Control button,int slot){
        if(slot==EXTRA){
            int seconds=cabin.refillAmount(minecraft.player,source);
            button.active=seconds>0;
            button.describe(text("refill"),seconds>0?text("transfer",seconds):
                cabin.air()>=DivingBell.CAPACITY?text("air_full"):label("hold_tank"),text("help_refill"),button.active?MINT:FAINT);
            return;
        }
        var name=label("slot."+slot);
        var help=text("help"+slot);
        boolean fitted=gear.has(slot);
        boolean driver=slot!=LOCKER && slot!=SONAR && slot!=HOSE && slot!=BALLAST;
        boolean live=gear.powered();
        if(slot==BALLAST){
            button.active=true;
            button.describe(name,label("safety"),help,ALERT);
            return;
        }
        if(!fitted && slot!=DIALS || !pilot && driver){
            button.active=false;
            button.describe(name,text(!pilot && driver?"pilot":"missing"),help,FAINT);
            return;
        }
        Component state;
        boolean active=true;
        switch(slot){
            case DIALS -> {
                active=BellGuide.stateAllowsShift(cabin) && cabin.rig.stroke()==0;
                state=active?Component.literal(BellGuide.movement(cabin)):text("hauling");
                help=label("clutch_tip");
            }
            case CLAW -> {
                active=BellGuide.ready(cabin,gear,aligned);
                state=gear.freight?text("freight"):!gear.has(LOCKER)?text("need_locker"):!gear.room(1)?text("packed"):
                    cabin.rig.stroke()!=0?text("hauling"):!live?text("idle"):!active?label("brake"):aligned?label("grab"):text("grab");
            }
            case LIGHT -> {active=live;state=text(!live?"idle":gear.lit()?"off":"on");}
            case SONAR -> {
                active=live && gear.cooldown()==0;
                state=!live?text("idle"):active?text("ping"):label("cooldown",(gear.cooldown()+19)/20);
            }
            case LOCKER -> state=gear.freight && !gear.room(3)?label("space"):text("open");
            case HOSE -> {
                boolean linked=cabin.rig.linked(minecraft.player);
                active=linked || Diving.suit(minecraft.player)!=null && cabin.rig.feeding() &&
                    (cabin.rig.diver(0)<0 || cabin.rig.diver(1)<0);
                state=text(linked?"detach":Diving.suit(minecraft.player)==null?"suit":!cabin.rig.feeding()?"intake":active?"attach":"full");
            }
            case LEGS -> state=text(gear.autoLand()?"stow":"deploy");
            case BLACKOUT -> {active=live && !gear.red();state=text(active?"test":"red");}
            default -> throw new IllegalArgumentException();
        }
        button.active=active;
        button.describe(name,state,help,!active?FAINT:slot==CLAW && aligned || slot==LOCKER && gear.hasCargo()?GOLD:MINT);
    }

    private void operate(){
        PacketDistributor.sendToServer(new Signals.Winch(anchor,Signals.Winch.CONTROL));
        onClose();
    }
    private void choose(int slot){
        if(!aboard()){
            if(slot==EXTRA)send(gear.coupling?Action.REMOVE_COUPLING:Action.FIT_COUPLING,BALLAST);
            else send(gear.has(slot)?Action.REMOVE:Action.FIT,slot);
            return;
        }
        switch(slot){
            case EXTRA -> send(Action.REFILL,source.ordinal());
            case BALLAST -> page(Page.SAFETY);
            case BLACKOUT -> send(Action.TEST,BLACKOUT);
            case LEGS -> send(Action.LAND,LEGS);
            case HOSE -> send(Action.CONNECT,HOSE);
            default -> {
                BellGuide.use(minecraft.player,cabin,slot);
                if(slot!=LIGHT)onClose();
            }
        }
    }
    private void emergency(Action action){
        if(action!=Action.REATTACH && confirm!=action){
            confirm=action;confirmTicks=60;tick();return;
        }
        confirm=null;
        send(action,BALLAST);
    }
    private void send(Action action,int slot){
        if(action==Action.OPEN || action==Action.BLOW || action==Action.CONNECT ||
            action==Action.RELEASE || action==Action.REATTACH)onClose();
        PacketDistributor.sendToServer(new Signals.Equipment(anchor,action,slot));
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){
        if(gear==null && !free())return;
        g.fill(0,0,width,height,0x99031219);
        var ui=panel(g);
        String role=aboard()?(pilot?"captain":"passenger"):(docked?"moored":"away");
        boolean powered=!free() && gear.powered();
        ui.console(left,top,title.getString(),text(role).getString(),
            powered?Math.max(1,Math.round(Math.abs(gear.speed())))+" rpm":text("idle").getString(),powered);
        ui.rim(left+11,top+31,282,21,0x151d20,0x8d6a47,0x071d23);
        if(aboard()){
            var hint=BellGuide.hint(minecraft.player,cabin,gear,aligned);
            var depth=Pressure.read(minecraft.player,null);
            ui.label(depth.depth()+" m",left+39,top+37,48,depth.near()?ALERT:BellPanel.LIGHT);
            ui.rect(left+66,top+35,1,12,0x4e594e);
            ui.label(hint.label(),left+177,top+37,211,hint.ink());
            if(!free() && gear.freight && docked)ui.rect(left+13,top+49,278*gear.unloaded()/100,1,MINT);
            ui.reserve(left,top,text("air_short").getString(),cabin.air());
        }else{
            Component hint=!docked?text("dock_first"):gear.freight && !gear.room(3)?label("space"):
                gear.freight && !gear.powered()?label("paused"):gear.freight && gear.recovery==NO_LOOT?label("retry"):
                gear.freight?label("unloading",gear.unloaded()):
                gear.hasCargo()?label("cargo"):!gear.has(CLAW) || !gear.has(LOCKER)?label("kit"):
                text("fitted",Integer.bitCount(gear.mask()),COUNT);
            ui.label(hint.getString(),left+152,top+37,271,docked?MINT:GOLD);
        }
        if(page==Page.SAFETY)safety(ui);
        if(page==Page.INSTRUMENTS && !free()){
            var depth=Pressure.read(minecraft.player,null);
            float rpm=Math.abs(gear.speed());
            ui.gauge(left+56,top+105,text("depth").getString(),depth.depth()+" m",depth.depth()/(float)depth.limit(),depth.near());
            ui.gauge(left+152,top+105,text("air").getString(),cabin.air()+" s",cabin.air()/(float)DivingBell.CAPACITY,cabin.air()<20);
            ui.gauge(left+248,top+105,text("rpm").getString(),Math.round(rpm)+" rpm",rpm/256f,!gear.powered());
            ui.label(depth.atmosphere()+"   /   "+(int)cabin.cable()+" m "+text("line").getString(),left+152,top+151,252,GOLD);
            ui.label(label("cabin",Pressure.atm(cabin.cabinAtm())).getString(),left+152,top+167,252,MINT);
        }
    }
    private void safety(BellPanel ui){
        boolean free=free();
        int charge=free?0:gear.percent();
        String pin=text(free?"free":gear.coupling?"pin_ready":"pin_missing").getString();
        ui.label(label("coupling",pin).getString(),left+108,top+68,178,free?ALERT:GOLD);
        if(!free){
            ui.label(!gear.has(BALLAST)?text("need_ballast").getString():text("ballast_level").getString()+"  "+charge+"%",
                left+108,top+95,178,charge==100?MINT:GOLD);
            for(int i=0;i<25;i++)ui.rect(left+24+7*i,top+107,5,5,i*4<charge?MINT:0x293c42);
        }
        int y=top+(free?94:125);
        String key=free?switch(cabin.state()){
            case BellRescue.FLOATING -> cabin.rescue.orphan()?"rescue_lost":"rescue_surface";
            case BellRescue.SNAGGED -> "rescue_blocked";
            case BellRescue.EQUALIZING -> "rescue_lock";
            default -> "rescue_free";
        }:confirm==Action.RELEASE?"rescue_check":confirm==Action.BLOW?"rise_check":"rescue_help";
        for(int i=0;i<3;i++)ui.label(text(key+i).getString(),left+152,y+17*i,266,
            i==0 && confirm!=null?ALERT:i==2?GOLD:BellPanel.LIGHT);
    }
    private final class Control extends Button {
        private final int slot;
        private Component name,state;
        private int ink;
        private final ItemStack item;
        Control(int x,int y,int w,int slot,OnPress press){
            super(left+x,top+y,w,slot<0?20:24,Component.empty(),press,DEFAULT_NARRATION);
            this.slot=slot;
            item=slot<0?ItemStack.EMPTY:icon(slot);
        }
        void describe(Component name,Component state,Component help,int ink){
            this.name=name;this.state=state;this.ink=ink;
            var caption=Component.literal(BellGuide.title(aboard() && active?BellGuide.key(slot):null,name.getString())).append("  ").append(state);
            setMessage(caption);
            setTooltip(Tooltip.create(caption.copy().append("\n").append(help)));
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            var ui=panel(g);
            boolean focus=active && isHoveredOrFocused();
            int x=getX(),y=getY();
            if(slot<0){
                if(active && (this==release || this==blow) && !free())
                    ui.emergency(x,y,getMessage().getString(),confirm==(this==release?Action.RELEASE:Action.BLOW),focus);
                else ui.action(x,y,width,getMessage().getString(),this==detail,active,focus);
                return;
            }
            if(name==null)return;
            ui.rim(x,y,width,height,focus?GOLD:0x746956,0x121518,focus?0x304649:active?0x1c3037:0x1c252a);
            ui.rect(x+3,y+3,2,18,ink);
            g.renderItem(item,x+7,y+4);
            var cap=aboard()?BellGuide.key(slot):null;
            boolean key=cap!=null && !cap.isUnbound() && active;
            int end=x+width-5;
            if(key){
                String value=BellGuide.keyName(cap);
                int w=Math.clamp(font.width(value)+8,16,53);
                ui.rim(end-w,y+5,w,14,0xffdb88,0x774b23,0xd5a352);
                ui.label(value,end-w/2,y+8,w-3,0xff302019);
                end-=w+3;
            }
            var face=new Visor.Surface(g,font);
            face.text(name.getString(),x+27,y+3,end-x-27,8,active?BellPanel.LIGHT:FAINT);
            face.text(state.getString(),x+27,y+13,end-x-27,8,ink);
        }
    }
}
