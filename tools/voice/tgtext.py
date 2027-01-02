"""Text of the articles and hadiths → what the Tajik voice says. Builds on tgnorm.spoken."""
import re
from tgnorm import spoken as base,num
HAD='Бухорӣ|Муслим|Тирмизӣ|Насоӣ|Аҳмад|Нававӣ|Абӯдовуд|Ибни Моҷа'
ORD={'се':'сеюм','сӣ':'сиюм'}
def ordn(n):
    w=num(n); l=w.split()[-1]
    if l=='як': return w+'ум'
    if l=='ду': return w+'юм'
    if l in ORD: return w[:-len(l)]+ORD[l]
    return w+'ум'
def prep(t):
    t=re.sub(r'[\u0600-\u06ff\ufb50-\ufdff\ufe70-\ufeff]+','',t)
    t=t.replace('(с.а.в.)','(с)').replace('“','«').replace('”','»').replace('боби I)','боби аввал)')
    t=t.replace('33+33+34','сию се, сию се ва сию чор').replace('33–33–34','сию се, сию се ва сию чор').replace('1,8 км','як бутуну аз даҳ ҳашт километр')
    t=re.sub(r'» (\([^)]*\))-(ро|и)\b',r'»-\2 \1',t)
    t=re.sub(r'\((?:%s)[, ]+\d+\)'%HAD,lambda m:'('+('ривояти '+re.match(r'\((%s)'%HAD,m[0])[1])+')',t)
    t=re.sub(r'\((Тирмизӣ) 747 — ',r'(ривояти \1: ',t)
    t=re.sub(r'\(([А-ЯҒӢҚӮҲҶЁ][а-яёғӣқӯҳҷ]+),? (\d+)(?=[):])',lambda m:f'(сураи {m[1]}, ояти {num(int(m[2]))}',t)
    t=re.sub(r'ваф\. тақр\. (\d+)',r'вафоташ тақрибан соли \1',t); t=re.sub(r'ваф\. (\d+)',r'вафоташ соли \1',t)
    t=re.sub(r'вафот тақрибан (\d+)',r'вафоташ тақрибан соли \1',t)
    t=t.replace('тақр. ','тақрибан ').replace('ниг. ','нигаред ба ').replace('Ниг. ','Нигаред ба ')
    t=re.sub(r'\((тақрибан )?(\d{3,4})[–-](\d{3,4})\)',lambda m:f'({m[1] or ""}солҳои {m[2]}–{m[3]})',t)
    t=re.sub(r'\((\d{4})\)',r'(соли \1)',t)
    t=re.sub(r'(ҳадиси) (\d+)-и\b',lambda m:m[1]+' '+ordn(int(m[2]))+'и',t)
    t=re.sub(r'(\d+)-(ум\w*)',lambda m:ordn(int(m[1]))[:-2]+m[2],t)
    o=[]
    for l in t.split('\n'):
        l=re.sub(r'^\s*•\s*','',l).strip()
        if not l: o.append(''); continue
        l=re.sub(r'^(\d{1,2})[.)]\s+',lambda m:ordn(int(m[1])).capitalize()+': ',l)
        l=re.sub(r'(?<![\d(])(\d{1,2})\)\s',lambda m:ordn(int(m[1]))+': ',l); l=re.sub(r'\((\d{1,2})\)\s?',lambda m:ordn(int(m[1]))+': ',l)
        if l[-1] not in '.!?:;,…' : l=re.sub(r'(»?)$',r'\1.',l,count=1) if l[-1]!='»' or l[-2] not in '.!?…' else l
        o.append(l)
    t='\n'.join(o)
    t=re.sub(r'(\d+)%',r'\1 фоиз',t).replace('°',' дараҷа').replace('→',', ').replace(' км',' километр').replace('/',' ё ').replace('+',' ва ')
    t=re.sub(r'(\d)\.(?=\s*$)',r'\1.',t)
    return t
def spoken(t):
    t=base(prep(t) if '\n' not in t else '\n'.join(prep(t).split('\n')))
    return t.replace('…','.')
def sentences(t,most=330):
    t=re.sub(r'([.!?…])»',r'»\1',prep(t)); out=[]
    for s in re.split(r'(?<=[.!?;])\s+',re.sub(r'\s+',' ',base(t).replace('…','.'))):
        while len(s)>most:
            c=[m.end() for m in re.finditer(r'[:,]\s',s) if 60<m.end()<most and len(s)-m.end()>35]
            if not c: break
            k=min(c,key=lambda x:abs(x-min(len(s)/2,most*.7))); out.append(s[:k].strip()); s=s[k:]
        s=s.strip(' ,;')
        if re.search('[а-яёғӣқӯҳҷ]',s.lower()): out.append(s if s[-1] in '.!?:;,' else s+'.')
    return out
if __name__=='__main__':
    from articles import load,hadiths
    A=[x for x in load() if x[0]!='about_app']+hadiths(); n=0
    for x in A:
        src=x[1]+'.\n'+x[2]
        for raw in src.split('\n'):
            for s in sentences(raw):
                n+=len(s)
                if re.search(r'[^а-яёғӣқӯҳҷ .,!?:;\-]',s.lower()): print('ODD',x[0],s[:200])
            if re.search(r'\d',raw): print(x[0],'|',raw[:330],'\n      =>',' ¦ '.join(sentences(raw))[:420])
    print(n)
