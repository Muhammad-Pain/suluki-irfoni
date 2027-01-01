import json,re,os,sys,numpy as np,onnxruntime as ort,soundfile as sf
import tgphon; tgphon.norm=lambda t:t
from tgphon import phon
from tgnorm import sentences
S=json.load(open('/home/claude/suluki-irfoni/app/src/main/assets/stories/stories.json'))['stories']
V=os.environ.get('V','ganji'); d=f'dl/vits-piper-fa_IR-{V}-medium/fa_IR-{V}-medium.onnx'
m=json.load(open(d+'.json'))['phoneme_id_map']
so=ort.SessionOptions(); so.intra_op_num_threads=1
SES=ort.InferenceSession(d,so)
LS,NS,NW=1.12,.45,.55
def synth(ipa):
    ids=[1,0]
    for c in ipa:
        if c in m: ids+=m[c]+[0]
    ids.append(2)
    a=SES.run(None,{'input':np.array([ids],dtype=np.int64),'input_lengths':np.array([len(ids)]),'scales':np.array([NS,LS,NW],dtype=np.float32)})[0].squeeze()
    q=np.abs(a)>.01; i=np.flatnonzero(q); a=a[max(0,i[0]-700):i[-1]+1500]
    f=200; a[:f]*=np.linspace(0,1,f); a[-f:]*=np.linspace(1,0,f); return a
sil=lambda s:np.zeros(int(s*22050),np.float32)
def story(s):
    """Returns sound and the start second of each part: title, paragraphs, lesson."""
    parts=[s['t']+'.']+s['b'].split('\n')+['Ибрат. '+s['l']]
    out=[sil(.25)];t=[];n=len(out[0])
    for k,p in enumerate(parts):
        t.append(n/22050)
        for x in sentences(p):
            a=synth(phon(x)); g=.42 if x[-1] in '.!?' else .22
            out+=[a,sil(g)]; n+=len(a)+int(g*22050)
        g=.75 if k==0 or k==len(parts)-2 else .45
        out.append(sil(g)); n+=int(g*22050)
    return np.concatenate(out),t
if __name__=='__main__':
    os.makedirs('wav/tj',exist_ok=True); T={}
    w,nw=int(sys.argv[1]),int(sys.argv[2])
    for i,s in enumerate(S):
        if i%nw!=w: continue
        a,t=story(s); sf.write(f"wav/tj/{s['id']}.wav",a,22050); T[s['id']]=[round(x,2) for x in t]+[round(len(a)/22050,2)]
    json.dump(T,open(f'wav/tj_{w}.json','w')); print(w,sum(v[-1] for v in T.values())/60,'min')
