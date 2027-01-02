"""Clear sound for the small loudspeaker of a phone (less boom, more of the consonants), even loudness, mono Opus in Ogg: python encode.py tj|read|ru [ids…]"""
import subprocess,sys,json,os,re
L=sys.argv[1]; A='/home/claude/suluki-irfoni/app/src/main/assets/stories'
os.makedirs(f'{A}/{L}',exist_ok=True)
if L!='ru':
    T={k.split('/')[1]:v for w in(0,1) for k,v in json.load(open(f'wav/si/t{w}.json')).items() if k.startswith(L+'/')}
else: T=json.load(open('wav/ru/times.json'))
# measured with speech recognition through a phone loudspeaker in a noisy room: 2.4 % of the letters are lost instead of 3.3 %
TJ='highpass=f=80,equalizer=f=280:t=q:w=1:g=-2,equalizer=f=3000:t=q:w=1:g=3.5,equalizer=f=5500:t=q:w=1.2:g=2,acompressor=threshold=-24dB:ratio=3:attack=8:release=140:makeup=1'
F=TJ if L!='ru' else 'highpass=f=60,equalizer=f=6500:t=q:w=1.5:g=-1.5,acompressor=threshold=-22dB:ratio=2.2:attack=12:release=180:makeup=1'
LU=-16 if L!='ru' else -18
def wav(i):
    if L=='ru': return f'wav/ru/{i}.wav'
    n=f'wav/new/{L}/{i}.wav'; return n if os.path.exists(n) else f'wav/si/{L}/{i}.wav'
ids=sys.argv[2:] or [i for i in T if not os.path.exists(f'{A}/{L}/{i}.ogg')]
for i in ids:
    w=wav(i)
    r=subprocess.run(['ffmpeg','-hide_banner','-i',w,'-af',F+',ebur128','-f','null','-'],capture_output=True,text=True).stderr
    lu=float(re.findall(r'I:\s+(-?[\d.]+) LUFS',r)[-1]); g=LU-lu
    subprocess.run(['ffmpeg','-v','error','-y','-i',w,'-af',f'{F},volume={g:.2f}dB,alimiter=limit=0.84:level=false,aresample=48000','-ac','1','-c:a','libopus','-b:a','18k','-vbr','on','-application','voip','-frame_duration','60','-map_metadata','-1','-bitexact',f'{A}/{L}/{i}.ogg'],check=True)
    print(i,round(lu,1),os.path.getsize(f'{A}/{L}/{i}.ogg')//1024,'KB',flush=True)
