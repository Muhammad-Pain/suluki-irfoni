"""Calm pieces for muraqaba. Own melodies; the ney is played from CC0 flute notes (VSCO 2 CE) whose pitch, breath and colour are shaped here."""
import numpy as np, soundfile as sf, subprocess, sys, os
from scipy.signal import butter, sosfiltfilt, sosfilt, fftconvolve, resample_poly
from scipy.interpolate import PchipInterpolator
from numba import njit
SR=44100; C='/home/claude/cc0/'; rng=np.random.default_rng(3)
def flt(x,f,t='low',o=2): 
    w=[q/(SR/2) for q in f] if isinstance(f,(list,tuple)) else f/(SR/2); return sosfiltfilt(butter(o,w,t,output='sos'),x,axis=0)
HISS=.07
TR=[0]
def load(n):
    x,sr=sf.read(C+n+'.wav',always_2d=True); 
    if sr!=SR: x=resample_poly(x,147,160,axis=0)
    return x.mean(1)
def cents(c): return 2**(c/1200)
# ---- ney
SRC={440.0:'fl_A3_v1_1',523.25:'fl_C4_v1_1',659.3:'fl_E4_v1_1'}
_s={}
def source(f0):
    if f0 in _s: return _s[f0]
    x=load(SRC[f0]); x=flt(x,f0*.6,'high'); e=np.sqrt(np.convolve(x**2,np.ones(4410)/4410,'same')); a=int(np.argmax(e>e.max()*.06)); x=x[a:a+int(8.2*SR)]; e=e[a:a+len(x)]; x=x/np.maximum(e,e.max()*.45)   # even breath over the whole note
    # endless sustain: two halves joined by a crossfade, over and over
    n=int(.35*SR); b=x[int(.6*SR):int(7.4*SR)]; w=np.linspace(0,1,n); seg=b.copy(); seg[:n]=b[:n]*np.sqrt(w)+b[-n:]*np.sqrt(1-w); seg=seg[:-n]; _s[f0]=np.concatenate([x[:int(.6*SR)],b[:n]*np.sqrt(1-w)*0+b[:n],seg[n:]]+[seg]*4); return _s[f0]
@njit(cache=True)
def read(src,rate,start):
    out=np.zeros(len(rate)); p=start; N=len(src)-3
    for i in range(len(rate)):
        k=int(p); f=p-k; a=src[k-1]; b=src[k]; c=src[k+1]; d=src[k+2]
        out[i]=b+.5*f*(c-a+f*(2*a-5*b+4*c-d+f*(3*(b-c)+d-a))); p+=rate[i]
        if p>=N: p=start+20000.
    return out
@njit(cache=True)
def tube(noise,freq,g):
    """breath in the reed: noise that rings at the pitch of the note"""
    M=2048; buf=np.zeros(M); out=np.zeros(len(noise)); lp=0.
    for i in range(len(noise)):
        d=44100./freq[i]; k=int(d); f=d-k; a=buf[(i-k)%M]; b=buf[(i-k-1)%M]; y=a*(1-f)+b*f; lp=lp*.35+y*.65; v=noise[i]+g*lp; buf[i%M]=v; out[i]=v
    return out
