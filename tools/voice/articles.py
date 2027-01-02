"""Articles and translated hadiths of the app: load() -> [(file id, title, body)]"""
import re,glob,json,os
P='/home/claude/suluki-irfoni/app/src/main/'
def strings(s,i):
    """Value of a Kotlin string expression "…" + "…" from i."""
    o=''
    while True:
        m=re.match(r'\s*"((?:[^"\\]|\\.)*)"\s*(\+)?',s[i:])
        if not m: raise ValueError(s[i:i+80])
        o+=m[1]; i+=m.end()
        if not m[2]: break
    return o.replace('\\n','\n').replace('\\"','"').replace('\\$','$').replace('\\\\','\\')
def load():
    out=[]
    for f in sorted(glob.glob(P+'java/tj/suluki/irfoni/data/content/*.kt')):
        s=open(f).read()
        for m in re.finditer(r'\bArticle\(\s*\n?\s*(?:id\s*=\s*)?"',s):
            k=s.index('"',m.start()); idv=re.match(r'"([^"]+)"',s[k:])[1]
            e=s.find('\n    ),',k); blk=s[k:e if e>0 else None]
            t=re.search(r'title\s*=\s*',blk); b=re.search(r'body\s*=\s*',blk)
            if t and b: out.append((idv,strings(blk,t.end()),strings(blk,b.end()),os.path.basename(f))); continue
            # Article("id", ArticleCategory.X, "title", "summary", """body""".trimIndent()…)
            m2=re.match(r'"[^"]+",\s*ArticleCategory\.\w+,\s*',blk); q=m2.end(); ti=strings(blk,q)
            g=re.search(r'"""([\s\S]*?)"""(\.trimIndent\(\))?',s[k:])
            bt=g[1]
            if g[2]:
                import textwrap; bt=textwrap.dedent(bt.strip('\n')).strip('\n') if not bt.strip('\n').startswith(tuple('АБВГДЕЖЗИКЛМНОПРСТУФХЧШЭЮЯҚҲҶӢӮҒ«')) else bt.strip('\n')
            out.append((idv,ti,bt,os.path.basename(f)))
    return out
def hadiths():
    o=[]
    for c in('nawawi','qudsi'):
        for h in json.load(open(f'{P}assets/hadith/{c}.json')): o.append((f"hd_{c}_{h['n']}",h['t'],h['tj'],h.get('l','')))
    return o
if __name__=='__main__':
    H=hadiths(); print('hadiths',len(H),sum(len(x[1])+len(x[2]) for x in H))
    a=load(); print(len(a),sum(len(x[1])+len(x[2]) for x in a))
    from collections import Counter
    print(Counter(x[3] for x in a)); 
