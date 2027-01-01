import json,re,os,sys,numpy as np,soundfile as sf,time
import sherpa_onnx, jiwer
from scipy.signal import resample_poly
from parse_ru import load as texts,S
import asr
D='dl/sherpa-onnx-supertonic-3-tts-int8-2026-05-11/'
def tts():
    c=sherpa_onnx.OfflineTtsConfig(model=sherpa_onnx.OfflineTtsModelConfig(supertonic=sherpa_onnx.OfflineTtsSupertonicModelConfig(duration_predictor=D+'duration_predictor.int8.onnx',text_encoder=D+'text_encoder.int8.onnx',vector_estimator=D+'vector_estimator.int8.onnx',vocoder=D+'vocoder.int8.onnx',tts_json=D+'tts.json',unicode_indexer=D+'unicode_indexer.bin',voice_style=D+'voice.bin'),num_threads=2))
    return sherpa_onnx.OfflineTts(c)
E=tts(); SR=E.sample_rate
def spoken(t):
    t=t.replace(' (с)',', мир ему и благословение,').replace(' (а)',', мир ему,').replace(' (рж)',', да будет доволен ею Аллах,').replace(' (р)',', да будет доволен им Аллах,')
    t=re.sub('[«»„“"]','',t); t=re.sub(r'\s+[—–]\s+',', ',t)
    t=re.sub(r',\s*([.!?:;,])',r'\1',t); t=re.sub(r'([.!?:;]),',r'\1',t); t=re.sub(r'\s+([.,!?:;])',r'\1',t)
    return re.sub(r'\s+',' ',t).strip()
def chunks(t,mx=230):
    s=re.split(r'(?<=[.!?])\s+',re.sub(r'([.!?])([»“])',r'\2\1',t)); s=[spoken(x) for x in s if x.strip()]
    out=[]
    for x in s:
        if out and len(out[-1])+len(x)<mx: out[-1]+=' '+x
        else: out.append(x)
    return out
def gen(text,sid,steps,speed):
    g=sherpa_onnx.GenerationConfig(); g.sid=sid; g.num_steps=steps; g.speed=speed; g.silence_scale=1.0; g.extra={'lang':'ru'}
    a=np.array(E.generate(text,g).samples,dtype=np.float32)
    i=np.flatnonzero(np.abs(a)>.008)
    if len(i)==0: return a
    a=a[max(0,i[0]-1200):i[-1]+2600].copy(); f=400; a[:f]*=np.linspace(0,1,f); a[-f:]*=np.linspace(1,0,f); return a
F=lambda t:' '.join(re.sub('[^а-я ]',' ',t.lower().replace('ё','е')).split())
def heard(a): return F(asr.run_all(resample_poly(a,160,441).astype(np.float32)) if hasattr(asr,'run_all') else asr.giga(resample_poly(a,160,441).astype(np.float32)))
LOG=[]
def best(text,sid,steps=10,speed=.93):
    b=None
    for k in range(4):
        a=gen(text,sid,steps+2*k,speed); h=heard(a); e=jiwer.cer(F(text),h or 'х')
        if b is None or e<b[0]: b=(e,a,h)
        if e<.03: break
    LOG.append((round(b[0],3),k,text,b[2])); return b[1]
sil=lambda s:np.zeros(int(s*SR),np.float32)
def story(r,sid):
    parts=[r['t']]+r['b']+['Урок этой истории. '+r['l']]; out=[sil(.25)];n=len(out[0]);t=[]
    for k,p in enumerate(parts):
        t.append(n/SR)
        for x in chunks(p):
            if x[-1] not in '.!?': x+='.'
            a=best(x,sid); out+=[a,sil(.28)]; n+=len(a)+int(.28*SR)
        g=.8 if k==0 or k==len(parts)-2 else .45
        out.append(sil(g)); n+=int(g*SR)
    return np.concatenate(out),t
if __name__=='__main__':
    R=texts(); sid=int(os.environ.get('SID','6')); ids=sys.argv[1:] or [s['id'] for s in S]
    o=os.environ.get('OUT','wav/ru'); os.makedirs(o,exist_ok=True); tf=o+'/times.json'
    T=json.load(open(tf)) if os.path.exists(tf) else {}
    for i in ids:
        if i in T: continue
        t0=time.time(); LOG.clear(); a,t=story(R[i],sid); sf.write(f'{o}/{i}.wav',a,SR,subtype='PCM_16')
        T[i]=[round(x,2) for x in t]+[round(len(a)/SR,2)]; json.dump(T,open(tf,'w'))
        bad=[l for l in LOG if l[0]>.05]; print(i,round(len(a)/SR),'s in',round(time.time()-t0),'mean cer %.3f'%np.mean([l[0] for l in LOG]),flush=True)
        for l in bad: print('   ',l,flush=True)
