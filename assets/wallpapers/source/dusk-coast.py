import random,math
W,H=1920,1080
o=[];d=[]
R=random.Random(7)
def cloud(id,cx,by,w,h,n,base,mid,light,seed,sx=0,sy=1):
    r=random.Random(seed);cs=[]
    for i in range(n):
        t=(i+.5)/n*2-1
        env=(1-abs(t)**1.7)
        x=cx+t*w/2+r.uniform(-12,12)
        rad=h*(.16+.30*env)*r.uniform(.8,1.15)
        y=by-env*h*.62*r.uniform(.75,1.1)
        cs.append((x,y,rad))
        if env>.35: cs.append((x+r.uniform(-30,30),by-env*h*.3,rad*1.05))
    circ=lambda dx,dy,k=1:''.join(f'<circle cx="{x+dx:.0f}" cy="{y+dy:.0f}" r="{q*k:.0f}"/>' for x,y,q in cs)
    d.append(f'<clipPath id="{id}b"><rect x="{cx-w}" y="{by-h*2}" width="{2*w}" height="{h*2}"/></clipPath><clipPath id="{id}" clip-path="url(#{id}b)">{circ(0,0)}</clipPath>')
    o.append(f'<g clip-path="url(#{id})"><rect x="{cx-w}" y="{by-2*h}" width="{2*w}" height="{2*h}" fill="{light}"/><g fill="{mid}">{circ(-sx*9,-sy*9,.97)}</g><g fill="{base}">{circ(-sx*26,-sy*26,.9)}</g></g>')
d.append('''<linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2a1a4a"/><stop offset=".28" stop-color="#5b2c69"/><stop offset=".55" stop-color="#b8486f"/><stop offset=".8" stop-color="#f0825f"/><stop offset="1" stop-color="#ffc98a"/></linearGradient>
<linearGradient id="sea" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#e98065"/><stop offset=".35" stop-color="#9c4a70"/><stop offset="1" stop-color="#3d2358"/></linearGradient>
<linearGradient id="road" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#4a2a55"/><stop offset="1" stop-color="#1c1230"/></linearGradient>
<linearGradient id="body" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff0dc"/><stop offset=".5" stop-color="#eac4bd"/><stop offset="1" stop-color="#a56c8c"/></linearGradient>
<linearGradient id="glass" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#ffb27d"/><stop offset=".5" stop-color="#7a3d6b"/><stop offset="1" stop-color="#2b1a48"/></linearGradient>
<linearGradient id="beam" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#fff2c4" stop-opacity=".75"/><stop offset="1" stop-color="#fff2c4" stop-opacity="0"/></linearGradient>
<radialGradient id="glow"><stop offset="0" stop-color="#ffe9b8" stop-opacity=".85"/><stop offset=".4" stop-color="#ffb27d" stop-opacity=".35"/><stop offset="1" stop-color="#ffb27d" stop-opacity="0"/></radialGradient>
<radialGradient id="vg"><stop offset="0" stop-color="#b9fff0" stop-opacity=".6"/><stop offset="1" stop-color="#7fe0e0" stop-opacity="0"/></radialGradient>''')
o.append(f'<rect width="{W}" height="650" fill="url(#sky)"/>')
for _ in range(70):
    o.append(f'<circle cx="{R.uniform(0,W):.0f}" cy="{R.uniform(0,230):.0f}" r="{R.choice([1,1.3,2])}" fill="#ffe6d8" opacity="{R.uniform(.3,.9):.2f}"/>')
# streak clouds
for x,y,w,c in [(1250,150,620,'#7d3a72'),(1500,182,380,'#8f4174'),(250,330,520,'#a3476f'),(80,360,360,'#c25a6c'),(1350,420,520,'#e57a68'),(500,470,300,'#f0906a')]:
    o.append(f'<path d="M{x-w/2} {y} Q{x-w/4} {y-13} {x} {y-9} T{x+w/2} {y} Q{x+w/5} {y+9} {x} {y+7} T{x-w/2} {y}Z" fill="{c}"/>')
o.append('<circle cx="860" cy="560" r="430" fill="url(#glow)"/><circle cx="860" cy="560" r="138" fill="#fff0c8"/>')
for i,y in enumerate([575,596,615,632]): o.append(f'<rect x="700" y="{y}" width="320" height="{3+i*2.4}" fill="#f5976a"/>')
cloud('c1',1290,650,900,430,13,'#6b3570','#a24d78','#ffb488',3,-.9,.5)
cloud('c2',350,650,760,270,12,'#8a3f72','#c05c74','#ffc793',11,.9,.5)
cloud('c3',1700,650,700,300,11,'#4f2c66','#84406f','#f08a6d',5,-1,.35)
# sea
o.append('<rect y="640" width="1920" height="190" fill="url(#sea)"/>')
for _ in range(120):
    t=R.random()**.8;y=644+t*140;s=30+t*130;x=860+R.gauss(0,s*.55);w=R.uniform(14,70)*(.5+t)
    o.append(f'<rect x="{x-w/2:.0f}" y="{y:.0f}" width="{w:.0f}" height="{1.6+t*3:.1f}" rx="2" fill="#ffe0a6" opacity="{.95-t*.45:.2f}"/>')
