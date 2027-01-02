package bellwake;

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

/** A service panel at the dock and a separate guarded control for cutting the cable. */
final class EquipmentScreen extends Screen {
    private static final Action[] USE={Action.TOGGLE,Action.PING,Action.OPEN,Action.BLOW,
        Action.CONNECT,Action.GRAB,Action.LAND,Action.TEST,Action.SHIFT};
    private final BlockPos anchor;
    private final BellScreen parent;
    private final Control[] tabs=new Control[4];
    private final Control[] controls=new Control[COUNT];
    private Control cargo,refill,coupling;
    private InteractionHand sourceHand;
    private final Control[] shortcuts=new Control[3];
    private int page;
    private DivingBell cabin;
    private int left,top,confirmTicks;
    private boolean docked,pilot;
    private BellEquipment gear;

    private static Component text(String key){return Component.translatable("bellwake.gear."+key);}
    EquipmentScreen(BlockPos anchor,BellScreen parent){
        super(text(parent==null?"console":"title"));
        this.anchor=anchor.immutable();
        this.parent=parent;
    }
    @Override public boolean isPauseScreen(){return false;}
    private boolean aboard(){return parent==null;}
    private BellPanel panel(GuiGraphics g){
        return new BellPanel(new Visor.Surface(g,font),g::fill,font::width);
    }
    @Override protected void init(){
        left=(width-BellPanel.W)/2;
        top=(height-BellPanel.H)/2;
        for(int i=0;i<tabs.length;i++){
            int n=i;
            tabs[i]=addRenderableWidget(new Control(10+72*i,29,68,"page"+i,b->page(n)));
        }
        for(int i=0;i<COUNT;i++){
            int slot=i;
            controls[i]=addRenderableWidget(new Control(206,BellPanel.rowY(i)+5,BellPanel.ROW_BUTTON,"fit",b->choose(slot)));
        }
        coupling=addRenderableWidget(new Control(206,57,BellPanel.ROW_BUTTON,"fit",b->operateRelease()));
        if(aboard()){
            for(int i=0;i<shortcuts.length;i++){
                int n=i;
                shortcuts[i]=addRenderableWidget(new Control(BellPanel.tabX(i),162,BellPanel.TAB_WIDTH,"missing",b->choose(n)));
            }
            refill=addRenderableWidget(new Control(125,188,104,"refill",b->send(Action.REFILL,sourceHand.ordinal())));
        }else cargo=addRenderableWidget(new Control(11,188,84,"open",b->send(Action.OPEN,LOCKER)));
        addRenderableWidget(new Control(233,188,60,aboard()?"close":"back",b->minecraft.setScreen(parent)));
        tick();
    }
    private void page(int selected){
        confirmTicks=0;
        page=selected;
        setFocused(tabs[page]);
        tick();
    }
    @Override public void tick(){
        var p=minecraft.player;
        if(p==null || !p.isAlive() || p.isSpectator()){
            onClose();return;
        }
        gear=p.level().hasChunkAt(anchor) && p.level().getBlockEntity(anchor) instanceof BellWinch.Drive drive?drive.gear:null;
        boolean free=aboard() && p.getVehicle() instanceof DivingBell b && b.released();
        if(gear==null && !free){onClose();return;}
        if(free)page=3;
        for(int i=0;i<tabs.length;i++)tabs[i].active=!free || i==3;
        coupling.visible=page==3 && !free;
        if(aboard()){
            if(!(p.getVehicle() instanceof DivingBell bell) || !bell.anchor().equals(anchor)){onClose();return;}
            cabin=bell;
            docked=bell.docked();
            pilot=bell.getFirstPassenger()==p;
            sourceHand=DivingBell.tankAir(p,InteractionHand.MAIN_HAND)>0?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND;
            int seconds=bell.refillAmount(p,sourceHand);
            refill.active=seconds>0;
            refill.setMessage(seconds>0?Component.translatable("bellwake.gear.transfer",seconds):
                text(bell.air()>=DivingBell.CAPACITY?"air_full":"refill"));
            refill.setTooltip(Tooltip.create(seconds>0?
                Component.translatable(sourceHand==InteractionHand.MAIN_HAND?"bellwake.gear.main_air":"bellwake.gear.off_air",
                    DivingBell.tankAir(p,sourceHand)-seconds):text("help_refill")));
            if(free){
                for(var c:controls)c.visible=false;
                for(var c:shortcuts)c.visible=false;
                coupling.visible=pilot && bell.rescue.canCatch();
                coupling.active=coupling.visible;
                coupling.setMessage(text("rehook"));
                coupling.setTooltip(Tooltip.create(text("rehook_tip")));
                confirmTicks=0;
                return;
            }
        }else{
            if(!p.canInteractWithBlock(anchor,0)){onClose();return;}
            docked=!p.level().getEntitiesOfClass(DivingBell.class,new AABB(anchor.below(2)).inflate(5),
                b->b.anchor().equals(anchor) && b.docked()).isEmpty();
            cargo.active=docked && gear.has(LOCKER);
        }
        if(confirmTicks>0 && (!pilot || docked || !gear.has(BALLAST)))confirmTicks=0;
        if(confirmTicks>0)confirmTicks--;
        if(aboard()){
            coupling.active=pilot && gear.charged() && cabin.cable()>.001 && cabin.getY()<p.level().getSeaLevel()-.25;
            coupling.setMessage(text(!pilot?"pilot":confirmTicks>0?"cut_confirm":"cut"));
        }else{
            coupling.active=docked && p.mayBuild() && (gear.coupling || p.getInventory().contains(Bellwake.COUPLING.toStack()));
            coupling.setMessage(text(gear.coupling?"remove":"fit"));
        }
        coupling.setTooltip(Tooltip.create(text(aboard()?"cut_tip":"pin_tip")));
        for(int i=0;i<COUNT;i++){
            var button=controls[i];
            button.visible=i/4==page;
            boolean installed=gear.has(i);
            boolean enabled=installed;
            String key;
            if(!aboard()){
                key=installed?"remove":"fit";
                enabled=docked && p.mayBuild() && (installed || p.getInventory().contains(Bellwake.BELL_MODULES.get(i).toStack()));
                if(i==LOCKER && gear.hasCargo())enabled=false;
            }else if(!installed)key="missing";
            else if(!pilot && (i==LIGHT || i==BALLAST || i==CLAW || i==LEGS || i==BLACKOUT || i==DIALS)){key="pilot";enabled=false;}
            else if(i==LIGHT){key=gear.lit()?"off":"on";enabled=gear.powered();}
            else if(i==SONAR){key="ping";enabled=gear.powered() && gear.cooldown()==0;}
            else if(i==LOCKER)key="open";
            else if(i==HOSE){
                boolean linked=cabin.rig.linked(p);
                key=linked?"detach":"attach";
                enabled=linked || Diving.suit(p)!=null && cabin.rig.feeding() && hoseFree();
            }else if(i==CLAW){
                key="grab";
                enabled=!gear.freight && gear.powered() && gear.has(LOCKER) && cabin.stationary() && cabin.rig.stroke()==0;
            }else if(i==LEGS)key=gear.autoLand()?"stow":"deploy";
            else if(i==BLACKOUT){key="test";enabled=gear.powered() && !gear.red();}
            else if(i==DIALS){
                key=cabin.running() || cabin.state()==DivingBell.NO_POWER?"stop":"shift";
                enabled=cabin.state()!=DivingBell.EMERGENCY && cabin.rig.stroke()==0;
            }else{
                enabled=!docked && gear.percent()==100;
                key=confirmTicks>0?"confirm":"blow";
            }
            button.active=enabled;
            button.setMessage(text(key));
            if(button.visible || page==2 && i<3){
                Component tip=text("help"+i);
                if(!enabled){
                    Component why=!aboard() && !docked?text("dock"):key.equals("pilot")?text("pilot"):
                        !installed && aboard()?text("fit_dock"):Component.literal(status(i));
                    tip=why.copy().append("\n").append(tip);
                }
                button.setTooltip(Tooltip.create(tip));
            }
        }
        if(aboard())for(int i=0;i<3;i++){
            shortcuts[i].visible=page==2 && gear.has(DIALS);
            shortcuts[i].active=controls[i].active;
            shortcuts[i].setMessage(i==LIGHT && controls[i].active?text(gear.lit()?"lights_off":"lights_on"):controls[i].getMessage());
            shortcuts[i].setTooltip(controls[i].getTooltip());
        }
    }
    private void operateRelease(){
        if(!aboard()){send(gear.coupling?Action.REMOVE_COUPLING:Action.FIT_COUPLING,BALLAST);return;}
        if(cabin.released()){
            if(pilot && cabin.rescue.canCatch())send(Action.REATTACH,BALLAST);
            return;
        }
        if(confirmTicks==0){confirmTicks=60;return;}
        confirmTicks=0;
        send(Action.RELEASE,BALLAST);
    }
    private void choose(int slot){
        if(aboard() && slot==BALLAST && confirmTicks==0){confirmTicks=60;return;}
        confirmTicks=0;
        send(aboard()?USE[slot]:gear.has(slot)?Action.REMOVE:Action.FIT,slot);
    }
    private void send(Action action,int slot){
        if(action==Action.PING || action==Action.OPEN || action==Action.BLOW || action==Action.GRAB ||
            action==Action.CONNECT || action==Action.RELEASE || action==Action.REATTACH)onClose();
        PacketDistributor.sendToServer(new Signals.Equipment(anchor,action,slot));
    }
    private boolean hoseFree(){return cabin.rig.diver(0)<0 || cabin.rig.diver(1)<0;}
    private String status(int i){
        if(!gear.has(i))return text(aboard()?"fit_dock":!docked?"dock_first":controls[i].active?"ready":"install").getString();
        if(i==BALLAST){
            String condition=gear.percent()==100?(docked?"inactive":confirmTicks>0?"verify":"charged"):
                !docked?"dock_charge":!gear.powered()?"idle":!minecraft.level.getBlockState(anchor.above()).isAir()?"blocked_inlet":"wait";
            return gear.percent()+"%  "+text(condition).getString();
        }
        if(gear.freight && (i==LOCKER || i==CLAW))
            return text(docked && !aboard()?"release_case":"freight").getString();
        return switch(i){
            case LIGHT -> text(!gear.powered()?"switched":gear.lit()?"light":"dark").getString();
            case SONAR -> !gear.powered()?text("idle").getString():gear.cooldown()>0?
                text("scan").getString()+" "+((gear.cooldown()+19)/20)+" s":text("range").getString();
            case LOCKER -> text(!aboard() && gear.hasCargo()?"unload":"locker").getString();
            case HOSE -> !aboard()?text("hose").getString():cabin.rig.linked(minecraft.player)?
                text(cabin.rig.feeding()?"connected":"intake").getString():Diving.suit(minecraft.player)==null?
                text("suit").getString():text(!hoseFree()?"full":cabin.rig.feeding()?"hose":"intake").getString();
            case CLAW -> text(!gear.has(LOCKER)?"need_locker":!aboard()?"reach":cabin.rig.stroke()!=0?
                "hauling":!cabin.stationary()?"brake":!gear.powered()?"idle":"reach").getString();
            case LEGS -> text(!gear.autoLand()?"manual":aboard() && cabin.rig.feet()!=0?"landed":"automatic").getString();
            case BLACKOUT -> text(gear.red()?"red":"standby").getString();
            case DIALS -> aboard()?Component.translatable("bellwake.bell.state."+cabin.state()).getString():text("stored").getString();
            default -> throw new IllegalArgumentException("Unknown module "+i);
        };
    }
    private int statusColor(int slot){
        if(!gear.has(slot))return BellPanel.FAINT;
        return switch(slot){
            case LIGHT -> !gear.powered()?BellPanel.ALERT:gear.lit()?BellPanel.GOLD:BellPanel.FAINT;
            case SONAR -> !gear.powered()?BellPanel.ALERT:gear.cooldown()>0?BellPanel.GOLD:BellPanel.MINT;
            case BLACKOUT -> gear.red()?BellPanel.ALERT:BellPanel.MINT;
            case BALLAST -> confirmTicks>0?BellPanel.ALERT:gear.percent()<100?BellPanel.GOLD:BellPanel.MINT;
            default -> controls[slot].active?BellPanel.MINT:BellPanel.GOLD;
        };
    }
    private void rescuePage(GuiGraphics g,BellPanel ui,boolean free){
        String line=free?"free":gear.coupling?"pin_ready":"pin_missing";
        var item=Bellwake.COUPLING.toStack();
        ui.gearRow(left+10,top+52,item.getHoverName().getString(),text(line).getString(),
            free?BellPanel.ALERT:gear.coupling?BellPanel.MINT:BellPanel.FAINT,-1);
        g.renderItem(item,left+19,top+59);
        int charge=free?0:gear.percent();
        ui.rim(left+12,top+87,280,95,0x0a1619,0x85603d,0x07191d);
        String state=free?Component.translatable(cabin.rescue.statusKey()).getString():
            !gear.has(BALLAST)?text("need_ballast").getString():text("ballast_level").getString()+"  "+charge+"%";
        ui.label(state,left+152,top+94,258,free?BellPanel.ALERT:BellPanel.GOLD);
        for(int i=0;i<25;i++)ui.rect(left+28+10*i,top+107,8,6,i*4<charge?BellPanel.MINT:0x293c42);
        String key=free?switch(cabin.state()){
            case BellRescue.FLOATING -> cabin.rescue.orphan()?"rescue_lost":"rescue_surface";
            case BellRescue.SNAGGED -> "rescue_blocked";
            case BellRescue.EQUALIZING -> "rescue_lock";
            default -> "rescue_free";
        }:!aboard()?"rescue_fit":confirmTicks>0?"rescue_check":"rescue_help";
        for(int i=0;i<3;i++)ui.label(text(key+i).getString(),left+152,top+124+17*i,266,
            i==0 && confirmTicks>0?BellPanel.ALERT:i==2?BellPanel.GOLD:BellPanel.LIGHT);
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){
        boolean free=cabin!=null && cabin.released();
        if(gear==null && !free)return;
        g.fill(0,0,width,height,0x99031219);
        var ui=panel(g);
        String role=aboard()?(pilot?"captain":"passenger"):(docked?"moored":"away");
        boolean powered=!free && gear.powered();
        ui.console(left,top,title.getString(),text(role).getString(),
            powered?Math.max(1,Math.round(Math.abs(gear.speed())))+" rpm":text("idle").getString(),powered);
        if(page==3)rescuePage(g,ui,free);
        for(int i=4*page;i<Math.min(COUNT,4*page+4);i++){
            int y=top+BellPanel.rowY(i);
            ItemStack icon=Bellwake.BELL_MODULES.get(i).toStack();
            int ink=statusColor(i);
            ui.gearRow(left+10,y,icon.getHoverName().getString(),status(i),ink,
                i==BALLAST && gear.has(i)?gear.percent():-1);
            g.pose().pushPose();
            g.pose().translate(left+17,y+5,0);
            g.pose().scale(1.25f,1.25f,1);
            g.renderItem(icon,0,0);
            g.pose().popPose();
        }
        if(page==2){
            if(aboard() && gear.has(DIALS)){
                var depth=Pressure.read(minecraft.player,null);
                float rpm=Math.abs(gear.speed());
                ui.gauge(left+56,top+119,text("depth").getString(),depth.depth()+" m",depth.depth()/(float)depth.limit(),depth.near());
                ui.gauge(left+152,top+119,text("air").getString(),cabin.air()+" s",cabin.air()/(float)DivingBell.CAPACITY,cabin.air()<20);
                ui.gauge(left+248,top+119,text("rpm").getString(),Math.round(rpm)+" rpm",rpm/256f,!gear.powered());
                ui.label(depth.atmosphere()+"   /   "+(int)cabin.cable()+" m "+text("line").getString(),left+152,top+152,252,BellPanel.GOLD);
            }else{
                ui.label(text("hint1").getString(),left+152,top+107,265,BellPanel.GOLD);
                ui.label(text(gear.has(DIALS)?"board":"hint2").getString(),left+152,top+127,265,BellPanel.LIGHT);
                ui.label(text("hint3").getString(),left+152,top+140,265,BellPanel.LIGHT);
            }
        }
        if(aboard())ui.reserve(left,top,text("air_short").getString(),cabin.air());
        else ui.label(docked?Component.translatable("bellwake.gear.fitted",Integer.bitCount(gear.mask()),COUNT).getString():
            text("dock_first").getString(),left+164,top+194,130,docked?BellPanel.MINT:BellPanel.GOLD);
    }
    private final class Control extends Button {
        Control(int x,int y,int w,String label,OnPress press){
            super(left+x,top+y,w,20,text(label),press,DEFAULT_NARRATION);
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            var ui=panel(g);
            String label=getMessage().getString();
            boolean focus=active && isHoveredOrFocused();
            for(int i=0;i<tabs.length;i++)if(this==tabs[i]){
                ui.action(getX(),getY(),width,label,page==i,active,focus);
                return;
            }
            if(aboard() && active && this==controls[LIGHT]){
                ui.switchButton(getX(),getY(),label,gear.lit(),focus);
            }else if(aboard() && active && this==coupling && cabin.released()){
                ui.action(getX(),getY(),width,label,true,true,focus);
            }else if(aboard() && active && (this==controls[BALLAST] || this==coupling)){
                ui.emergency(getX(),getY(),label,confirmTicks>0,focus);
            }else ui.action(getX(),getY(),width,label,this==refill,active,focus);
        }
    }
}
