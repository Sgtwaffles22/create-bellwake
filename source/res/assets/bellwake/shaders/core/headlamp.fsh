#version 150
uniform sampler2D Scene;
uniform sampler2D MaterialMap;
uniform sampler2D BlockAtlas;
uniform sampler2D ChestAtlas;
uniform vec4 MaterialGrid;
uniform sampler2D Depth;
uniform sampler2D Hull;
uniform mat4 InvViewProj;
uniform int Count;
uniform int Underwater;
uniform mat4 Beam0;
uniform mat4 Beam1;
uniform mat4 Beam2;
uniform mat4 Beam3;
in vec2 uv;
out vec4 fragColor;

// The camera's depth buffer already shadows its own headlamp. For other
// viewpoints, walk the block cells from the source to the visible surface.
bool clearPath(vec4 grid,vec3 dir,float distanceToFace){
    if(grid.w<0.0)return true;
    vec3 cell=floor(grid.xyz);
    vec3 stride=sign(dir);
    vec3 delta=1.0/max(abs(dir),vec3(0.000001));
    vec3 next=(0.5+stride*(cell+0.5-grid.xyz))*delta;
    for(int n=0;n<36;n++){
        float t=min(min(next.x,next.y),next.z);
        if(t>=distanceToFace-0.035)return true;
        vec3 crossed=step(next,vec3(t));
        cell+=stride*crossed;
        next+=delta*crossed;
        if(any(lessThan(cell,vec3(0)))||any(greaterThanEqual(cell,vec3(40))))return false;
        ivec2 texel=ivec2(cell.x+40.0*cell.z,cell.y+grid.w);
        if(texelFetch(Hull,texel,0).r>0.5)return false;
    }
    return false;
}
vec3 lamp(mat4 b,vec3 point){
    vec3 v=point-b[0].xyz;
    float d=length(v);
    if(d>b[0].w || d<0.035)return vec3(0);
    vec3 dir=v/d;
    float facing=dot(dir,b[1].xyz);
    // The wide floodlight also spills onto the deck immediately underfoot.
    // Restrict the soft fringe to deep water and let it fade before the core.
    float flood=Underwater!=0 && b[1].w<0.8 ? MaterialGrid.w : 0.0;
    float edge=mix(b[1].w,0.49,flood);
    if(facing<=edge)return vec3(0);
    float cone=smoothstep(b[1].w,b[2].w,facing);
    float spot=smoothstep(b[2].w,1.0,facing);
    float range=1.0-smoothstep(0.18,1.0,d/b[0].w);
    if(flood>0.0){
        float spill=smoothstep(edge,0.995,facing);
        cone=mix(cone,spill*spill,flood);
        range*=1.0-flood*0.85*smoothstep(2.4,9.5,d);
    }
    if(!clearPath(b[3],dir,d))return vec3(0);
    return b[2].rgb*range*cone*(0.69+0.31*spot);
}
// Two RGBA texels store the base and extent of the sprite in atlas pixels.
ivec2 unpackPair(ivec2 at){
    ivec4 b=ivec4(texelFetch(MaterialMap,at,0)*255.0+0.5);
    return b.xz+256*b.yw;
}
// Contrast is local to one sprite. Do not sample the next tile at a plate edge.
vec4 surfaceColor(sampler2D atlas,ivec2 tile,ivec2 size,vec2 st,float d){
    ivec2 end=tile+size-1;
    if(any(lessThan(size,ivec2(1))) || any(greaterThanEqual(end,textureSize(atlas,0))))return vec4(0);
    ivec2 at=clamp(tile+ivec2(st*vec2(size)),tile,end);
    vec4 pixel=texelFetch(atlas,at,0);
    vec3 average=(texelFetch(atlas,max(tile,at-ivec2(1,0)),0).rgb+
                  texelFetch(atlas,max(tile,at-ivec2(0,1)),0).rgb+
                  texelFetch(atlas,min(end,at+ivec2(1,0)),0).rgb+
                  texelFetch(atlas,min(end,at+ivec2(0,1)),0).rgb)*0.25;
    vec3 grain=clamp(pixel.rgb-average,vec3(-0.075),vec3(0.075));
    pixel.rgb=clamp(pixel.rgb+grain*(1.0-smoothstep(4.0,9.0,d)),0.0,1.0);
    return pixel;
}
// Rotate back into the chest renderer's local space. Use the active resource
// pack's entity atlas, including the small off-center seams on the lid.
vec4 chestFace(ivec2 tile,ivec2 size,vec3 q,vec3 n,int facing,float d){
    for(int i=0;i<facing;i++){
        q.xz=vec2(q.z,1.0-q.x);
        n.xz=vec2(n.z,-n.x);
    }
    vec3 t=q*16.0;
    bool lockPart=t.z>15.04 && t.y>=6.96 && t.y<=11.04 && abs(t.x-8.0)<1.04;
    bool lid=t.y>10.0;
    vec3 origin=lockPart?vec3(7,7,15):vec3(1,lid?9:0,1);
    vec3 extent=lockPart?vec3(2,4,1):vec3(14,lid?5:10,14);
    vec3 r=clamp(t-origin,vec3(0.001),extent-0.001);
    vec2 uv;
    vec3 a=abs(n);
    if(a.y>max(a.x,a.z)){
        uv=n.y>0.0?vec2(extent.z+extent.x+r.x,r.z):vec2(extent.z+r.x,extent.z-r.z);
    }else if(a.x>a.z){
        uv=vec2(n.x>0.0?extent.z+extent.x+r.z:extent.z-r.z,extent.z+r.y);
    }else{
        uv=vec2(n.z>0.0?2.0*(extent.z+extent.x)-r.x:extent.z+r.x,extent.z+r.y);
    }
    if(!lid && !lockPart)uv.y+=19.0;
    return surfaceColor(ChestAtlas,tile,size,uv/64.0,d);
}
vec4 material(vec3 p,vec3 n){
    vec3 pos=p+MaterialGrid.xyz;
    vec3 cell=floor(pos+normalize(p)*0.004);
    if(any(lessThan(cell,vec3(0))) || any(greaterThanEqual(cell,vec3(32))))return vec4(0);
    int slot=unpackPair(ivec2(cell.x+32.0*cell.z,cell.y)).x;
    if(slot<=0 || slot>=1024)return vec4(0);
    vec3 q=pos-cell;
    int type=unpackPair(ivec2(slot,34)).x;
    if(type>=128){
        if(type>131)return vec4(0);
        return chestFace(unpackPair(ivec2(slot,32)),unpackPair(ivec2(slot,33)),q,n,type-128,length(p));
    }
    vec3 a=abs(n);
    bool top=a.y>max(a.x,a.z);
    bool side=a.x>a.z;
    float face=top?q.y:(side?q.x:q.z);
    if(min(abs(face),abs(1.0-face))>0.009)return vec4(0);
    int index=top?(n.y>0.0?1:0):side?(n.x>0.0?5:4):(n.z>0.0?3:2);
    ivec2 address=ivec2(slot,32+3*index);
    int flags=unpackPair(address+ivec2(0,2)).x;
    vec2 st=top?q.xz:vec2(side?q.z:q.x,q.y);
    if((flags&1)!=0)st=st.yx;
    if((flags&2)!=0)st.x=1.0-st.x;
    if((flags&4)!=0)st.y=1.0-st.y;
    return surfaceColor(BlockAtlas,unpackPair(address),unpackPair(address+ivec2(0,1)),st,length(p));
}

