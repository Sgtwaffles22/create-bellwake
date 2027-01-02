package bellwake;

import bellwake.internal.terracore.Curves;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import bellwake.Diving.Suit;

/** A cycle in game ticks, sampled at frame time. All distances below are in model pixels. */
record Mechanism(Suit suit, float time, float reach, float drive, float pulse, float twist) {
    static final float TAU=6.2831853f;
    static float smooth(float t,float a,float b){
      return Curves.smooth((t-a)/(b-a));
    }
    static float window(float t,float a,float b,float c,float d){
        return smooth(t,a,b)-smooth(t,c,d);
    }
    static int duration(Suit s){return switch(s){case SOUNDER->32;case BREAKER->24;case LINEMAN->20;};}
    static Mechanism sample(Suit s,float t){
        if(t<0 || t>=duration(s))return new Mechanism(s,-1,0,0,0,0);
        return switch(s){
            case SOUNDER -> new Mechanism(s,t,window(t,0,5,25,32),
                smooth(t,3,27),window(t,3,7,24,29),
                (float)Math.sin(TAU*(t-4)/21)*window(t,3,7,22,28));
            case BREAKER -> new Mechanism(s,t,window(t,1,8,16,24),
                -.145f*window(t,0,4,5,9)+.31f*window(t,6,12,15,22),
                window(t,10,11,11,15),window(t,0,3,3,7));
            case LINEMAN -> new Mechanism(s,t,window(t,0,6,13,20),
                window(t,2,7,12,17),window(t,5,6,12,14),
                (float)Math.sin(t*2.4)*window(t,5,6,11,14));
        };
    }
    static void offset(PoseStack m,float x,float y,float z){m.translate(x/16,y/16,z/16);}
    static void hinge(PoseStack m,float x,float y,float z,Axis axis,float angle){
        offset(m,x,y,z);m.mulPose(axis.rotation(angle));offset(m,-x,-y,-z);
    }
    boolean show(int i){return (i!=5||pulse>.02f) && (i!=6||pulse>.04f);}
    void view(PoseStack m,float swing,float equip,float bob){
        float side=suit==Suit.LINEMAN?-1:1;
        float punch=time<0?(float)Math.sin(Math.sqrt(swing)*Math.PI):0;
        float x=switch(suit){case SOUNDER->.51f;case BREAKER->.516f;case LINEMAN->.548f;};
        float y=switch(suit){case SOUNDER->-.403f;case BREAKER->-.403f;case LINEMAN->-.413f;};
        float z=switch(suit){case SOUNDER->-.84f; case BREAKER->-.79f;case LINEMAN->-.72f;};
        m.translate(side*(x-.058f*reach-.09f*punch),y+.053f*reach-.52f*equip+.045f*punch+bob,
            z-.05f*reach-.08f*punch);
        m.mulPose(Axis.YP.rotationDegrees(side*(suit==Suit.SOUNDER?11:(suit==Suit.BREAKER?15:13))));
        m.mulPose(Axis.XP.rotationDegrees((suit==Suit.SOUNDER?9:17)+punch*12));
        m.mulPose(Axis.ZP.rotationDegrees(side*(suit==Suit.SOUNDER?-6:42)));
        float scale=switch(suit){case SOUNDER->.76f;case BREAKER->.79f;case LINEMAN->.95f;};
        m.scale(scale,scale,scale);
        if(suit==Suit.BREAKER)offset(m,0,0,1.03f*twist+.38f*pulse);
        if(suit==Suit.LINEMAN)offset(m,.08f*twist,.13f*twist,0);
    }
    void first(PoseStack m,int i){
        if(i==0 || (i==5 && suit!=Suit.SOUNDER))return;
        float side=i==2?-1:1;
        switch(suit){
            case SOUNDER -> {
                offset(m,0,1.98f+.49f*reach,0);
                hinge(m,0,2.3f,-.58f,Axis.YP,.24f*twist-.55f);
                if(i==4)hinge(m,0,2.3f,.57f,Axis.ZP,-TAU*drive);
            }
            case BREAKER -> {
                offset(m,0,0,-reach*(i==4?1.28f:2.16f));
                if(i==2||i==3)hinge(m,2.58f*side,.7f,-4.25f,Axis.YP,-side*drive);
            }
            case LINEMAN -> {
                offset(m,0,0,-reach*(i==4?1.2f:2.51f));
                if(i==2||i==3)offset(m,-side*.51f*drive,0,0);
                if(i==6){
                    offset(m,0,1.59f,-13.17f);
                    m.scale(1-.21f*drive,.92f+.64f*twist,1);
                    offset(m,0,-1.59f,13.17f);
                }
            }
        }
    }
    void worn(PoseStack m,int i){
        if(i==0||time<0)return;
        switch(suit){
            case SOUNDER -> {
                offset(m,0,-.39f*reach,0);
                hinge(m,-2.63f,2.56f,-3,Axis.YP,.48f*twist);
            }
            case BREAKER -> {
                offset(m,0,1.37f*reach,0);
                if(i>1){
                    float side=i==2?-1:1;
                    hinge(m,-2.8f+side*2.47f,11.37f,-3.35f,Axis.ZP,side*drive);
                }
            }
            case LINEMAN -> offset(m,-1.24f*reach,.95f*reach,-.58f*reach);
        }
    }
}
