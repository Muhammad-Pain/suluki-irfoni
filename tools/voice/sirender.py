"""Records the stories, articles and hadiths with the Tajik voice of Silero (v5_cis_base, tgk_safarhuja) and checks every
sentence with speech recognition: python sirender.py part parts"""
import torch,os,sys,json,re,numpy as np,jiwer,soundfile as sf,warnings
warnings.filterwarnings('ignore')
from scipy.signal import resample_poly
import sherpa_onnx
import asr,skel; skel.norm=lambda t:t
from tgtext import sentences
from articles import load,hadiths
torch.set_num_threads(1)
SR=48000; SP=os.environ.get('SP','tgk_safarhuja'); OUT=os.environ.get('OUT','wav/si')
d='dl/sherpa-onnx-omnilingual-asr-1600-languages-300M-ctc-v2-int8-2026-02-05/'
asr.OM=sherpa_onnx.OfflineRecognizer.from_omnilingual_asr_ctc(model=d+'model.int8.onnx',tokens=d+'tokens.txt',num_threads=1)
M=[torch.package.PackageImporter(f'silero/v5_cis_base{n}.pt').load_pickle('tts_models','model') for n in('_nostress','')]
def fold(t):
    t=t.lower().translate(str.maketrans({'ӣ':'и','ӯ':'у','ъ':'','ё':'йо','ю':'йу','я':'йа','э':'е','-':' '}))
    t=re.sub(r'[^а-яғқҳҷ ]',' ',t); return re.sub(r'(.)\1+',r'\1',''.join(t.split()))
def trim(a):
    i=np.flatnonzero(np.abs(a)>.006); a=a[max(0,i[0]-1400):i[-1]+2600].copy()
    f=480; a[:f]*=np.linspace(0,1,f); a[-f:]*=np.linspace(1,0,f); return a
def err(x,a):
    h=asr.omni(resample_poly(a,1,3).astype('float32'))
    return min(jiwer.cer(fold(x),fold(h) or 'х'),jiwer.cer(skel.tj(x) or 'х',skel.fa(h) or 'ж')+.02),h
LOG=[]
def say(x):
    best=None
    for m,r in((M[0],None),(M[1],None),(M[0],'94%'),(M[1],'94%'),(M[0],'90%')):
        kw={'text':x} if r is None else {'ssml_text':f'<speak><prosody rate="{r}">{x}</prosody></speak>'}
        try: a=trim(m.apply_tts(speaker=SP,sample_rate=SR,**kw).numpy())
        except Exception as e: LOG.append((9,x,repr(e))); continue
        e,h=err(x,a)
        if best is None or e<best[0]-.02: best=(e,a,h)
        if best[0]<=.07: break
    if best[0]>.12: LOG.append((round(best[0],2),x,best[2]))
    return best[1],best[0]
sil=lambda s:np.zeros(int(s*SR),np.float32)
def record(parts):
    out=[sil(.25)]; t=[]; n=len(out[0]); E=C=0
    for k,p in enumerate(parts):
        t.append(round(n/SR,2))
        for x in sentences(p):
            a,e=say(x); E+=e*len(x); C+=len(x)
            g=.5 if x[-1] in '.!?' else .25
            out+=[a,sil(g)]; n+=len(a)+int(g*SR)
        g=.7 if k==0 or k==len(parts)-2 else .4
        out.append(sil(g)); n+=int(g*SR)
    return np.concatenate(out),t+[round(n/SR,2)],E/max(C,1)
def jobs():
    S=json.load(open('/home/claude/suluki-irfoni/app/src/main/assets/stories/stories.json'))['stories']
    J=[('tj',s['id'],[s['t']+'.']+s['b'].split('\n')+['Ибрат. '+s['l']]) for s in S]
    J+=[('read',i,[t+'.']+[p for p in b.split('\n') if p.strip()]) for i,t,b,_ in load() if i!='about_app']
    J+=[('read',i,[t+'.']+[p for p in b.split('\n') if p.strip()]+(['Дарс барои солик. '+l] if l.strip() else [])) for i,t,b,l in hadiths()]
    return J
if __name__=='__main__':
    w,nw=int(sys.argv[1]),int(sys.argv[2]); tf=f'{OUT}/t{w}.json'; os.makedirs(OUT+'/tj',exist_ok=True); os.makedirs(OUT+'/read',exist_ok=True)
    T=json.load(open(tf)) if os.path.exists(tf) else {}
    for i,(k,id,parts) in enumerate(jobs()):
        if i%nw!=w or f'{k}/{id}' in T: continue
        a,t,e=record(parts); sf.write(f'{OUT}/{k}/{id}.wav',a,SR,subtype='PCM_16'); T[f'{k}/{id}']=t
        json.dump(T,open(tf,'w')); print(k,id,round(t[-1]),'s err %.3f'%e,flush=True)
        for l in LOG: print('    ',*l,sep=' | ',flush=True)
        LOG.clear()
