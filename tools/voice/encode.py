"""High-pass, light compression, even loudness, mono Opus in Ogg: python encode.py tj|read|ru [ids…]"""
import subprocess,sys,json,os,re
L=sys.argv[1]; A='/home/claude/suluki-irfoni/app/src/main/assets/stories'
os.makedirs(f'{A}/{L}',exist_ok=True)
if L!='ru': T={k.split('/')[1]:v for w in(0,1) for k,v in json.load(open(f'wav/si/t{w}.json')).items() if k.startswith(L+'/')}
else: T=json.load(open('wav/ru/times.json'))
EQ={'tj':'highpass=f=60','read':'highpass=f=60','ru':'highpass=f=60,equalizer=f=6500:t=q:w=1.5:g=-1.5'}[L]
C=',acompressor=threshold=-22dB:ratio=2.2:attack=12:release=180:makeup=1'
ids=sys.argv[2:] or [i for i in T if not os.path.exists(f'{A}/{L}/{i}.ogg')]
for i in ids:
    w=f'wav/{"ru" if L=="ru" else "si/"+L}/{i}.wav'
    r=subprocess.run(['ffmpeg','-hide_banner','-i',w,'-af',EQ+C+',ebur128','-f','null','-'],capture_output=True,text=True).stderr
    lu=float(re.findall(r'I:\s+(-?[\d.]+) LUFS',r)[-1]); g=-18-lu
    subprocess.run(['ffmpeg','-v','error','-y','-i',w,'-af',f'{EQ}{C},volume={g:.2f}dB,alimiter=limit=0.84:level=false,aresample=48000','-ac','1','-c:a','libopus','-b:a','18k','-vbr','on','-application','voip','-frame_duration','60','-map_metadata','-1','-bitexact',f'{A}/{L}/{i}.ogg'],check=True)
    print(i,round(lu,1),os.path.getsize(f'{A}/{L}/{i}.ogg')//1024,'KB',flush=True)
