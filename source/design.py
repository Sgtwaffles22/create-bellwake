"""Original Bellwake effects. Python 3, NumPy and libsndfile. Run in source/."""
import numpy as np, ctypes as c, ctypes.util, json, os
from pathlib import Path
R=44100
bank=Path('res/assets/bellwake')
dest=bank/'sounds/gear'
dest.mkdir(parents=True,exist_ok=True)
lib=c.CDLL(ctypes.util.find_library('sndfile'))
class Info(c.Structure):
 _fields_=[('frames',c.c_int64)]+[(k,c.c_int) for k in ('rate','channels','format','sections','seekable')]
lib.sf_open.argtypes=[c.c_char_p,c.c_int,c.POINTER(Info)]
lib.sf_open.restype=c.c_void_p
lib.sf_close.argtypes=[c.c_void_p]
for f in (lib.sf_write_float,lib.sf_read_float):
 f.argtypes=[c.c_void_p,c.c_void_p,c.c_int64]; f.restype=c.c_int64
def write(path,x,fmt=0x200060):
 data=np.ascontiguousarray(x,dtype=np.float32)
 info=Info(0,R,1,fmt);handle=lib.sf_open(os.fsencode(path),0x20,c.byref(info))
 if not handle:raise OSError(path)
 assert lib.sf_write_float(handle,data.ctypes.data,data.size)==data.size
 assert lib.sf_close(handle)==0
def read(path):
 info=Info();handle=lib.sf_open(os.fsencode(path),0x10,c.byref(info))
 if not handle:raise OSError(path)
 data=np.empty((info.frames,info.channels),np.float32)
 n=lib.sf_read_float(handle,data.ctypes.data,data.size)
 lib.sf_close(handle)
 assert n==data.size
 signal=data.mean(axis=1)
 if info.rate!=R:signal=np.interp(np.arange(int(len(signal)*R/info.rate))*info.rate/R,np.arange(len(signal)),signal)
 return signal
rng=np.random.default_rng(20261229)
rand=rng.uniform
tau=2*np.pi
def axis(d):return np.arange(round(d*R))/R
def zeros(d):return np.zeros(len(axis(d)))
def mix(a,start,b,gain=1):
 i=round(start*R);n=min(len(a)-i,len(b))
 if n>0:a[i:i+n]+=gain*b[:n]
def fade(t,d,a,r):
 return np.minimum(1,t/a)*np.clip((d-t)/r,0,1)
def noise(d,freq,bw):
 x=rng.normal(size=len(axis(d)))
 h=np.fft.rfftfreq(len(x),1/R)
 filt=np.exp(-.5*((h-freq)/bw)**2)*np.minimum(h/95,1)**2
 y=np.fft.irfft(np.fft.rfft(x)*filt,n=len(x))
 return y/(np.std(y)+1e-9)
def puff(a,start,d,f,bw,gain,attack=.005,decay=3):
 t=axis(d)
 mix(a,start,noise(d,f,bw)*fade(t,d,attack,d*.3)*np.exp(-decay*t/d),gain)
def ring(a,start,d,f,amp,drop=0,decay=5,atk=.002):
 t=axis(d)
 x=np.sin(tau*(f*t+drop*.024*(1-np.exp(-t/.024))))
 mix(a,start,x*fade(t,d,atk,d*.18)*np.exp(-decay*t/d),amp)
def metal(a,start,f,amp,d=.21):
 for h,w in [(1,1),(1.62,.65),(2.73,.36),(3.91,.24),(5.1,.13)]:
  ring(a,start,d/h**.27,f*h,amp*w,.08*f,5,.001)
 puff(a,start,.044,f*3,1.5*f,amp*.83,.001,5)
def press(a,start,d,base,amp,rising=False):
 t=axis(d)
 curve=(.5-.5*np.cos(np.pi*t/d)) if rising else t/d
 phase=tau*np.cumsum(base*(1+.38*curve if rising else 1-.44*curve))/R
 mix(a,start,(np.sin(phase)+.4*np.sin(2*phase)+.22*np.sin(5*phase))*fade(t,d,.038,.026),amp)
def shell(a,delay,gain):
 i=int(delay*R)
 a[i:]+=gain*a[:-i].copy()
