import sys; sys.path.insert(0,'/home/claude/tools/ney')
from ney import *
OUT='/home/claude/suluki-irfoni/app/src/main/assets/music'; os.makedirs(OUT,exist_ok=True); want=sys.argv[1:]
def sahar():
    P=[([(62,2.7,'_'),(64,.6),(65,.9,'^'),(64,.5),(62,3.0)],3.0),
       ([(62,.55),(64,.45),(65,.55),(67,1.9),(65,.45),(64,.7,'~'),(65,.4),(64,.45),(62,2.7)],3.2),
       ([(65,.5,'_'),(67,.5),(69,3.0,'^'),(67,.5),(65,.55),(67,2.4)],2.6),
       ([(69,1.5),(70,.5),(69,.45),(67,.45),(65,.7),(67,.5),(65,.45),(64,1.6,'~'),(62,2.8)],4.6),
       ([(69,.7,'_'),(72,.6),(74,3.2),(72,.5),(70,.5),(69,2.5)],2.6),
       ([(74,1.3),(76,.5),(77,1.8,'^'),(76,.45),(74,.5),(72,.55),(74,2.8)],2.8),
       ([(74,.6),(72,.45),(70,.45),(69,.8),(70,.4),(69,.45),(67,.5),(65,.55),(67,1.1),(65,.5),(64,2.4,'~')],2.2),
       ([(62,1.0),(60,.7),(57,1.8),(60,.6),(62,3.5,'^')],4.6),
       ([(65,.5,'_'),(67,.5),(69,2.2),(70,.45),(69,.45),(67,.5),(69,2.6)],2.6),
       ([(69,1.7),(67,.5),(65,.55),(64,.8),(65,.4),(64,.55),(62,4.4)],0)]
    T=7.0+sum(sum(n[1] for n in p)+r for p,r in P)+8; b=np.zeros((int(T*SR),2)); t=6.0
    for i,(p,r) in enumerate(P):
        y,l=phrase(p,vol=.9+.1*(i%3==1),vib=.85); put(b,y,t,-.08)
        put(b,pluck(38,.5),t+l-p[-1][1]+.1,.25,.8); put(b,pluck(45,.35),t+l-p[-1][1]+.75,.3,.8)
        t+=l+r
    b=wet(b,.62); b+=wet(drone(T,[(38,1.),(45,.55),(50,.35)],2,.8),.25)*.62; finish(b,'sahar',OUT,i=3,o=6)
def doira():
    B=.94; A=[[(62,2,'_'),(63,.5),(66,.5),(67,1),(66,.5),(63,.5),(62,3)],[(66,.5),(67,.5),(69,2,'~'),(67,.5),(66,.5),(67,1),(66,.5),(63,.5),(62,2)],[(69,1),(70,.5),(69,.5),(67,1),(66,1),(67,.5),(66,.5),(63,.5),(66,.5),(62,2)],
      [(74,2,'_'),(72,.5),(70,.5),(69,1),(70,.5),(69,.5),(67,.5),(66,.5),(67,2)],[(69,.5),(70,.5),(72,.5),(74,2.5),(75,.5,'^'),(74,.5),(72,.5),(70,.5),(69,2)],[(67,.5),(66,.5),(63,1),(66,.5),(63,.5),(62,1),(60,.5),(62,3.5,'^')]]
    order=[0,1,2,0,3,4,3,2,1,5]; bars=2+3*len(order)+2; T=bars*4*B+4; b=np.zeros((int(T*SR),2)); d=np.zeros_like(b)
    for i,k in enumerate(order): y,_=phrase([(n[0],n[1]*B,*(n[2:])) for n in A[k]],vib=.8); put(b,y,(2+3*i)*4*B-.05,-.08)
    for q in range(bars-1):
        s=q*4*B; j=lambda: rng.normal(0,.008); v=.85+.15*rng.random()
        put(d,drum('dum',.60*v),max(0,s+j()),-.05); put(d,drum('tak',.13*v),s+1.5*B+j(),.22); put(d,drum('dum2',.34*v),s+2*B+j(),.05); put(d,drum('tak',.17*v),s+3*B+j(),.25)
        if q%2: put(d,drum('tak',.09*v),s+3.5*B+j(),.3)
        if q%3==0: put(d,pluck(38,.5),s,.3,.7)
    o=wet(b,.55)+wet(d,.22)+wet(drone(T,[(38,1.),(45,.5),(50,.25)],4,.7),.25)*.50; finish(o,'doira',OUT,i=1.5,o=5)
