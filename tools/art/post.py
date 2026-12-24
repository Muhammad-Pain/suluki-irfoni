"""Finishes the renders: depth and glow for the amber, clean edges, WebP files for the app."""
import numpy as np, os, glob, sys, math
from PIL import Image, ImageFilter
import cairocffi as cairo
O='/home/claude/suluki-irfoni/app/src/main/assets/tasbih'; os.makedirs(O,exist_ok=True); I='/home/claude/art/out/'
def ld(f): return np.asarray(Image.open(f).convert('RGBA')).astype(np.float32)/255
def sv(a,name,size=None,q=88):
    im=Image.fromarray((np.clip(a,0,1)*255+.5).astype(np.uint8),'RGBA')
    if size: im=im.resize(size,Image.LANCZOS)
    im.save(f'{O}/{name}.webp',quality=q,alpha_quality=95,method=6); return os.path.getsize(f'{O}/{name}.webp')
def grid(a,asp=1.):
    h,w=a.shape[:2]; y,x=np.mgrid[0:h,0:w]; return (x-w/2+.5)/(w/2), (y-h/2+.5)/(h/2)
def noise(h,w,s,seed):
    r=np.random.default_rng(seed); o=np.zeros((h,w),np.float32); a=1.
    for k in range(4): g=r.random((max(2,h//s+2),max(2,w//s+2))).astype(np.float32); o+=a*np.asarray(Image.fromarray(g).resize((w,h),Image.BICUBIC)); a*=.55; s=max(2,s//2)
    return (o-o.min())/(o.max()-o.min())
def amber(a,seed,cx=.34,cy=.44,rx=1.,ry=1.,mask=None):
    x,y=grid(a); x=x/rx; y=y/ry; r=np.sqrt(x*x+y*y); c=a[...,:3]**2.2; n=noise(*a.shape[:2],a.shape[0]//5,seed); hi=np.clip((a[...,:3].min(-1)-.62)/.3,0,1)[...,None]
    shade=1-.62*np.clip(r,0,1)**3.2; top=np.clip(.5-y*.75-x*.18,0,1); shade*=1-.50*top**1.3; shade*=.70+.52*n
    tint=1-top[...,None]*np.array([.02,.34,.70],np.float32)*.85; g=np.exp(-(((x-cx)/.44)**2+((y-cy)/.38)**2)); core=np.exp(-(((x-cx)/.17)**2+((y-cy)/.14)**2)); v=np.exp(-((r-.93)/.06)**2)*np.clip(y*.9+x*.5,0,1)
    k=c*shade[...,None]*tint; k=k+np.array([1.,.56,.09])*(g*.42*(.45+.9*n))[...,None]+np.array([1.,.83,.36])*(core*.55*(.5+.7*n))[...,None]+np.array([1.,.50,.10])*(v*.34)[...,None]; k=k*(1-hi)+c*hi
    if mask is not None: k=k*mask[...,None]+c*(1-mask[...,None])
    a=a.copy(); a[...,:3]=np.clip(k,0,1)**(1/2.2); return a
def curve(a,g=1.,s=1.,k=0.):
    c=a[...,:3]; l=c.mean(-1,keepdims=True); c=l+(c-l)*s; c=np.clip(c,0,1)**g; c=c+(c*c*(3-2*c)-c)*k; a=a.copy(); a[...,:3]=np.clip(c,0,1); return a
tot=0
B=270
for v in (1,2,3,4): tot+=sv(amber(ld(I+f'bead_amber_{v}.png'),v),f'kahrabo_{v}',(B,B))
names={'aqiq':'aqiq','lapis':'lojuvard','firuza':'firuza','jade':'yashm','pearl':'marvorid','sandal':'sandal'}
grade={'aqiq':(1.02,1.08,.25),'lapis':(.86,1.05,.25),'firuza':(.92,1.18,.25),'jade':(1.0,.95,.25),'pearl':(.86,1.15,.30),'sandal':(.88,1.05,.25)}
def gold_caps(a):  # the gold ends of the imam bead a little brighter
    h=a.shape[0]; y=np.abs(np.linspace(-1,1,h))[:,None]; m=np.clip((y-.50)/.05,0,1)*np.ones_like(a[...,0]); b=curve(a,.66,1.08,.35); a=a.copy(); a[...,:3]=a[...,:3]*(1-m[...,None])+b[...,:3]*m[...,None]; return a,1-m
for m,n in names.items():
    for v in (1,2,3):
        f=I+f'bead_{m}_{v}.png'
        if os.path.exists(f): tot+=sv(curve(ld(f),*grade[m]),f'{n}_{v}',(B,B))
    f=I+f'imam_{m}_1.png'
    if os.path.exists(f): a,_=gold_caps(curve(ld(f),*grade[m][:2],0)); tot+=sv(a,f'imam_{n}',(162,450))
f=I+'imam_amber_1.png'
if os.path.exists(f): a=ld(f); a,mm=gold_caps(a); tot+=sv(amber(a,9,.14,.20,.42,.62,mm*(a[...,3]>.02)),'imam_kahrabo',(162,450))
tot+=sv(curve(ld(I+'marker_gold_1.png'),.94,1.18,.45),'nishona',(B,B)); tot+=sv(curve(ld(I+'spacer_gold_1.png'),.92,1.1,.4),'halqa',(120,240)); tot+=sv(curve(ld(I+'tassel_gold_1.png'),.86,1.12,.45),'popuk',(210,500))
print('sprites',tot//1024,'KB')
# ---- caravan
def camel(c,x,y,s,ph,load=True,flip=False):
    c.save(); c.translate(x,y); c.scale(-s if flip else s,s); c.translate(-50,-84)
    def shape(p):
        n=len(p); c.new_path(); c.move_to(*p[0])
        for i in range(n):
            a,b,d,e=p[i-1],p[i],p[(i+1)%n],p[(i+2)%n]; c.curve_to(b[0]+(d[0]-a[0])/6,b[1]+(d[1]-a[1])/6,d[0]-(e[0]-b[0])/6,d[1]-(e[1]-b[1])/6,*d)
        c.close_path(); c.fill()
    def leg(x0,y0,sw,w0,w1): # a leg with a knee
        kx=x0+sw*.35; fx=x0+sw; shape([(x0-w0,y0),(kx-w1*1.25,y0+15),(fx-w1,83),(fx-w1*1.6,85),(fx+w1*1.3,85),(kx+w1*1.35,y0+15),(x0+w0,y0)])
    a=math.sin(ph)*8; b=math.sin(ph+1.6)*8
    leg(39,52,b,3.6,1.5); leg(76,52,-b,4.6,1.6); leg(36,52,-a,3.6,1.5); leg(73,51,a,4.8,1.6)
    shape([(3,23.5),(4.5,20.5),(9,18.8),(12.5,16.8),(15.5,17),(17.6,20.5),(18.2,26),(20,34),(24.5,39.5),(30,37.5),(35,33.5),(38,24),(41.5,20.5),(45,24.5),(48,33),(53,35),(57.5,31),(60.5,22),(64.5,19.5),(68,25),(71,33),(77,37),(81,44),(81.5,52),(78,57.5),(69,56),(58,57.5),(46,58),(37,57),(30,53),(24,48.5),(18.5,43),(14.5,35),(13,27.5),(9.5,26.5),(5,26)])
    shape([(15,17.5),(16.2,13.6),(17.4,14.4),(17.3,18.5)])
    c.set_line_width(1.1); c.new_path(); c.move_to(81,43); c.curve_to(85,46,84.5,52,85,58); c.stroke()
    if load: shape([(44,31),(50,24),(57,27.5),(58.5,40),(56,49),(47,48.5),(44,40)])
    c.restore()
def man(c,x,y,s,ph):
    c.save(); c.translate(x,y); c.scale(s,s); st=math.sin(ph)*3.2
    c.new_path(); c.move_to(-4.6,-34); c.curve_to(-6.5,-22,-7.5,-10,-7.8-st*.3,-1.5); c.line_to(7.0+st*.3,-1.5); c.curve_to(6.6,-12,6,-24,4.4,-34); c.curve_to(2,-37,-2.6,-37,-4.6,-34); c.fill()
    c.arc(0,-40.2,3.7,0,7); c.fill(); c.save(); c.translate(0,-43); c.scale(1.25,.72); c.arc(0,0,4.1,0,7); c.fill(); c.restore(); c.set_line_width(1.2); c.move_to(-9,-31); c.line_to(-11.5,-.5); c.stroke(); c.set_line_width(2.6); c.move_to(-3,-31); c.line_to(-9.2,-24); c.stroke(); c.restore()
def caravan(im):
    w,h=im.size; S=4; x0,y0,x1,y1=300,1500,720,1640; sf=cairo.ImageSurface(cairo.FORMAT_ARGB32,(x1-x0)*S,(y1-y0)*S); c=cairo.Context(sf); c.scale(S,S); c.translate(-x0,-y0); c.set_source_rgba(1,1,1,1); c.set_line_cap(cairo.LINE_CAP_ROUND)
    g=np.asarray(im).astype(np.float32); lum=g.sum(-1)
    def crest(x):  # the ridge: first strong change downward from the far dunes
        q=lum[1560:1625,int(x)-1:int(x)+2].mean(1); return 1560+int(np.argmax(np.abs(np.diff(q))))+1.
    xs=[352,392,448,505,563]; ys=[crest(x) for x in xs]; m=float(np.median(ys)); ys=[m+np.clip(y-m,-5,5) for y in ys]; print('ridge',ys)
    man(c,xs[0]-6,ys[0]+1.5,.62,1.)
    for i,(x,y) in enumerate(zip(xs[1:],ys[1:])): camel(c,x,y+1.5,.50,i*1.9+.6,i%2==0 or i==3)
    c.set_line_width(.5); c.set_source_rgba(1,1,1,.8)
    for i in range(1,4): c.new_path(); c.move_to(xs[i]+17,ys[i]-22); c.curve_to(xs[i]+22,ys[i]-15,xs[i+1]-28,ys[i+1]-17,xs[i+1]-22,ys[i+1]-28); c.stroke()
    a=np.ndarray((( y1-y0)*S,(x1-x0)*S,4),np.uint8,bytes(sf.get_data()))[...,3]; a=np.asarray(Image.fromarray(a).resize((x1-x0,y1-y0),Image.BOX)).astype(np.float32)/255
    dark=np.array([58,24,20],np.float32); rim=np.clip(a-np.roll(a,(1,-1),(0,1)),0,1)[...,None]*.55; r=g[y0:y1,x0:x1]; r[:]=r*(1-a[...,None])+dark*a[...,None]; r[:]=r*(1-rim)+np.array([255,170,90])*rim; return Image.fromarray(np.clip(g,0,255).astype(np.uint8))
t2=0
for n,o in (('night','shab'),('desert','biyobon'),('pamir','pomir'),('sea','bahr')):
    f=f'/home/claude/art/sc/{n}.ppm'
    if not os.path.exists(f): continue
    im=Image.open(f).convert('RGB')
    if im.size!=(1080,2340): print('skip',n,im.size); continue
    if n=='desert': im=caravan(im)
    im.save(f'{O}/{o}.webp',quality=86,method=6); im.save(f'/home/claude/art/sc/{o}.png'); im.resize((180,390),Image.LANCZOS).save(f'{O}/{o}_s.webp',quality=80,method=6); t2+=os.path.getsize(f'{O}/{o}.webp'); print(o,os.path.getsize(f'{O}/{o}.webp')//1024,'KB')