for _ in range(90):
    t=R.random();y=650+t*140;x=R.uniform(0,W);w=R.uniform(20,90)
    o.append(f'<rect x="{x:.0f}" y="{y:.0f}" width="{w:.0f}" height="2" rx="1" fill="#f59a7c" opacity="{.4-t*.2:.2f}"/>')
# headland with town
o.append('<path d="M0 560 Q90 520 190 548 T350 590 T520 626 L590 642 H0Z" fill="#4a2560"/><path d="M0 560 Q90 520 190 548 T350 590 T520 626 L590 642" fill="none" stroke="#d9687a" stroke-width="3"/><path d="M0 610 Q120 590 240 616 T470 642 H0Z" fill="#351c50"/>')
for _ in range(60):
    x=R.uniform(0,420);y=R.uniform(606+x*.05,638);o.append(f'<rect x="{x:.0f}" y="{y:.0f}" width="3.5" height="3.5" fill="{R.choice(["#ffd98f","#ffd98f","#ffb27d","#a9f0e6"])}"/>')
# gulls
for x,y,s in [(1010,330,1),(1062,352,.7),(960,372,.6)]:
    o.append(f'<path d="M{x-22*s} {y-8*s} Q{x-9*s} {y-12*s} {x} {y} Q{x+9*s} {y-12*s} {x+22*s} {y-8*s} Q{x+9*s} {y-5*s} {x} {y+4*s} Q{x-9*s} {y-5*s} {x-22*s} {y-8*s}" fill="#34204f"/>')
# grass bank
g='M0 800 '
x=0
while x<W:
    h=R.uniform(6,26); g+=f'L{x+4:.0f} {790-h:.0f} L{x+9:.0f} 796 '; x+=9
o.append(f'<path d="{g} L1920 830 H0Z" fill="#2a1843"/>')
# road
o.append('<rect y="812" width="1920" height="268" fill="url(#road)"/><rect y="812" width="1920" height="7" fill="#d0707c" opacity=".7"/><rect y="836" width="1920" height="5" fill="#f3c7b8" opacity=".55"/>')
for x in range(-60,1920,260): o.append(f'<path d="M{x} 985 h150 l-14 13 h-150Z" fill="#f3c7b8" opacity=".5"/>')
for _ in range(40):
    y=R.uniform(850,1060);x=R.uniform(0,W);o.append(f'<rect x="{x:.0f}" y="{y:.0f}" width="{R.uniform(40,200):.0f}" height="2" fill="#8a4a70" opacity=".25"/>')
# guardrail
for x in range(40,1920,170): o.append(f'<rect x="{x}" y="738" width="13" height="80" fill="#5a3560"/><rect x="{x}" y="738" width="4" height="80" fill="#ffb898"/>')
o.append('<rect y="742" width="1920" height="34" fill="#c98d98"/><rect y="742" width="1920" height="7" fill="#ffe0c0"/><rect y="757" width="1920" height="6" fill="#8f567c"/><rect y="770" width="1920" height="6" fill="#70406d"/>')
# poles + wires
def pole(x,t,b,s):
    o.append(f'<rect x="{x-7*s}" y="{t}" width="{14*s}" height="{b-t}" fill="#2a1843"/><rect x="{x+3*s}" y="{t}" width="{4*s}" height="{b-t}" fill="#d9687a"/>')
    for dy,w in [(34,130),(74,100)]:
        o.append(f'<rect x="{x-w/2*s}" y="{t+dy*s}" width="{w*s}" height="{9*s}" fill="#2a1843"/>')
        for k in(-.45,-.2,.2,.45): o.append(f'<rect x="{x+k*w*s-3}" y="{t+dy*s-11*s}" width="{6*s}" height="{12*s}" fill="#4a2a5c"/>')
    o.append(f'<rect x="{x+8*s}" y="{t+120*s}" width="{30*s}" height="{54*s}" rx="5" fill="#2a1843"/><rect x="{x+32*s}" y="{t+122*s}" width="{5*s}" height="{50*s}" fill="#d9687a"/>')
P=[(-300,120,1.6),(470,250,1.05),(1260,350,.72),(1800,420,.5)]
for (x1,t1,s1),(x2,t2,s2) in zip(P,P[1:]):
    for dy,w in [(34,130),(74,100)]:
        for k in(-.45,-.2,.2,.45):
            xa,ya=x1+k*w*s1,t1+(dy-11)*s1;xb,yb=x2+k*w*s2,t2+(dy-11)*s2
            o.append(f'<path d="M{xa} {ya} Q{(xa+xb)/2} {(ya+yb)/2+75*s2} {xb} {yb}" fill="none" stroke="#2a1843" stroke-width="{2.6*s2+.5:.1f}"/>')
