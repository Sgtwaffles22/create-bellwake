package bellwake;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.network.PacketDistributor;
import static bellwake.BellEquipment.*;
import static bellwake.BellPanel.GOLD;
import static bellwake.BellPanel.MINT;
import static bellwake.BellPanel.FAINT;
import static bellwake.BellPanel.ALERT;

/** Read-only guidance. A key sends the same request as the matching control.
 * The server owns the claw trace, movement, inventory, and delivery. */
final class BellGuide {
    private BellGuide(){}
    static Component text(String name,Object... args){return Component.translatable("bellwake.guide."+name,args);}
    private static String say(String name,Object... args){return text(name,args).getString();}
    static KeyMapping key(int slot){
        return switch(slot){
            case DIALS -> Visor.KEY;
            case LIGHT -> Visor.LAMP;
            case LOCKER -> Visor.LOCKER;
            case CLAW -> Visor.SALVAGE;
            case SONAR -> Visor.RADAR;
            default -> null;
        };
    }
    // Punctuation is almost indistinguishable at the smallest HUD scale.
    static String keyName(KeyMapping k){
        var key=k.getKey();
        return switch(key.getName()){
            case "key.keyboard.comma","key.keyboard.period","key.keyboard.semicolon" ->
                k.getKeyModifier().getCombinedName(key,()->text("key."+key.getName().substring("key.keyboard.".length()))).getString();
            default -> k.getTranslatedKeyMessage().getString();
        };
    }
    static boolean shortcut(KeyMapping k,com.mojang.blaze3d.platform.InputConstants.Key press){
        return k!=null && !k.isUnbound() && k.isActiveAndMatches(press);
    }
    static String title(KeyMapping k,String label){
        return k==null || k.isUnbound()?label:"["+keyName(k)+"] "+label;
    }
    static void atWinch(Minecraft mc,LocalPlayer p,KeyMapping button){
        if(!(mc.hitResult instanceof BlockHitResult hit) || hit.getType()!=HitResult.Type.BLOCK)return;
        var pos=hit.getBlockPos();
        if(!p.canInteractWithBlock(pos,0) || !(p.level().getBlockEntity(pos) instanceof BellWinch.Drive drive))return;
        if(button==Visor.EQUIPMENT)BellScreen.open(pos,drive.getBlockState().getValue(BellWinch.FINISH));
        else if(button==Visor.KEY)PacketDistributor.sendToServer(new Signals.Winch(pos,Signals.Winch.CONTROL));
        else if(!drive.gear.has(LOCKER))p.displayClientMessage(text("locker_missing"),true);
        else PacketDistributor.sendToServer(new Signals.Equipment(pos,Action.OPEN,LOCKER));
    }
    static void use(LocalPlayer p,DivingBell bell,int slot){
        var gear=bell.equipment();
        boolean pilot=p==bell.getFirstPassenger();
        if(p.getVehicle()!=bell || !p.isAlive() || p.isSpectator())return;
        if(slot==DIALS){
            if(!pilot)p.displayClientMessage(Component.translatable("bellwake.gear.pilot"),true);
            else if(bell.rig.stroke()==0 && (!bell.released() || bell.rescue.canCatch()))
                PacketDistributor.sendToServer(Signals.Activate.PRESS);
            return;
        }
        if(bell.released() || gear==null || !gear.has(slot)){
            if(slot==SONAR){RadarScreen.open();return;}
            if(slot==LIGHT && Headlamps.helmet(p)!=null){PacketDistributor.sendToServer(Signals.SwitchLamp.PRESS);return;}
            p.displayClientMessage(text(bell.released()?"disconnected":slot==LOCKER?"locker_missing":slot==CLAW?"claw_missing":"light_missing"),true);
            return;
        }
        if(!pilot && (slot==CLAW || slot==LIGHT)){
            p.displayClientMessage(Component.translatable("bellwake.gear.pilot"),true);
            return;
        }
        if(slot!=LOCKER && !gear.powered()){p.displayClientMessage(text("power"),true);return;}
        if(slot==SONAR && gear.cooldown()>0){p.displayClientMessage(text("cooldown",(gear.cooldown()+19)/20),true);return;}
        var action=switch(slot){
            case LIGHT -> Action.TOGGLE;
            case SONAR -> Action.PING;
            case LOCKER -> Action.OPEN;
            case CLAW -> Action.GRAB;
            default -> throw new IllegalArgumentException();
        };
        PacketDistributor.sendToServer(new Signals.Equipment(bell.anchor(),action,slot));
    }
    static String movement(DivingBell bell){
        if(bell.released())return bell.rescue.canCatch()?Component.translatable("bellwake.gear.rehook").getString():
            Component.translatable(bell.rescue.statusKey()).getString();
        int state=bell.state();
        if(state>=DockingCollar.CYCLING)state=DivingBell.RAISE;
        if(state==DivingBell.BLOCKED)return say("reverse");
        return Component.translatable("bellwake.bell.state."+state).getString();
    }
    static boolean ready(DivingBell bell,BellEquipment gear,boolean aligned){
        return gear.has(CLAW) && gear.has(LOCKER) && !gear.freight && gear.room(1)
            && gear.powered() && bell.rig.stroke()==0 && (bell.stationary() ||
            aligned && (bell.state()==DivingBell.DESCENDING || bell.state()==DivingBell.ASCENDING));
    }
    record Hint(KeyMapping button,String caption,int ink){
        String label(){return title(button,caption);}
    }
    private static Hint note(String key,int ink){return new Hint(null,say(key),ink);}
    private static Hint locker(String key,int ink){return new Hint(Visor.LOCKER,say(key),ink);}
    static Hint hint(LocalPlayer p,DivingBell bell,BellEquipment gear,boolean aligned){
        boolean pilot=bell.getFirstPassenger()==p;
        int state=bell.state();
        if(bell.released() || state==DivingBell.EMERGENCY){
            if(pilot && bell.rescue.canCatch())return new Hint(Visor.KEY,movement(bell),GOLD);
            return new Hint(null,Component.translatable(bell.rescue.statusKey()).getString(),ALERT);
        }
        if(gear==null)return note("link",GOLD);
        if(bell.rig.stroke()!=0)return note(bell.rig.stroke()>0?"reaching":"lifting",MINT);
        if(state>=DockingCollar.CYCLING)return new Hint(state==DockingCollar.OPEN?Minecraft.getInstance().options.keyShift:null,
            Component.translatable(bell.rescue.statusKey()).getString(),state==DockingCollar.OPEN?MINT:GOLD);
        if(gear.freight){
            if(!gear.has(LOCKER))return note("locker_missing",ALERT);
            if(!gear.room(3))return locker("space",ALERT);
            if(!gear.powered())return note("paused",ALERT);
            if(bell.docked()){
                if(gear.recovery==NO_LOOT)return note("retry",ALERT);
                return new Hint(null,say("unloading",gear.unloaded()),MINT);
            }
            if(!pilot)return note("secured",GOLD);
            if(state==DivingBell.ASCENDING || state==DivingBell.TURNING)return note("returning",MINT);
            if(state==DivingBell.DESCENDING)return new Hint(Visor.KEY,say("brake"),GOLD);
            if(state==DivingBell.BLOCKED)return note("blocked",ALERT);
            if(state==DivingBell.LOWER || state==DivingBell.OUT)return note("change",GOLD);
            return new Hint(Visor.KEY,say(bell.cable()<.001?"park":"raise"),GOLD);
        }
        if(gear.delivered())return locker("delivered",MINT);
        if(!pilot)return gear.has(LOCKER)?locker("locker",MINT):note("passenger",MINT);
        if(!gear.powered())return note("power",ALERT);
        if(aligned && !gear.has(CLAW))return note("claw_missing",GOLD);
        if(gear.has(CLAW) && !gear.has(LOCKER))return note("locker_missing",GOLD);
        if(gear.has(CLAW) && !gear.room(1))return locker("space",ALERT);
        if(aligned && ready(bell,gear,true))return new Hint(Visor.SALVAGE,say("grab"),MINT);
        if(state==DivingBell.BLOCKED)return new Hint(Visor.KEY,say("reverse"),ALERT);
        if(bell.docked() && gear.hasCargo())return locker("cargo",GOLD);
        if(gear.has(CLAW) && state==DivingBell.DESCENDING){
            var scan=Signals.READINGS.get(p);
            var pos=scan==null?null:scan.freight();
            boolean spotted=pos!=null && scan.until()>=p.level().getGameTime()
                && bell.getBlockX()==pos.getX() && bell.getBlockZ()==pos.getZ() && p.level().getBlockState(pos).is(Bellwake.FREIGHT.get());
            return note(spotted?"lower":"align",FAINT);
        }
        if(gear.has(CLAW) && bell.cable()>=1 && bell.stationary())
            return new Hint(Visor.SALVAGE,say("reach"),GOLD);
        return new Hint(Visor.KEY,movement(bell),GOLD);
    }
    private static void chip(BellPanel ui,int x,int y,int w,KeyMapping k,String action,int color){
        if(k!=null && !k.isUnbound()){
            var font=Minecraft.getInstance().font;
            String cap=keyName(k);
            int size=Math.min(w*3/5,Math.clamp(font.width(cap)+7,13,58));
            int label=Math.min(w-size-5,font.width(action));
            x+=Math.max(0,(w-size-3-label)/2);
            ui.rim(x,y,size,13,0xffde96,0x8c5526,0xe4af66);
            ui.label(cap,x+size/2,y+2,size-4,0xff251913);
            x+=size+3;w=label;
        }
        ui.label(action,x+w/2,y+2,w,color);
    }
    private static void shortcuts(BellPanel ui,int x,int y,int width,Hint... items){
        // Distribute the row by text width. Remapping a key must not push the last action offscreen.
        int count=0,weight=0;
        var font=Minecraft.getInstance().font;
        int[] widths=new int[items.length];
        for(int i=0;i<items.length;i++){
            var item=items[i];
            if(item==null)continue;
            int key=item.button().isUnbound()?0:Math.clamp(font.width(keyName(item.button()))+10,16,61);
            widths[i]=key+font.width(item.caption())+2;
            weight+=widths[i];count++;
        }
        int spare=Math.max(0,width-weight);
        for(int i=0;i<items.length;i++){
            var item=items[i];
            if(item==null)continue;
            int w=spare>0?widths[i]+spare/count:widths[i]*width/weight;
            chip(ui,x,y,w,item.button(),item.caption(),item.ink());
            x+=w;
        }
    }
    // Keep the central sightline clear at the smallest vanilla GUI size (320 x 240).
    static int draw(Minecraft mc,GuiGraphics g,Visor.Surface surface,LocalPlayer p,DivingBell bell){
        var ui=new BellPanel(surface,g::fill,mc.font::width);
        var gear=bell.equipment();
        boolean attached=gear!=null && !bell.released();
        boolean pilot=bell.getFirstPassenger()==p;
        boolean aligned=attached && !gear.freight && bell.rig.stroke()==0 && bell.rig.caseBelow()!=null;
        var hint=hint(p,bell,gear,aligned);
        if(hint.button()!=null && hint.button().isUnbound() && !Visor.EQUIPMENT.isUnbound())
            hint=new Hint(Visor.EQUIPMENT,say("via_menu",hint.caption()),hint.ink());
        var pressure=Pressure.read(p,null);
        int w=Math.min(266,g.guiWidth()-12),x=(g.guiWidth()-w)/2,y=5;
        int warn=pressure.over() || bell.air()<20?ALERT:MINT;
        ui.rim(x,y,w,51,0xac7744,0x50311f,0x071c21);
        ui.rect(x+3,y+3,2,11,warn);
        ui.label(say("depth",pressure.depth()),x+w/6+1,y+5,w/3-9,pressure.over()?ALERT:BellPanel.LIGHT);
        String line=bell.cabinAtm()>BellAirlock.DRY?Pressure.atm(bell.cabinAtm())+" atm":
            bell.released()?say("free"):say("line",(int)bell.cable());
        ui.label(line,x+w/2,y+5,w/3-5,bell.cabinAtm()>BellAirlock.DRY?ALERT:FAINT);
        ui.label(pressure.over()?say("ascend"):bell.air()==0?say("empty"):say("air",bell.air()),x+5*w/6,y+5,w/3-5,warn);
        ui.rect(x+3,y+16,w-6,16,0x103238);
        boolean clutch=pilot && hint.button()!=Visor.KEY && attached && bell.rig.stroke()==0 && gear.powered()
            && stateAllowsShift(bell) && !Visor.KEY.isUnbound() && !(gear.freight && bell.docked());
        int left=clutch?Math.min(99,mc.font.width(movement(bell))+Math.max(25,mc.font.width(keyName(Visor.KEY))+19)):0;
        if(clutch)chip(ui,x+6,y+18,left-3,Visor.KEY,movement(bell),BellPanel.LIGHT);
        chip(ui,x+6+left,y+18,w-left-12,hint.button(),hint.caption(),hint.ink());
        if(attached && gear.freight && bell.docked())
            ui.rect(x+3,y+32,(w-6)*gear.unloaded()/100,1,MINT);
        boolean light=attached && pilot && gear.has(LIGHT) && !Visor.LAMP.isUnbound();
        boolean sonar=attached && gear.has(SONAR) && !Visor.RADAR.isUnbound();
        boolean cargo=attached && gear.has(LOCKER) && hint.button()!=Visor.LOCKER && !Visor.LOCKER.isUnbound();
        shortcuts(ui,x+4,y+35,w-8,
            light?new Hint(Visor.LAMP,say("lights"),gear.lit()?GOLD:FAINT):null,
            sonar?new Hint(Visor.RADAR,say("ping"),gear.cooldown()>0?0xff748d94:FAINT):null,
            cargo?locker("locker",FAINT):null,
            hint.button()==Visor.EQUIPMENT && (light || sonar || cargo)?null:
                new Hint(Visor.EQUIPMENT,say(Visor.EQUIPMENT.isUnbound()?"bind":"menu"),FAINT));
        return y+54;
    }
    static boolean stateAllowsShift(DivingBell bell){
        return bell.state()!=DivingBell.EMERGENCY && (!bell.released() || bell.rescue.canCatch());
    }
    static void aim(Minecraft mc,GuiGraphics g,LocalPlayer p){
        String prompt;
        if(mc.hitResult instanceof EntityHitResult target && target.getEntity() instanceof DivingBell bell
                && !p.isShiftKeyDown() && bell.getPassengers().size()<2){
            prompt=title(mc.options.keyUse,say("board"));
        }else if(mc.hitResult instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK){
            var at=hit.getBlockPos();
            var block=p.level().getBlockState(at).getBlock();
            if(block instanceof BellWinch && p.level().getBlockEntity(at) instanceof BellWinch.Drive drive){
                var gear=drive.gear;
                prompt=Visor.EQUIPMENT.isUnbound()?title(mc.options.keyUse,say("fit")):title(Visor.EQUIPMENT,say("fit"));
                if(!gear.freight && p.getMainHandItem().isEmpty() && !(p.getOffhandItem().getItem() instanceof DiveTool) && !Visor.KEY.isUnbound())
                    prompt+="    "+title(Visor.KEY,say("operate"));
                if(gear.freight && !gear.powered())prompt+="    "+say("paused");
                else if(gear.freight && gear.recovery==UNLOADING)prompt+="    "+say("unloading",gear.unloaded());
                else if(gear.freight && gear.recovery==NO_LOOT)prompt+="    "+say("retry");
                else if(gear.has(LOCKER) && !Visor.LOCKER.isUnbound())
                    prompt+="    "+title(Visor.LOCKER,say(gear.recovery==WAITING?"space":gear.delivered()?"delivered":"locker"));
            }else if(block==Bellwake.FREIGHT.get())prompt=say("case");
            else if(block==Bellwake.HYDROPHONE.get())
                prompt=title(mc.options.keyUse,say("listen"))+"    ["+keyName(mc.options.keyShift)+" + "+keyName(mc.options.keyUse)+"] "+say("tune");
            else if(block==Bellwake.PANEL.get())prompt=title(mc.options.keyUse,say("dispatch"));
            else return;
        }else return;
        int width=Math.min(g.guiWidth()-28,mc.font.width(prompt)+16);
        int y=g.guiHeight()/2+35;
        var ui=new BellPanel(new Visor.Surface(g,mc.font),g::fill,mc.font::width);
        ui.rim((g.guiWidth()-width)/2,y,width,16,0x875736,0x583421,0x071c21);
        ui.label(prompt,g.guiWidth()/2,y+4,width-10,GOLD);
    }
}
