package bellwake;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

/** One start event for nearby listeners. Chunk sync and opening the display never replay a log. */
final class RecorderSound extends ContinuousSound {
    private final BlackBoxReader.Deck deck;
    private final int track;
    private int age;
    private RecorderSound(BlackBoxReader.Deck d,int track){
        super(DiveAudio.RECORDS.get(track).get(),SoundSource.RECORDS);
        this.deck=d;this.track=track;
        var p=d.getBlockPos().getCenter();
        x=p.x;y=p.y;z=p.z;volume=.95f;
    }
    static void start(BlackBoxReader.Deck d,int slot){
        var mc=Minecraft.getInstance();
        if(mc.player!=null && d.getBlockPos().closerToCenterThan(mc.player.position(),16))
            mc.getSoundManager().play(new RecorderSound(d,slot));
    }
    @Override public void tick(){
        if(deck.isRemoved() || Minecraft.getInstance().level!=deck.getLevel()
            || ++age>4 && (deck.playing==0 || deck.slot!=track))stop();
    }
}
