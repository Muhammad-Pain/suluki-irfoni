"""Tajik Cyrillic -> the phoneme set the Persian Piper voices were trained on."""
import re
V='аеёиӣоуӯэюя'
CONS={'б':'b','в':'v','г':'ɡ','ғ':'q1','д':'d','ж':'ʒ','з':'z','й':'j','к':'k','қ':'q1','л':'l','м':'m','н':'n','п':'p','р':'r','с':'s','т':'t','ф':'f','х':'x','ҳ':'h','ч':'tʃ','ҷ':'dʒ','ш':'ʃ','ц':'ts','щ':'ʃ','ь':''}
VOW={'а':'a','о':'ɑ','и':'i','ӣ':'iː','у':'u','ӯ':'uː','э':'e','е':'e'}
ENCL=('ро','ам','ат','аш','амон','атон','ашон','анд','ем','ед')
NOSTRESS={'ва','ба','аз','дар','бо','то','ки','ро','ё','бар','барои','чун','агар','аммо','вале','ҳам','ин','он','чӣ','ҳар','ман','ту','ӯ','мо','шумо','онҳо','бе','на'}
def word(w):
    syl=[i for i,c in enumerate(w) if c in V]
    st=None
    if syl and not (w in NOSTRESS and len(syl)<=1):
        k=len(syl)-1
        if len(syl)>1:
            if w.startswith('на') and len(syl)>2 and (w[2:4] in('ме','мӯ') or w.endswith(('ам','ем','ед','анд','ист','ад','уд','ид','т','д'))): k=0
            elif w.startswith('ме') and len(syl)>=2: k=0
            elif w.endswith('ро') : k-=1
            elif w.endswith('и') and w[-2] not in V: k-=1
            elif w.endswith(('ҳои',)): k-=1
            elif w.endswith(('амон','атон','ашон')) and len(syl)>3: k-=2
            elif w.endswith(('аш','анд')) and len(syl)>1: k-=1
        st=syl[max(k,0)]
    out=[]
    i=0
    while i<len(w):
        c=w[i]; prev=w[i-1] if i else ''
        s='ˈ' if i==st else ''
        if c in CONS: out.append(CONS[c])
        elif c=='ъ':
            nxt=w[i+1] if i+1<len(w) else ''
            if prev in V and nxt and nxt not in V: out.append('ː')     # маънӣ -> maːni
            elif nxt in V and prev and prev not in V: out.append('ʔ')
            elif nxt in V: out.append('ʔ')
        elif c=='ё': out.append('j'+s+'ɑ')
        elif c=='я': out.append('j'+s+'a')
        elif c=='ю': out.append('j'+s+'u')
        elif c=='е' and (i==0 or prev in V or prev=='ъ'): out.append('j'+s+'e')
        elif c in VOW: out.append(s+VOW[c])
        i+=1
    return ''.join(out)
NUM={}
def norm(t):
    t=t.replace('(с)','саллаллоҳу алайҳи ва саллам').replace('(а)','алайҳиссалом').replace('(р.)','раҳматуллоҳи алайҳ').replace('(р)','разияллоҳу анҳу').replace('(қ.с.)','қуддиса сирруҳу')
    return t
def phon(t):
    t=norm(t).lower()
    toks=re.findall(r"[а-яёғӣқӯҳҷ]+(?:-[а-яёғӣқӯҳҷ]+)*|[.,!?;:—…]",t)
    out=[]
    for k in toks:
        if re.match(r'[.,!?;:—…]',k): 
            p={'—':',','…':'.',';':','}.get(k,k)
            if out: out[-1]+=p
        else: out.append(''.join(word(x) for x in k.split('-')))
    return ' '.join(out)
if __name__=='__main__':
    print(phon('Дар ҳамон сол, дар рӯзи душанбе, дар моҳи Рабеъ-ул-аввал Муҳаммад (с) таваллуд шуд. Падараш Абдуллоҳ пеш аз таваллуди ӯ вафот карда буд. Онҳоро намедонист; маънӣ, мӯъмин, саҳоба.'))
