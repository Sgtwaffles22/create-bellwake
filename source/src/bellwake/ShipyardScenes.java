package bellwake;

import com.google.gson.JsonParser;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static bellwake.WorkshopScenes.*;

final class ShipyardScenes {
    // Read the shipped wall pattern once during registration, never the player's active world.
    record Wall(String output,String layout,int count,List<List<String>> rows){
        static Wall read(String recipe){
            String path="/data/bellwake/recipe/"+recipe+".json";
            try(var in=new InputStreamReader(Objects.requireNonNull(Wall.class.getResourceAsStream(path),path),StandardCharsets.UTF_8)){
                var json=JsonParser.parseReader(in).getAsJsonObject();
                var keys=json.getAsJsonObject("key");
                var rows=new ArrayList<List<String>>();
                for(var row:json.getAsJsonArray("pattern")){
                    String pattern=row.getAsString();
                    if(pattern.length()!=3)throw new IllegalArgumentException(path);
                    rows.add(pattern.chars().mapToObj(c->c==' '?"":keys.getAsJsonObject(Character.toString(c)).get("item").getAsString()).toList());
                }
                String layout=switch(rows.size()){
                    case 1 -> "relay_wall";
                    case 2 -> rows.get(1).getFirst().isEmpty()?"mechanical_repair_fork":"mechanical_hydraulic_claw";
                    case 3 -> "lamp";
                    default -> throw new IllegalArgumentException(path);
                };
                var result=json.getAsJsonObject("result");
                return new Wall(result.get("id").getAsString().substring("bellwake:".length()),layout,
                    result.has("count")?result.get("count").getAsInt():1,rows);
            }catch(IOException ex){throw new UncheckedIOException(ex);}
        }
        void show(SceneBuilder b,SceneBuildingUtil u){
            var w=new WorkshopScenes(b,u,5,"wall_"+output,"Crafting "+name(output));
            var s=w.scene;
            int top=1+rows.size();
            w.reveal(1,top);
            w.drive();
            for(int y=2;y<=top;y++)for(int x=1;x<=3;x++)
                if((x+y)%2==(top==2?1:0))s.world().setKineticSpeed(u.select().position(x,y,2),-64);
            var end=BASE.above();
            s.world().setCraftingResult(end,stack(output));
            w.note(end,"Drive the wall from the side. Aim outside arrows inward and the center column down to the Depot.",105);
            s.idle(110);
            for(int j=0;j<rows.size();j++){
                var row=rows.get(j);
                var label=String.join(" / ",row.stream().filter(part->!part.isEmpty()).map(ShipyardScenes::name).toList());
                int y=top-j;
                w.note(new BlockPos(2,y,2),row.getFirst().isEmpty()?"Center only • "+label:"Left to right • "+label,95);
                for(int i=0;i<3;i++)if(!row.get(i).isEmpty())w.load(3-i,y,row.get(i));
                s.idle(100-(row.getFirst().isEmpty()?22:66));
            }
            s.world().modifyBlockEntity(end,MechanicalCrafterBlockEntity.class,be->be.checkCompletedRecipe(true));
            s.idle(90);
            w.depot(BASE,stack(output));
            w.finish(BASE,"Collect "+(count==2?"both "+name(output)+"s":count>2?count+" × "+name(output):name(output))+" below the center crafter. Keep the Depot clear for the next batch.");
        }
    }
    static String name(String id){
        String key=id.substring(id.indexOf(':')+1);
        return switch(key){
            case "bell_winch" -> "Diving Bell Winch";
            case "pressure_glass" -> "Pressure-Resistant Glass";
            case "sonar" -> "Handheld Sonar";
            case "helmet_lamp" -> "Helmet Lamp Assembly";
            case "bell_floodlights" -> "Twin Floodlights";
            case "bell_locker" -> "Salvage Locker";
            case "bell_ballast" -> "Emergency Ballast";
            case "bell_sonar" -> "External Sonar";
            case "bell_claw" -> "Salvage Claw";
            case "bell_legs" -> "Hydraulic Landing Legs";
            case "bell_umbilical" -> "Diver Umbilical";
            case "bell_blackout" -> "Blackout Lamps";
            case "bell_instruments" -> "Cabin Instruments";
            case "ore_radar" -> "Ore Radar Module";
            case "mob_radar" -> "Mob Radar Module";
            default -> String.join(" ",Arrays.stream(key.split("_")).map(word->Character.toUpperCase(word.charAt(0))+word.substring(1)).toList());
        };
    }
    static void plate(SceneBuilder b,SceneBuildingUtil u,String id){
        String metal=id.replace("_plating","");
        String dye=switch(metal){
            case "iron" -> "gray"; case "rusted" -> "red"; case "ochre" -> "yellow";
            case "ivory" -> "white"; case "verdigris" -> "cyan";
            default -> throw new IllegalArgumentException(metal);
        };
        var w=new WorkshopScenes(b,u,5,id,"Pressing "+name(metal)+" Hull Plating");
        w.basin(false,id,"Press two Iron Sheets, one Iron Nugget and "+name(dye)+" Dye in a Basin.",
            "create:iron_sheet","create:iron_sheet","minecraft:iron_nugget","minecraft:"+dye+"_dye");
        w.finish(BASE,"Build with the full plate or feed it to a filtered Mechanical Saw for a shaped panel.");
    }
    private static void place(WorkshopScenes w,BlockPos pos,String id){
        var block=BuiltInRegistries.BLOCK.get(Bellwake.id(id)).defaultBlockState();
        w.scene.world().setBlock(pos,block.setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH),false);
        w.highlight(pos,38);
        w.scene.idle(42);
    }
    static void shape(SceneBuilder b,SceneBuildingUtil u,String id){
        var parts=id.substring("wreck_angle_".length()).split("_",2);
        String profile=parts[1],prefix="wreck_angle_"+parts[0]+"_";
        var w=new WorkshopScenes(b,u,7,id,"Cutting "+name(parts[0])+" • "+name(profile.replace("heel","thick").replace("toe","thin")));
        var s=w.scene;
        var saw=new BlockPos(3,1,3);
        w.reveal(1,2);
        w.drive();
        w.depot(saw.east(2),stack(parts[0]+"_plating"));
        s.world().setFilterData(u.select().position(saw),SawBlockEntity.class,stack(id));
        w.highlight(saw,45);
        s.idle(48);
        w.note(saw,"Stonecut a sample first. Set it as the upward saw's output filter to repeat this exact cut.",100);
        s.idle(104);
        w.depot(saw.east(2),net.minecraft.world.item.ItemStack.EMPTY);
        s.world().createItemOnBeltLike(saw,Direction.EAST,stack(parts[0]+"_plating"));
        s.idle(50);
        w.depot(saw.west(2),stack(id));
        w.note(saw.west(2),"One "+name(parts[0])+" Hull Plating makes one matching panel. Recover it with an iron pickaxe.",90);
        s.idle(95);
        w.depot(saw.west(2),net.minecraft.world.item.ItemStack.EMPTY);
        var pos=new BlockPos(3,1,1);
        if(profile.endsWith("_toe") || profile.endsWith("_heel")){
            boolean steep=profile.contains("steep"),taper=profile.contains("taper"),inverted=profile.startsWith("inverted");
            String pair=id.substring(0,id.lastIndexOf('_')+1);
            BlockPos second=steep?pos.above():taper?pos.offset(profile.startsWith("left")?1:-1,0,0):pos.south();
            boolean thickFirst=steep&&!inverted;
            place(w,pos,pair+(thickFirst?"heel":"toe"));
            place(w,second,pair+(thickFirst?"toe":"heel"));
            w.note(second,steep?(inverted?"Stack thick above thin.":"Stack thin above thick.")+" Keep facing the same way.":
                taper?"Face the hull. Put the thick half on the "+(profile.startsWith("left")?"left":"right")+" of its matching thin taper.":
                "Place the thin half near you and the thick half behind it. Face the same way for both.",100);
        }else{
            place(w,pos,id);
            w.note(pos,profile.contains("corner")?"Turn before placing to rotate the corner. Aim through the open space to reach blocks behind it.":
                "Turn before placing to orient the slope. It keeps its shape underwater.",100);
        }
        s.rotateCameraY(48);
        s.idle(106);
        s.markAsFinished();
    }
}
