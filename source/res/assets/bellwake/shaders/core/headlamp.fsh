#version 150
uniform sampler2D Scene;
uniform sampler2D MaterialMap;
uniform sampler2D BlockAtlas;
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
vec4 material(vec3 p,vec3 n){
    vec3 pos=p+MaterialGrid.xyz;
    vec3 cell=floor(pos+normalize(p)*0.004);
    if(any(lessThan(cell,vec3(0))) || any(greaterThanEqual(cell,vec3(32))))return vec4(0);
    ivec2 address=ivec2(cell.x+32.0*cell.z,cell.y);
    ivec2 tile=unpackPair(address);
    ivec2 size=unpackPair(address+ivec2(0,32));
    vec3 q=pos-cell;
    n=abs(n);
    bool top=n.y>max(n.x,n.z);
    bool side=n.x>n.z;
    vec2 st=top?q.xz:vec2(side?q.z:q.x,1.0-q.y);
    if(size.x==0){
        if(tile.x!=1)return vec4(0);
        // A chest uses a separate moving model. Shade its inset wood panels,
        // rim and raised metal catch independently from the hull behind it.
        float u=abs(st.x-0.5);
        float edge=min(min(st.x,1.0-st.x),min(st.y,1.0-st.y));
        vec3 wood=vec3(0.74,0.42,0.15);
        if(top?edge<0.125:(u>0.375 || q.y<0.065 || abs(q.y-0.625)<0.035 || q.y>0.815))
            wood*=0.4;
        if(!top && u<0.065 && q.y>0.49 && q.y<0.70)wood=vec3(0.72,0.76,0.78);
        return vec4(wood,1.0);
    }
    // Reject fragments in front of a wall, including entities and held geometry.
    float face=top?q.y:(side?q.x:q.z);
    if(min(abs(face),abs(1.0-face))>0.009)return vec4(0);
    ivec2 texel=tile+clamp(ivec2(st*vec2(size)),ivec2(0),size-1);
    if(any(greaterThanEqual(texel,textureSize(BlockAtlas,0))))return vec4(0);
    return texelFetch(BlockAtlas,texel,0);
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