void main(){
    vec4 source=texture(Scene,uv);
    fragColor=source;
    float z=texture(Depth,uv).r;
    if(Count<=0)return;
    vec4 h=InvViewProj*vec4(2.0*uv-1.0,2.0*z-1.0,1.0);
    vec3 p=h.xyz/h.w;
    // Derivatives must be evaluated before pixels outside the cone exit.
    // Reconstruct surface orientation so even a black floor and wall read differently.
    float incidence=0.0;
    vec3 n=vec3(0);
    if(Underwater!=0){
        n=cross(dFdx(p),dFdy(p));
        incidence=clamp(abs(dot(n,p))*inversesqrt(max(dot(n,n)*dot(p,p),1e-28)),0.0,1.0);
    }
    if(z>=1.0)return;
    vec3 gain=lamp(Beam0,p);
    if(Count>1)gain+=lamp(Beam1,p);
    if(Count>2)gain+=lamp(Beam2,p);
    if(Count>3)gain+=lamp(Beam3,p);
    float power=max(gain.r,max(gain.g,gain.b));
    if(power<0.0001)return;
    // Scale all three channels together. Per-channel compression turned
    // saturated surfaces pale and hid grain and patina close to the lens.
    float peak=max(source.r,max(source.g,source.b));
    float headroom=max(0.0,1.0-peak/0.73);
    float intensity=min(1.12,1.42*power/(1.0+0.70*power));
    vec3 tint=mix(vec3(1.0),gain/power,0.36);
    vec3 detail=source.rgb*(0.55/(0.060+peak))+vec3(0.025);
    if(Underwater!=0){
        // A small neutral floor reveals the shape of surfaces when the
        // incoming scene is black. Fade it rapidly as real color returns.
        float floorLight=(0.045+0.070*incidence)/(1.0+50.0*peak);
        detail=source.rgb*(0.57/(0.045+peak))+vec3(floorLight);
    }
    if(Underwater!=0 && MaterialGrid.w>0.0 && peak<0.13){
        float weight=MaterialGrid.w*(1.0-smoothstep(0.016,0.13,peak))
                    *(1.0-smoothstep(10.0,13.0,length(p)));
        if(weight>0.0){
            vec4 sampleColor=material(p,n);
            // Restore actual pigment before the final tint and strength cap.
            // On other surfaces lift the darkest shadows without whitening the beam.
            float deck=smoothstep(0.7,0.98,abs(n.y)*inversesqrt(max(dot(n,n),1e-28)));
            vec3 relief=vec3(0.085+0.115*incidence)+source.rgb*2.2;
            // Keep the floor readable at grazing angles. Walls fall into shadow
            // sooner, leaving a soft pool of warm light near the diver.
            float reflection=0.24+0.23*incidence+0.22*deck;
            vec3 pigment=reflection*sampleColor.rgb+vec3(0.009);
            vec3 recovered=mix(relief,pigment,clamp(sampleColor.a,0.0,1.0));
            detail=mix(detail,recovered,weight);
            tint=mix(tint,vec3(1.0),weight*0.40);
        }
    }
    fragColor.rgb=source.rgb+tint*detail*(headroom*intensity);
}
