import json,re,glob
S=json.load(open('/home/claude/suluki-irfoni/app/src/main/assets/stories/stories.json'))['stories']
def load():
    R={}
    for f in sorted(glob.glob('ru/?.txt')):
        cur=None
        for l in open(f,encoding='utf8').read().split('\n'):
            if l.startswith('@'): cur=R.setdefault(l[1:].strip(),{'b':[]})
            elif l.startswith('T '): cur['t']=l[2:].strip()
            elif l.startswith('L '): cur['l']=l[2:].strip()
            elif l.strip(): cur['b'].append(l.strip())
    return R
if __name__=='__main__':
    R=load(); ids=[s['id'] for s in S]
    print('missing',[i for i in ids if i not in R],'extra',[i for i in R if i not in ids])
    n=0
    for s in S:
        r=R.get(s['id']); 
        if not r: continue
        a,b=len(s['b'].split('\n')),len(r['b']); ra=sum(map(len,r['b']))/len(s['b'])
        n+=sum(map(len,r['b']))+len(r['t'])+len(r['l'])
        if a!=b or ra<.8 or ra>1.25: print(s['id'],a,b,round(ra,2))
    t=' '.join(' '.join(r['b'])+r['t']+r['l'] for r in R.values())
    print(n, sorted(set(re.findall(r'[^а-яА-ЯёЁ0-9 .,!?:;«»„“()—-]',t))), set(re.findall(r'\([^)]*\)',t)), re.findall(r'.{20}\d.{10}',t)[:5])