def breath(s,take):
 # Two independently shaped demand and dump valve cycles for each regulator.
 d=[3.51,4.45,3.94][s];a=zeros(d)
 k=rand(.95,1.05);length=([1.26,1.73,1.41][s]+take*.07)
 vent=length+rand(.21,.31);out=d-vent-.09
 for inhaling,start,dur in [(True,.06,length),(False,vent,out)]:
  t=axis(dur);p=t/dur
  contour=np.sin(np.pi*p**(.79 if inhaling else .72))**(.85 if inhaling else 1.24)
  wobble=np.interp(p,np.linspace(0,1,23),rand(.87,1.08,23))
  contour*=wobble*(1+.052*np.sin(t*35)+.021*np.sin(t*57))
  if s==1:contour*=1+.085*np.sin(43*t+np.sin(10*t))
  f=[610,315,470][s]*k*(1 if inhaling else .71)
  air=noise(dur,f,f*.38)+.37*noise(dur,f*2.24,f*.56)+.19*noise(dur,2010,1100)
  air+=noise(dur,f*.59,42)*(.25+.42*p)
  if inhaling:air+=noise(dur,[2250,1440,2940][s],580)*(.52-.38*p)
  else:air+=.44*noise(dur,160,55)
  mix(a,start,air*contour,.11 if inhaling else .096)
  metal(a,start,[532,231,779][s],.042 if s!=1 else .092)
  puff(a,start,.28,[1570,800,2260][s],600,.064)
  if s==1:
   ring(a,start,.42,79,.19,70)
   metal(a,start+.072,182,.052)
   press(a,start+.09,dur*.9,52,.043,inhaling)
  if s==2:
   press(a,start,.35,485 if inhaling else 659,.016,inhaling)
   metal(a,start+.057,1115,.023,.1)
  if s==0:puff(a,start+.018,.53,1130,57,.033,.095,2)
  metal(a,start+dur-.025,[471,160,648][s],.023)
 shell(a,[.0034,.0062,.0049][s],.33);shell(a,.024,.12)
 return a
def foot(s,take):
 a=zeros([.45,.58,.49][s]);k=rand(.91,1.07)
 f=[148,71,118][s]*k
 puff(a,0,.28,340,190,.25 if s==0 else .19,.024)
 puff(a,.026,.20,102,56,.26)
 ring(a,.032,.31,f,[.21,.58,.43][s],89)
 metal(a,.028,[298,124,352][s]*k,[.12,.26,.24][s],.32)
 metal(a,.067+take*.009,[623,236,784][s]*k,.116,.15)
 if s==0:
  puff(a,.046,.37,580,330,.225,.055,1.67)
  puff(a,.052,.23,1440,349,.077,.064,2.3)
  for j in range(6):puff(a,rand(.06,.15),.038,1320,650,.049)
 elif s==1:
  ring(a,.082,.49,52,.77,39)
  puff(a,.032,.35,90,45,.36,.011,3)
  metal(a,.137,175*k,.28,.39)
  puff(a,.102,.41,944,440,.132,.03)
  press(a,.119,.244,93,.077)
 else:
  for n in range(3):metal(a,.122+n*.028,580*k*(1+n*.45),.09/(1+n*.35),.15)
  puff(a,.079,.32,1650,500,.085,.018)
  ring(a,.124,.26,1180*k,.059,-51)
 shell(a,.026,.22);shell(a,.053,.10)
 return a
def tool(s):
 a=zeros([1.60,1.20,1.00][s])
 if s==0:
  metal(a,.004,352,.144);metal(a,.092,684,.084)
  press(a,.02,.212,183,.059,True)
  for j in range(3):
   start=.206+.295*j
   gain=.39*.40**j
   ring(a,start,.77,841,gain,88,4,.008)
   ring(a,start,.60,845,gain*.31,82,4,.007)
   ring(a,start,.41,1685,gain*.18,142)
   puff(a,start,.43,786,168,gain*.31)
  ring(a,.185,.72,98,.21,94)
  for j in range(14):metal(a,.32+j*.063,508+4*j,.013,.05)
  metal(a,1.35,313,.073);puff(a,1.27,.27,1280,613,.041)
  shell(a,.11,.13)
 if s==1:
  metal(a,0,162,.20)
  for start,d,f in [(.036,.398,127),(.758,.346,185)]:
   press(a,start,d,f,.155,start<.1)
   puff(a,start,d,1190,610,.16,.047,1)
   puff(a,start,d,275,98,.133,.066,.6)
   for j in range(6):metal(a,start+j*.042,320,.046,.06)
  for start,g in [(.37,.17),(.52,.49),(.597,.23),(1.04,.24)]:
   metal(a,start,192,g,.35)
   ring(a,start,.30,70,1.4*g,94)
   puff(a,start,.19,340,196,.76*g)
  puff(a,.59,.35,1844,760,.12,.004)
  shell(a,.047,.18)
 if s==2:
  metal(a,0,613,.21);metal(a,.069,871,.09)
  press(a,.022,.25,386,.091,True)
  t=axis(.38)
  buzz=np.sin(tau*114*t+1.15*np.sin(127*t))+.52*np.sin(tau*355*t+.6*np.sin(140*t))
  mix(a,.27,np.tanh(3*buzz)*fade(t,.38,.012,.057),.156)
  for i in range(46):
   start=rand(.277,.63)
   puff(a,start,rand(.009,.048),rand(1230,3670),1060,rand(.037,.24),.00055)
  ring(a,.268,.28,122,.36,170)
  ring(a,.616,.29,864,.105,-108)
  press(a,.63,.211,480,.068);metal(a,.864,342,.19)
  shell(a,.034,.15)
 return a
