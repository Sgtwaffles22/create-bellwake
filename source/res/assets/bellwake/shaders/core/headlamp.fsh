#version 150
uniform sampler2D Scene;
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
    if(facing<=b[1].w)return vec3(0);
    float cone=smoothstep(b[1].w,b[2].w,facing);
    float spot=smoothstep(b[2].w,1.0,facing);
    float range=1.0-smoothstep(0.18,1.0,d/b[0].w);
    if(!clearPath(b[3],dir,d))return vec3(0);
    return b[2].rgb*range*cone*(0.69+0.31*spot);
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
    if(Underwater!=0){
        vec3 n=cross(dFdx(p),dFdy(p));
        incidence=clamp(abs(dot(n,p))*inversesqrt(max(dot(n,n)*dot(p,p),1e-28)),0.0,1.0);
    }
    if(z>=1.0)return;
    vec3 gain=lamp(Beam0,p);
    if(Count>1)gain+=lamp(Beam1,p);
    if(Count>2)gain+=lamp(Beam2,p);
    if(Count>3)gain+=lamp(Beam3,p);
    if(max(gain.r,max(gain.g,gain.b))<0.0001)return;
    // Lift existing material detail. Limit the effect on daylight and emissive blocks.
    float brightness=dot(source.rgb,vec3(0.213,0.715,0.072));
    gain=min(gain,vec3(1.65))*(1.0-smoothstep(0.20,0.72,brightness));
    vec3 material=source.rgb*4.9+0.037;
    if(Underwater!=0){
        // The scene already includes the loss of skylight at depth. Illuminate dark
        // surfaces independently of that loss, retaining low-end texture contrast.
        vec3 lowLight=vec3(0.11+0.20*incidence)+14.0*source.rgb/(1.0+18.0*source.rgb);
        material=max(material,lowLight);
    }
    vec3 response=material*gain;
    fragColor.rgb=source.rgb+(1.0-source.rgb)*(1.0-exp(-response));
}