pole(1800,420,745,.5);pole(1260,350,745,.72);pole(470,250,790,1.05)
# cat on rail
o.append('<g fill="#241539" transform="translate(395 742) scale(1.25)"><path d="M-14 0 C-18 -18 -8 -26 -4 -32 L-6 -47 L1 -41 L9 -41 L15 -47 L15 -33 C22 -22 20 -8 17 0Z"/><path d="M-10 -3 C-30 4 -26 26 -14 28 C-18 18 -16 8 -4 2Z"/></g><path d="M414 690 C424 707 419 727 417 741" stroke="#ffb488" stroke-width="3" fill="none"/>')
# vending machines
def vend(x,c1,c2):
    o.append(f'<ellipse cx="{x+38}" cy="770" rx="150" ry="140" fill="url(#vg)"/><rect x="{x}" y="682" width="78" height="142" rx="5" fill="{c1}"/><rect x="{x+70}" y="682" width="8" height="142" fill="{c2}"/><rect x="{x+7}" y="690" width="60" height="78" rx="3" fill="#e8fff6"/>')
    for r_ in range(3):
        for k in range(6): o.append(f'<rect x="{x+11+k*9}" y="{695+r_*25}" width="6.5" height="15" rx="2" fill="{R.choice(["#e8505b","#f9a03f","#2f8f9d","#5b4b8a","#f2d16b"])}"/>')
        o.append(f'<rect x="{x+9}" y="{711+r_*25}" width="56" height="3" fill="#8fb8c0"/>')
    o.append(f'<rect x="{x+10}" y="790" width="46" height="18" rx="3" fill="{c2}"/><rect x="{x+10}" y="775" width="22" height="7" fill="#ffe0a6"/>')
vend(1212,'#d9505f','#8c2f55');vend(1294,'#3f8f9c','#27566f')
o.append('<ellipse cx="1290" cy="850" rx="190" ry="22" fill="#b9fff0" opacity=".2"/>')
# car (faces right)
o.append('<g transform="translate(560 690) scale(1.16)">')
o.append('<ellipse cx="285" cy="151" rx="285" ry="9" fill="#150c26" opacity=".85"/><path d="M538 66 L900 30 L900 165 L540 92Z" fill="url(#beam)" opacity=".55"/>')
body='M8 106 L4 72 Q4 60 16 57 L74 52 L128 17 Q144 7 168 6 L262 6 Q282 7 296 18 L346 52 L500 62 Q542 66 549 80 L552 104 Q552 114 542 114 L484 114 A42 42 0 0 0 400 114 L154 114 A42 42 0 0 0 70 114 L16 114 Q9 113 8 106Z'
d.append(f'<clipPath id="car"><path d="{body}"/></clipPath>')
o.append('<path d="M60 112 A52 52 0 0 1 164 112 H390 A52 52 0 0 1 494 112 V122 H60Z" fill="#1a1030"/>')
o.append(f'<path d="{body}" fill="url(#body)"/><g clip-path="url(#car)"><rect y="84" width="560" height="40" fill="#54305f"/><rect y="80" width="560" height="4" fill="#e8505b"/><rect y="62" width="560" height="3" fill="#fff8ea" opacity=".8"/><rect x="0" y="100" width="560" height="16" fill="#341d47"/></g>')
o.append('<path d="M92 50 L136 20 Q146 13 164 13 L206 13 L206 51Z" fill="url(#glass)"/><path d="M214 13 L260 13 Q276 14 288 24 L326 52 L214 52Z" fill="url(#glass)"/><path d="M232 13 L250 13 L282 52 L256 52Z" fill="#ffe0c0" opacity=".4"/>')
o.append('<path d="M208 54 V108 M336 56 Q342 84 330 108" stroke="#7a4a70" stroke-width="2" fill="none"/><rect x="222" y="66" width="20" height="5" rx="2" fill="#54305f"/><path d="M322 44 l16 -3 v12 h-14Z" fill="#e8505b"/>')
o.append('<path d="M14 57 L10 40 L64 38 L66 44 L24 48 L28 56Z" fill="#54305f"/><rect x="3" y="66" width="13" height="15" rx="2" fill="#ff5a5f"/><path d="M496 62 L500 43 H526 L528 64Z" fill="#eac4bd"/><rect x="519" y="45" width="10" height="17" rx="2" fill="#fffbe0"/><rect x="530" y="84" width="20" height="8" rx="2" fill="#f9a03f"/>')
for cx in(112,442):
    o.append(f'<circle cx="{cx}" cy="116" r="36" fill="#150c26"/><circle cx="{cx}" cy="116" r="24" fill="#e9cfc8"/><circle cx="{cx}" cy="116" r="19" fill="#4b2c58"/>')
    for a in range(0,360,45): o.append(f'<rect x="{cx-3.5}" y="{96}" width="7" height="20" fill="#f7e2d6" transform="rotate({a} {cx} 116)"/>')
    o.append(f'<circle cx="{cx}" cy="116" r="6" fill="#4b2c58"/>')
o.append('</g><circle cx="1173" cy="752" r="90" fill="url(#glow)"/>')
open('dusk-coast.svg','w').write(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}"><defs>{"".join(d)}</defs>{"".join(o)}</svg>')