def alarm(empty):
 a=zeros(.92 if empty else .62)
 for j in range(3 if empty else 2):
  start=.018+j*(.252 if empty else .238)
  hz=508 if empty else 707
  for k,v in [(1,.52),(2,.135),(3,.044)]:
   ring(a,start,.208 if empty else .149,hz*k,v,34*k,.48,.012)
  metal(a,start,288,.077)
 if empty:ring(a,.66,.23,324,.31,91,2)
 shell(a,.027,.16)
 return a
def finish(x,goal):
 y=x/(np.mean(x*x)**.5)*goal
 t=axis(len(y)/R)
 y=.84*np.tanh(y/.84)*fade(t,len(y)/R,.004,.019)
 return y
names=['sounder','breaker','lineman']
def render():
 events={k:v for k,v in json.loads((bank/"sounds.json").read_text()).items() if k.endswith(".land") or k.startswith(("ambient.","rescue.","pressure.","dredgeback.","auger.","radar."))}
 labels=json.loads((bank/'lang/en_us.json').read_text())
 def add(key,caption,takes,level):
  subtitle='subtitles.bellwake.'+key
  labels[subtitle]=caption
  events[key]=dict(subtitle=subtitle,sounds=[])
  for i,a in enumerate(takes):
   path=key.replace('.','_')+('_'+str(i+1) if len(takes)>1 else '')
   write(dest/(path+'.ogg'),finish(a,level))
   events[key]['sounds'].append('bellwake:gear/'+path)
 for s,name in enumerate(names):
  add(name+'.breath',['Sounder regulator hisses','Breaker bellows breathe','Lineman valves cycle'][s],[breath(s,i) for i in range(2)],.122)
  add(name+'.step',['Sounder fins scuff','Breaker boots thud','Lineman boots clink'][s],[foot(s,i) for i in range(3)],.155)
  add(name+'.tool',['Sonar pings','Hydraulic claw pries','Repair fork arcs'][s],[tool(s)],.133)
 add('oxygen.low','Low suit oxygen',[alarm(False)],.133)
 add('oxygen.empty','No suit oxygen',[alarm(True)],.146)
 for path,obj in [(bank/'sounds.json',events),(bank/'lang/en_us.json',labels)]:
  path.write_text(json.dumps(obj,indent=2)+'\n')
def preview():
 reel=zeros(19.85)
 def place(key,start,gain,rate=1):
  a=read(dest/(key+'.ogg'))
  if rate!=1:a=np.interp(np.arange(0,len(a),rate),np.arange(len(a)),a)
  mix(reel,start,a,gain)
 for j,name in enumerate(names):
  start=j*5.48+.10
  place(name+'_breath_1',start,.78)
  for k in range(3):place(name+'_step_'+str(k+1),start+1.6+k*.65,.8)
  place(name+'_tool',start+3.46,1.17)
 place('oxygen_low',16.65,.88)
 place('oxygen_low',17.55,.88,1.13)
 place('oxygen_empty',18.51,.93)
 reel*=.91/max(abs(reel))
 write('Bellwake-sounds.wav',reel,0x10002)
 write('Bellwake-sounds.mp3',read('Bellwake-sounds.wav'),0x230082)
 assert abs(len(read('Bellwake-sounds.mp3'))-len(reel))<2000
if __name__=='__main__':
 render()
 preview()
