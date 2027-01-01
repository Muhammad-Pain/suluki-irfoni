import re
ONES=['','як','ду','се','чор','панҷ','шаш','ҳафт','ҳашт','нӯҳ','даҳ','ёздаҳ','дувоздаҳ','сездаҳ','чордаҳ','понздаҳ','шонздаҳ','ҳабдаҳ','ҳаждаҳ','нуздаҳ']
TENS=['','','бист','сӣ','чил','панҷоҳ','шаст','ҳафтод','ҳаштод','навад']
def num(n):
    p=[]
    if n>=1000: p.append(('' if n//1000==1 else num(n//1000)+' ')+'ҳазор'); n%=1000
    if n>=100: p.append(('' if n//100==1 else ONES[n//100])+'сад'); n%=100
    if n>=20: p.append(TENS[n//10]); n%=10
    if n: p.append(ONES[n])
    o=''
    for i,x in enumerate(p):
        if i==0: o=x
        else:
            pr=o[-1]; o+=('ю ' if pr in 'аоуӯиӣ' else 'у ')+x
    return o
FEM=('Хадиҷа','Оиша','Фотима','Заҳро','Сумайя')
def spoken(t):
    def r(m):
        w=m.group(1); 
        if w.startswith('Абуҳанифа'): return w+', раҳматуллоҳи алайҳ,'
        return w+(', разияллоҳу анҳо,' if w.startswith(FEM) else ', разияллоҳу анҳу,')
    t=t.replace('(Мусъаб)',', Мусъаб,').replace('(ҳар ҷондор)',', яъне ҳар ҷондор,')
    t=re.sub(r'(\S+) \(р\)',r,t)
    t=re.sub(r' \(с\)(-?)',lambda m:', саллаллоҳу алайҳи ва саллам,'+m.group(1),t)
    t=re.sub(r' \(а\)',', алайҳиссалом,',t)
    t=t.replace('33–33–34','сию се, сию се, сию чор')
    t=re.sub(r'(\d+)[–-](\d+)',lambda m:num(int(m[1]))+' то '+num(int(m[2])),t)
    t=re.sub(r'\d+',lambda m:num(int(m.group())),t)
    t=re.sub(r'\s*\(([^)]*)\)',r', \1,',t)
    t=re.sub(r' [—–] ',', ',t).replace('—',', ')
    t=re.sub(r'[«»"]','',t)
    t=re.sub(r',\s*([.!?:;,])',r'\1',t); t=re.sub(r',(\s*,)+',',',t); t=re.sub(r'\s+([.,!?:;])',r'\1',t)
    return re.sub(r'\s+',' ',t).strip()
def sentences(t):
    """Cut at sentence ends first, then long ones at commas and colons."""
    t=re.sub(r'([.!?])»',r'»\1',t)
    out=[]
    for s in re.split(r'(?<=[.!?;])\s+',spoken(t)):
        while len(s)>190:
            c=[m.end() for m in re.finditer(r'[:,]\s',s) if 60<m.end()<190 and len(s)-m.end()>35]
            if not c: break
            k=min(c,key=lambda x:abs(x-min(len(s)/2,140))); out.append(s[:k].strip()); s=s[k:]
        if s.strip(): out.append(s.strip())
    return out
if __name__=='__main__':
    for x in ('Соли 1619 подшоҳ Ҷаҳонгир','Расулуллоҳро (с) огоҳ кард.','Хадиҷа (р) ва Абӯбакр (р) омаданд.','ин тасбеҳи 33–33–34 аст','«Набӣ» — гуфт (а).'): print(sentences(x))