def phrase(notes,vol=1.0,vib=1.0,breath=1.0):
    """notes: (midi, seconds[, mark]); marks: '~' trill, '^' grace from above, '_' slide up into it, '.' breathe before it"""
    t=0; ev=[]
    for n in notes: ev.append((t,n[0]+TR[0],n[1],n[2] if len(n)>2 else '')); t+=n[1]
    N=int((t+.9)*SR); x=np.arange(N)/SR; m=np.full(N,float(ev[0][1])); amp=np.zeros(N); vd=np.zeros(N)
    for i,(s,p,d,k) in enumerate(ev):
        a=int(s*SR); g=.030+.022*rng.random()
        prev=m[max(0,a-1)] if i else p-(1.6 if '_' in k else .35); st=np.clip((x-s+g*.35)/(g*(6. if '_' in k else 1)),0,1); st=st*st*(3-2*st); q=int(max(0,(s-.1)*SR)); m[q:]=prev+(p-prev)*st[q:]
        if '^' in k: gr=np.exp(-((x-s-.05)/.034)**2); m+=gr*(2 if p%12 in (2,7,9,0) else 1.5)
        if '~' in k:
            r=((x>s+d*.25)&(x<s+d*.72)); m+=r*1.0*np.clip(np.sin(2*np.pi*6.2*(x-s))*3,0,1)*np.clip((x-s-d*.25)/.1,0,1)*np.clip((s+d*.72-x)/.1,0,1)
        if d>.9: vd+=np.clip((x-s-.42)/1.1,0,1)*np.clip((s+d+.05-x)/.12,0,1)
    knots=[0,.13,.32]; val=[0,.72,.92]
    for i,(s,p,d,k) in enumerate(ev):
        top=.80+.20*np.clip(d/2,0,1)
        if i:
            dip=.12 if '.' in k else .62; 
            if s-.02>knots[-1]+.02: knots+=[s-.02]; val+=[dip*top]
            if s+.11>knots[-1]+.02: knots+=[s+.11]; val+=[top]
        if d>1.0: 
            if s+d*.45>knots[-1]+.05: knots+=[s+d*.45]; val+=[top*1.05]
            if s+d*.92>knots[-1]+.05: knots+=[s+d*.92]; val+=[top*.84]
    e=t-.35 if ev[-1][2]<1 else t-.55; 
    while knots[-1]>=e-.03: knots.pop(); val.pop()
    knots+=[e,t+.12,t+.5,t+1]; val+=[.66,.16,0,0]; amp=np.clip(PchipInterpolator(knots,val)(x),0,2)
    rate=4.7+.5*np.sin(2*np.pi*.11*x+rng.random()*6); ph=2*np.pi*np.cumsum(rate)/SR; m=m+vib*vd*(.11*np.sin(ph))+.035*np.interp(x,np.arange(0,t+3,.31),rng.standard_normal(len(np.arange(0,t+3,.31))))-np.clip((x-t+.12)/.5,0,1)*.35
    amp=amp*(1+vib*vd*.20*np.sin(ph+.5))*(1+.06*np.interp(x,np.arange(0,t+3,.13),rng.standard_normal(len(np.arange(0,t+3,.13))))); f=440*2**((m-69)/12); mean=np.average(f,weights=amp+1e-6); f0=min(SRC,key=lambda q:abs(np.log2(mean*1.10/q))); y=read(source(f0),f/f0,3.)
    # colour: soft top, a little more second harmonic, the husky breath of a reed
    y=y/np.sqrt((y**2).mean()); y=flt(y,4300,'low',1); y=y+.35*flt(y,[mean*1.6,mean*2.7],'band',1)
    nz=rng.standard_normal(N); nz=flt(nz,[260,5200],'band',1); br=tube(nz,f,.90); br=br/np.sqrt((br**2).mean()); hiss=flt(rng.standard_normal(N),[1200,6500],'band',1); hiss/=np.sqrt((hiss**2).mean())
    puffs=sum(np.exp(-((x-s-.02)/.035)**2)*(1. if i==0 or '.' in k else .45) for i,(s,p,d,k) in enumerate(ev))
    puff=np.exp(-((x-.05)/.055)**2)*.9
    out=y*amp**1.25+breath*(br*.045*(amp**.7)+hiss*HISS*(amp**.6)*(1+1.6*puffs)+br*.16*puff)
    return out*vol*.20, t
# ---- room
def dome(sec=3.4,f=3600,pre=.028):
    n=int(sec*1.25*SR); t=np.arange(n)/SR; o=[]
    for c in range(2):
        r=np.random.default_rng(40+c).standard_normal(n); lo=flt(r,900,'low',1)*np.exp(-6.9*t/sec); hi=flt(r,[900,f],'band',1)*np.exp(-6.9*t/(sec*.55)); ir=(lo*1.0+hi*1.1)*np.clip(t/.05,0,1)**.5
        for k in range(7): q=int((.013+.011*k+.004*c*(k%3))*SR); ir[q]+=.9*(.72**k)*(-1)**k*3
        o.append(np.concatenate([np.zeros(int(pre*SR)),ir/np.sqrt((ir**2).sum())]))
    return o
IR=dome()
def wet(x,k,ir=IR): 
    x=x if x.ndim==2 else np.stack([x,x],1); return x+k*np.stack([fftconvolve(x[:,c],ir[c])[:len(x)] for c in (0,1)],1)
def put(buf,x,t,pan=0.,g=1.):
    a=int(t*SR); n=min(len(x),len(buf)-a)
    if n<=0: return
    l=np.cos((pan+1)*np.pi/4)*1.414; r=np.sin((pan+1)*np.pi/4)*1.414
    if x.ndim==1: buf[a:a+n,0]+=x[:n]*l*g; buf[a:a+n,1]+=x[:n]*r*g
    else: buf[a:a+n]+=x[:n]*g*np.array([l,r])
# ---- the rest of the players
def drone(sec,notes,seed=1,bright=1.0):
    """long string, slowly breathing"""
    r=np.random.default_rng(seed); N=int(sec*SR); t=np.arange(N)/SR; o=np.zeros((N,2))
    for m,g in notes:
        f=440*2**((m+TR[0]-69)/12)
        for h in range(1,9):
            a=g*(1/h**1.55)*(bright if h>2 else 1)
            for c in (0,1):
                for d in (-1,1): lfo=.62+.38*np.sin(2*np.pi*t*r.uniform(.03,.10)+r.uniform(0,6.28)); o[:,c]+=a*.5*lfo*np.sin(2*np.pi*f*h*(1+d*r.uniform(.0003,.0013))*t+r.uniform(0,6.28))
    return o*.055
