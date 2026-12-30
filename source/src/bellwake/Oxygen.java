package bellwake;

import com.simibubi.create.content.equipment.armor.BacktankUtil;
import net.minecraft.world.entity.player.Player;

/** Read only. Inventory synchronization drives both meters and time. */
public record Oxygen(int air, int capacity, boolean sealed, boolean creative) {
    public static Oxygen read(Player player) {
        if(Diving.suit(player)==null)return new Oxygen(0,0,false,false);
        var tanks=Diving.suppliedTanks(player);
        int total=0;
        for(var stack:tanks)total+=BacktankUtil.maxAir(stack);
        return new Oxygen(Diving.air(tanks),total,true,player.isCreative());
    }
    public int level(){
        if(!sealed)return 0;
        if(creative)return 100;
        if(capacity<=0 || air<=0)return 0;
        // Only show 0 when empty, 100 when full and red at or below 10%.
        return air>=capacity?100:(int)Math.min(99,(100L*air+capacity-1)/capacity);
    }
    public String display(){
        if(!sealed)return "UNSEALED";
        if(creative)return "CREATIVE";
        if(capacity<=0)return "NO TANK";
        if(air==0)return "EMPTY";
        return air/60+":"+(air%60<10?"0":"")+air%60;
    }
}
