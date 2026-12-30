package bellwake;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import net.minecraft.world.phys.Vec3;
import bellwake.Diving.Suit;

/** Angles are half angles. Keep the maximum reach below half the shadow grid width. */
record Beam(float reach,float inner,float outer,float red,float green,float blue){
    private static final Beam SEARCH=new Beam(18,10,23,1.22f,1.11f,.82f);
    private static final Beam FLOOD=new Beam(12,22,42,1.35f,.92f,.52f);
    private static final Beam WORK=new Beam(15,15,32,.90f,1.16f,1.42f);
    static Beam of(Suit s){
        return switch(s){case SOUNDER->SEARCH;case BREAKER->FLOOD;case LINEMAN->WORK;};
    }
    static float cosine(float degrees){return (float)Math.cos(Math.toRadians(degrees));}
    Matrix4f uniforms(Vec3 origin,Vec3 forward,Vector4f shadow){
        return new Matrix4f()
            .setColumn(0,new Vector4f(origin.toVector3f(),reach))
            .setColumn(1,new Vector4f(forward.normalize().toVector3f(),cosine(outer)))
            .setColumn(2,new Vector4f(red,green,blue,cosine(inner)))
            .setColumn(3,shadow);
    }
}