def chang():
    U=.52; CH={'Dm':(38,45,50,53,57),'C':(36,43,48,52,55),'Bb':(34,41,46,50,53),'F':(41,48,53,57,60),'Gm':(43,50,55,58,62),'A':(33,45,49,52,57),'As':(33,45,50,52,57)}
    V1=[('Dm',[(69,4),(67,1),(65,1)]),('C',[(67,4),(65,1),(64,1)]),('Bb',[(65,3),(62,3)]),('Dm',[(62,5,'^')])]
    V2=[('Gm',[(62,1),(65,1),(67,4)]),('Dm',[(69,4),(65,2)]),('Bb',[(70,2),(69,2),(67,2)]),('As',[(69,5,'~')])]
    V3=[('Dm',[(74,4),(72,1),(70,1)]),('F',[(72,4),(69,2)]),('Gm',[(70,3),(69,1),(67,2)]),('Dm',[(69,5)])]
    V4=[('Bb',[(65,2),(67,2),(70,2)]),('C',[(69,2),(67,2),(64,2)]),('Dm',[(65,2),(64,2,'~'),(62,2)]),('Dm',[(62,5)])]
    I=[('Dm',None),('Bb',None)]; S=I+V1+V2+[('Gm',None),('As',None)]+V3+V4+[('Dm',None),('C',None)]+V1+V3+V4+[('Bb',None),('Gm',None),('Dm','end')]
    T=len(S)*6*U+7; b=np.zeros((int(T*SR),2)); h=np.zeros_like(b); i=0
    while i<len(S):
        c,m=S[i]
        if m and m!='end':
            L=[n for q in range(4) for n in S[i+q][1]]; 
            for s0,e in ((0,2),(2,4)):
                notes=[(n[0],n[1]*U,*(n[2:])) for q in range(s0,e) for n in S[i+q][1]]; y,_=phrase(notes,vib=.8,vol=.95); put(b,y,(i+s0)*6*U-.04,-.1)
            i+=4
        else: i+=1
    for i,(c,m) in enumerate(S):
        k=CH[c]; s=i*6*U; pat=(k[0],k[1],k[2],k[3],k[4],k[3]) if m!='end' else (k[0],k[1],k[2],k[4])
        for j,n in enumerate(pat): put(h,pluck(n+12 if n<40 and j else n,(.62 if j==0 else .36)*rng.uniform(.85,1.1)),max(0,s+j*U*(1 if m!='end' else 1.35)+rng.normal(0,.010)),.05+.10*j)
        if i%4==3: put(h,pluck(k[4]+12,.24),s+3.5*U,.5)
    o=wet(b,.55)+wet(h,.40)*1.15+wet(drone(T,[(38,.8),(45,.4)],6,.5),.2)*.28; finish(o,'chang',OUT,i=.6,o=5)
def pad(o,ch,t,sec,seed,g=1.,br=.6):
    y=drone(sec,[(m,1/(1+.25*i)) for i,m in enumerate(ch)],seed,br); n=len(y); x=np.linspace(0,1,n); e=np.clip(x*3.2,0,1)*np.clip((1-x)*2.6,0,1); put(o,y*(np.sin(e*np.pi/2)**2)[:,None],t,0,g)
def seam(b,xf):   # joins the end to the beginning
    n=int(xf*SR); w=np.sin(np.linspace(0,np.pi/2,n))[:,None]; b=b.copy(); b[:n]=b[:n]*w+b[-n:]*np.cos(np.linspace(0,np.pi/2,n))[:,None]; return b[:-n]
def bahr():
    T=132; o=np.zeros((int((T+12)*SR),2)); CH=[(38,50,57,64,66),(35,50,57,62,66),(43,50,59,62,69),(45,52,59,64,69)]; r=np.random.default_rng(9)
    for i in range(12): pad(o,CH[i%4],i*11.5,18,20+i,.80,.55)
    for i in range(30): put(o,glass(r.choice([74,76,78,81,83,86]),r.uniform(5,9),60+i),r.uniform(0,T),r.uniform(-.6,.6),.8)
    for i in range(16): m=int(r.choice([62,66,69,74,76])); put(o,pluck(m,.22),2+i*8.1+r.uniform(-.8,.8),r.uniform(-.5,.5),.8)
    o=wet(o,.55)+wet(sea(len(o)/SR),.08)*1.05; finish(seam(o[:int((T+8)*SR)],8),'bahr',OUT,target=-23,i=.01,o=.01)
def sahro():
    T=126; o=np.zeros((int((T+12)*SR),2)); r=np.random.default_rng(19); CH=[(41,48,57,60,64),(43,50,55,59,64),(36,48,55,60,64),(45,52,57,60,67)]
    for i in range(10): pad(o,CH[i%4],i*13.2,20,40+i,1.0,.8)
    for i in range(14): put(o,glass(int(r.choice([64,67,72,76])),r.uniform(8,13),80+i)*1.5,i*9.4+r.uniform(0,2),r.uniform(-.5,.5))
    far=np.zeros_like(o)
    for t,p in ((9,[(64,2.4,'_'),(67,.6),(69,3.0)]),(31,[(69,1.2),(67,.6),(64,.7),(62,.6),(64,3.0,'^')]),(56,[(64,.6),(67,.6),(69,1.0),(72,2.6,'^'),(69,2.2)]),(80,[(72,.8),(71,.6),(69,.8),(67,.7),(69,3.2)]),(103,[(64,1.4),(62,.7),(60,.7),(57,3.6,'^')])): y,_=phrase(p,vib=.8,vol=.62); put(far,y,t,r.uniform(-.35,.35))
    wind=np.stack([flt(r.standard_normal(len(o)),[180,900],'band',1) for _ in (0,1)],1); wind/=np.sqrt((wind**2).mean()); tt=np.arange(len(o))/SR; wind*=(.0035+.0065*(.5+.5*np.sin(2*np.pi*tt/17+1))*(.5+.5*np.sin(2*np.pi*tt/7.3)))[:,None]
    o=wet(o,.5)+wet(far*.75,1.0)+wind; finish(seam(o[:int((T+8)*SR)],8),'sahro',OUT,target=-23,i=.01,o=.01)
for n in want or ['sahar','doira','chang','bahr','sahro']: TR[0]={'sahar':4,'doira':5,'chang':3}.get(n,0); globals()[n]()