HARP={45:'harp_A2',59:'harp_B3',62:'harp_D4',52:'harp_E3',41:'harp_F2',65:'harp_F4',69:'harp_A4',72:'harp_C5',76:'harp_E5'}
_h={}
def pluck(m,vel=1.0,sec=5.5):
    m=m+TR[0]; k=min(HARP,key=lambda q:abs(q-m)); 
    if k not in _h:
        x=load(HARP[k]); a=int(np.argmax(np.abs(x)>.18*np.abs(x).max())); x=x[max(0,a-60):a+int(7*SR)]; x=flt(x,440*2**((k-69)/12)*.6,'high'); _h[k]=x/np.abs(x).max()
    x=_h[k]; r=2**((m-k)/12); y=read(np.pad(x,(4,8)),np.full(min(int(sec*SR),int((len(x)-10)/r)),r),4.); y=flt(y,2600+2600*vel,'low',1); n=len(y); t=np.arange(n)/SR; return y*np.exp(-t*.55)*np.clip((n/SR-t)/.6,0,1)*vel*.30
def drum(k,vel=1.0):
    n={'dum':'HDrumL_Hit_v3_rr1_Sum','dum2':'HDrumL_Hit_v3_rr2_Sum','big':'big_hit_mp_1','tak':'HDrumL_HitMuted_v3_rr2_Sum'}[k]
    if n not in _h: x=load(n); a=int(np.argmax(np.abs(x)>.1*np.abs(x).max())); x=x[max(0,a-80):]; m=min(len(x),int(2.2*SR)); x=x[:m]*np.clip((m-np.arange(m))/(.5*SR),0,1); _h[n]=x/np.abs(x).max()
    x=_h[n]; return flt(x,1500 if k=='tak' else 900,'low',1)*vel*.55
def glass(m,sec,seed):
    """soft swelling glow, two partials"""
    r=np.random.default_rng(seed); n=int(sec*SR); t=np.arange(n)/SR; f=440*2**((m-69)/12); e=np.sin(np.pi*np.clip(t/sec,0,1))**1.6; return np.stack([e*(np.sin(2*np.pi*f*(1+r.uniform(-.0008,.0008))*t+r.uniform(0,6))+.22*np.sin(2*np.pi*2*f*t+r.uniform(0,6))+.06*np.sin(2*np.pi*3.01*f*t)) for _ in (0,1)],1)*.030
def sea(sec,seed=5,period=11.):
    """own ocean: every wave comes in, breaks softly and runs back over the sand"""
    r=np.random.default_rng(seed); N=int(sec*SR); t=np.arange(N)/SR; o=np.zeros((N,2)); ts=[]; q=-4.
    while q<sec: ts.append((q,r.uniform(.6,1.),r.uniform(-.5,.5))); q+=period*r.uniform(.72,1.28)
    lo=[flt(r.standard_normal(N),[70,420],'band',1) for _ in (0,1)]; mi=[flt(r.standard_normal(N),[350,1500],'band',1) for _ in (0,1)]; hi=[flt(r.standard_normal(N),[1400,4200],'band',1) for _ in (0,1)]
    for b in (lo,mi,hi):
        for c in (0,1): b[c]/=np.sqrt((b[c]**2).mean())
    for s,g,p in ts:
        u=t-s; swell=np.where(u<4.2,np.exp(-((u-4.2)/1.7)**2),np.exp(-(u-4.2)/2.2)); br=np.where(u<4.6,np.exp(-((u-4.6)/.75)**2),np.exp(-(u-4.6)/1.7)); fo=np.where(u<5.6,np.exp(-((u-5.6)/.9)**2),np.exp(-(u-5.6)/2.4))
        for c in (0,1): w=g*(1+(p if c else -p)*.5); o[:,c]+=w*(lo[c]*swell*.10+mi[c]*br*.055+hi[c]*fo*.020)
    return o+np.stack([lo[c]*.012+mi[c]*.004 for c in (0,1)],1)
def finish(b,name,out,target=-21.,rate='72k',i=1.,o=4.):
    n=int(i*SR); m=int(o*SR); b=flt(b,38,'high'); b[:n]*=np.linspace(0,1,n)[:,None]; b[-m:]*=(np.cos(np.linspace(0,np.pi/2,m))**2)[:,None]; b=b/np.abs(b).max()*.8; w=f'/home/claude/tools/ney/{name}.wav'; sf.write(w,b,SR)
    import json; r=subprocess.run(['ffmpeg','-hide_banner','-i',w,'-af','loudnorm=print_format=json','-f','null','-'],capture_output=True,text=True).stderr; l=float(json.loads(r[r.rindex('{'):])['input_i']); g=target-l
    subprocess.run(['ffmpeg','-v','error','-y','-i',w,'-af',f'volume={g}dB,alimiter=limit=0.85:level=false','-c:a','libopus','-b:a',rate,'-map_metadata','-1',f'{out}/{name}.ogg'],check=True); print(name,round(len(b)/SR,1),'s gain',round(g,1),os.path.getsize(f'{out}/{name}.ogg')//1024,'KB',flush=True)
