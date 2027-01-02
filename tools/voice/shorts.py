"""Records again the texts where a short phrase (a heading, «Гуфт: Не.») was not clear. A short phrase is now spoken together with its
neighbour and cut out, so the voice has time to pronounce it. What is clearest to the speech recognition in its place is taken.
python shorts.py part parts"""
import sys,json,os,re,numpy as np,soundfile as sf,jiwer,glob
from scipy.signal import resample_poly
import sirender as R
from sirender import M,SR,trim,fold,skel,sil,jobs,say
from tgtext import sentences
import asr
LAT=dict(zip('bptsxhdzrjqkfgglmnvwcy','бптсххдзржккфгглмнввк'))
def lat(t):
    t=t.lower()
    for a,b in(('sh','ш'),('ch','ч'),('kh','х'),('gh','к'),('š','ш'),('ś','ш'),('č','ч'),('ş','ш')): t=t.replace(a,b)
    return ''.join(LAT.get(c,c) for c in t)
def err(x,a):
    h=asr.omni(resample_poly(a,1,3).astype('float32'))
    l=lat(h).translate(str.maketrans('aeiouüöəоê','аеиоууоаое'))
    return min(jiwer.cer(fold(x),fold(h) or 'х'),jiwer.cer(fold(x),fold(l) or 'х'),jiwer.cer(skel.tj(x) or 'х',skel.fa(lat(h)) or 'ж')+.01),h
def tts(m,x,r=None):
    kw={'text':x} if r is None else {'ssml_text':f'<speak><prosody rate="{r}">{x}</prosody></speak>'}
    return m.apply_tts(speaker=R.SP,sample_rate=SR,**kw).numpy()
def cut(a,x,y,first=True):
    """the place of the pause between x and y in the audio of «x y»"""
    w=int(.02*SR); e=np.array([np.abs(a[i:i+w]).max() for i in range(0,len(a)-w,w)]); q=e<.012
    want=len(x)/(len(x)+len(y))*len(e); best=None;i=0
    while i<len(q):
        if q[i]:
            j=i
            while j<len(q) and q[j]: j+=1
            if i>3 and j<len(q)-3 and j-i>=5:
                s=(j-i)-abs((i+j)/2-want)*.35
                if best is None or s>best[0]: best=(s,(i+j)//2*w)
            i=j
        else: i+=1
    return best and best[1]
def short(x,n,p):
    """x: the short phrase, n: what follows, p: what stands before"""
    C=[]
    for m in M:
        for ctx,fst in((n,True),(p,False)):
            if not ctx: continue
            try:
                a=tts(m,(x+' '+ctx) if fst else (ctx+' '+x)); k=cut(a,*((x,ctx) if fst else (ctx,x)))
                if k: C.append(trim(a[:k] if fst else a[k:]))
            except Exception: pass
        for r in(None,'92%','85%'):
            try: C.append(trim(tts(m,x,r)))
            except Exception: pass
    y=n or p
    if not y: return None
    b=say(y)[0]; best=None
    for i,a in enumerate(C):
        if not .25<len(a)/SR<1+len(x)*.16: continue
        z=np.concatenate([sil(.2),a,sil(.35),b] if n else [sil(.2),b,sil(.35),a]+[sil(.2)]); e1,_=err((x+' '+y) if n else (y+' '+x),z); e2,h=err(x,np.concatenate([sil(.3),a,sil(.3)])); e=e1*len(x+y)/len(x)+.5*e2
        if best is None or e<best[0]-.03: best=(e,a,h,i,e2)
    return best
def record(parts):
    Q=[sentences(p) for p in parts]; F=[x for q in Q for x in q]; out=[sil(.25)]; t=[]; n=len(out[0]); i=-1; note=[]
    for k,q in enumerate(Q):
        t.append(round(n/SR,2))
        for x in q:
            i+=1; a,_=say(x)
            if len(x)<46 and err(x,a)[0]>.1:
                nx=F[i+1] if i+1<len(F) and len(F[i+1])<300 else ''; pv=F[i-1] if i and len(F[i-1])<300 else ''
                s=short(x,nx,pv)
                if s: a=s[1]; note.append((round(s[0],2),round(s[4],2),s[3],x,s[2]))
            g=.5 if x[-1] in '.!?' else .25
            out+=[a,sil(g)]; n+=len(a)+int(g*SR)
        g=.7 if k==0 or k==len(Q)-2 else .4
        out.append(sil(g)); n+=int(g*SR)
    return np.concatenate(out),t+[round(n/SR,2)],note
if __name__=='__main__':
    w,nw=int(sys.argv[1]),int(sys.argv[2]); IDS=open('redo.txt').read().split(); tf=f'wav/si/r{w}.json'; T=json.load(open(tf)) if os.path.exists(tf) else {}
    J={f'{k}/{i}':p for k,i,p in jobs()}
    os.makedirs('wav/new/tj',exist_ok=True); os.makedirs('wav/new/read',exist_ok=True)
    for c,id in enumerate(IDS):
        if c%nw!=w or any(id in json.load(open(f)) for f in glob.glob('wav/si/r*.json')): continue
        a,t,note=record(J[id]); sf.write(f'wav/new/{id}.wav',a,SR,subtype='PCM_16'); T[id]=t; json.dump(T,open(tf,'w'))
        print(id,round(t[-1]),'s',flush=True)
        for z in note: print('   ',*z,sep=' | ',flush=True)
