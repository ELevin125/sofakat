import random
W,H=1920,1080
o=[];R=random.Random(21)
d='''<linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0d2f3d"/><stop offset=".6" stop-color="#1f6b70"/><stop offset="1" stop-color="#6fb59a"/></linearGradient>
<linearGradient id="wall" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#12303a"/><stop offset="1" stop-color="#0a1c26"/></linearGradient>
<linearGradient id="desk" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#8a4f3a"/><stop offset=".2" stop-color="#5c3431"/><stop offset="1" stop-color="#241a22"/></linearGradient>
<radialGradient id="lamp"><stop offset="0" stop-color="#ffe2a0" stop-opacity=".95"/><stop offset=".35" stop-color="#ffb765" stop-opacity=".45"/><stop offset="1" stop-color="#ff9d4d" stop-opacity="0"/></radialGradient>
<radialGradient id="cool"><stop offset="0" stop-color="#a8ffe6" stop-opacity=".55"/><stop offset="1" stop-color="#4fd0c0" stop-opacity="0"/></radialGradient>
<radialGradient id="pink"><stop offset="0" stop-color="#ff7f8e" stop-opacity=".6"/><stop offset="1" stop-color="#ff7f8e" stop-opacity="0"/></radialGradient>
<clipPath id="dk"><rect y="828" width="1920" height="252"/></clipPath><clipPath id="win"><rect x="420" y="70" width="940" height="650"/></clipPath>'''
o.append(f'<rect width="{W}" height="{H}" fill="url(#wall)"/>')
o.append('<g clip-path="url(#win)"><rect x="420" y="70" width="940" height="650" fill="url(#sky)"/><circle cx="640" cy="215" r="62" fill="#e6f7d8"/><circle cx="640" cy="215" r="190" fill="url(#cool)"/>')
for x,y,w in [(560,240,360),(900,170,420),(1180,260,380),(760,310,500)]:
    o.append(f'<path d="M{x-w/2} {y} Q{x-w/3} {y-34} {x-w/6} {y-20} Q{x} {y-52} {x+w/6} {y-18} Q{x+w/3} {y-30} {x+w/2} {y}Z" fill="#17505a" opacity=".9"/>')
def layer(base,col,lit,p,hs,ws,seed):
    r=random.Random(seed);x=410
    while x<1370:
        w=r.uniform(*ws);h=r.uniform(*hs);y=base-h
        o.append(f'<rect x="{x:.0f}" y="{y:.0f}" width="{w+1:.0f}" height="{h+300:.0f}" fill="{col}"/>')
        if r.random()<.5:o.append(f'<rect x="{x+w*.3:.0f}" y="{y-26:.0f}" width="{w*.3:.0f}" height="27" fill="{col}"/><rect x="{x+w*.44:.0f}" y="{y-62:.0f}" width="3" height="40" fill="{col}"/>')
        yy=y+14
        while yy<base+30:
            xx=x+9
            while xx<x+w-12:
                if r.random()<p:o.append(f'<rect x="{xx:.0f}" y="{yy:.0f}" width="7" height="9" fill="{r.choice(lit)}" opacity="{r.uniform(.6,1):.2f}"/>')
                xx+=14
            yy+=18
        x+=w
layer(560,'#2b7d7c',['#bdf0cf','#8fdcc4'],.22,(130,270),(50,110),4)
layer(620,'#185058',['#ffd98a','#ffe9b5','#9fe8d4'],.33,(110,290),(70,140),9)
o.append('<circle cx="1120" cy="430" r="150" fill="url(#pink)"/><rect x="1096" y="350" width="46" height="160" rx="8" fill="#ff7f8e"/><rect x="1103" y="357" width="32" height="146" rx="5" fill="#3a1f3a"/>')
for i in range(4): o.append(f'<circle cx="1119" cy="{380+i*33}" r="10" fill="none" stroke="#ffc2b8" stroke-width="5"/>')
# train
o.append('<rect x="420" y="604" width="940" height="22" fill="#0c2e38"/>')
for x in range(450,1360,150):o.append(f'<rect x="{x}" y="620" width="26" height="110" fill="#0c2e38"/>')
for i in range(4):
    x=470+i*196
    o.append(f'<rect x="{x}" y="552" width="190" height="52" rx="8" fill="#d9ead0"/><rect x="{x}" y="588" width="190" height="8" fill="#e8745a"/>')
    for k in range(5):o.append(f'<rect x="{x+12+k*35}" y="561" width="26" height="21" rx="3" fill="#ffd98a"/>')
layer(735,'#0a2630',['#ffd98a','#ffb765'],.2,(40,105),(80,150),13)
for _ in range(230):
    x=R.uniform(420,1380);y=R.uniform(60,700);l=R.uniform(14,52);o.append(f'<path d="M{x:.0f} {y:.0f} l{-l*.22:.0f} {l:.0f}" stroke="#c8f5e4" stroke-width="{R.choice([1,1.4,2])}" opacity="{R.uniform(.15,.5):.2f}"/>')
for _ in range(70):
    x=R.uniform(420,1360);y=R.uniform(80,700);r=R.uniform(2,5);o.append(f'<ellipse cx="{x:.0f}" cy="{y:.0f}" rx="{r:.1f}" ry="{r*1.25:.1f}" fill="#d8fff0" opacity=".45"/>')
o.append('<path d="M480 70 L700 70 L500 720 L420 720 L420 270Z" fill="#d8fff0" opacity=".06"/></g>')
# frame
o.append('<g fill="#3a2530"><rect x="396" y="46" width="988" height="26"/><rect x="396" y="46" width="26" height="690"/><rect x="1358" y="46" width="26" height="690"/><rect x="880" y="60" width="18" height="670"/></g><g fill="#a5634a"><rect x="416" y="70" width="5" height="650"/><rect x="896" y="70" width="4" height="650"/><rect x="396" y="46" width="988" height="5"/></g>')
o.append('<rect x="370" y="716" width="1040" height="30" fill="#6b3f37"/><rect x="370" y="716" width="1040" height="7" fill="#e39a66"/>')
# wall posters (under widgets, quiet)
# string lights
import math
pts=[(x,88+46*math.sin((x-396)/988*math.pi*3)**2) for x in range(400,1390,62)]
o.append('<path d="M'+' L'.join(f'{x} {y:.0f}' for x,y in pts)+'" fill="none" stroke="#1a1520" stroke-width="3"/>')
for x,y in pts:o.append(f'<circle cx="{x}" cy="{y+9:.0f}" r="30" fill="url(#lamp)" opacity=".6"/><circle cx="{x}" cy="{y+9:.0f}" r="6" fill="#ffe9b5"/>')
# cat on sill
o.append('<g transform="translate(985 718) scale(1.75)"><path d="M-34 0 C-42 -30 -26 -50 -16 -58 L-20 -84 L-6 -73 L10 -73 L23 -84 L21 -56 C36 -42 42 -18 37 0Z" fill="#14121c"/><path d="M30 -4 C52 -2 62 18 56 40 C53 52 42 50 45 41 C49 26 42 12 26 8Z" fill="#14121c"/><path d="M-20 -84 L-6 -73 L10 -73 L23 -84 M-16 -58 C-26 -50 -42 -30 -34 0" stroke="#8fe8d0" stroke-width="2" fill="none" opacity=".8"/></g>')
# desk
o.append('<rect y="826" width="1920" height="254" fill="url(#desk)"/><rect y="826" width="1920" height="6" fill="#f0a870"/>')
# books
y=826
for w,h,c in [(190,24,'#e8745a'),(170,20,'#d9c48a'),(182,26,'#2f7f80')]:
    y-=h;o.append(f'<rect x="{440+(190-w)/2}" y="{y}" width="{w}" height="{h}" rx="3" fill="{c}"/><rect x="{440+(190-w)/2+14}" y="{y+5}" width="10" height="{h-10}" fill="#fff2d0" opacity=".7"/><rect x="{440+(190-w)/2}" y="{y+h-5}" width="{w}" height="5" fill="#14121c" opacity=".3"/>')
# mug on books
o.append('<path d="M500 706 h58 v40 q0 10 -10 10 h-38 q-10 0 -10 -10Z" fill="#f3e3c0"/><path d="M558 716 q20 0 20 14 t-20 14" fill="none" stroke="#f3e3c0" stroke-width="7"/><rect x="500" y="724" width="58" height="7" fill="#e8745a"/><path d="M518 694 q-10 -16 0 -30 t0 -32 M540 694 q-10 -16 0 -30 t0 -28" stroke="#e8fff2" stroke-width="4" fill="none" opacity=".5" stroke-linecap="round"/>')
# boombox
o.append('<g transform="translate(690 712)"><path d="M40 0 V-26 H220 V0" fill="none" stroke="#2a2530" stroke-width="9"/><rect width="260" height="114" rx="10" fill="#c9d6bd"/><rect y="98" width="260" height="16" rx="8" fill="#7d8f85"/><rect x="0" y="0" width="260" height="6" rx="3" fill="#f5ffe6"/><circle cx="50" cy="62" r="36" fill="#22303a"/><circle cx="50" cy="62" r="22" fill="#3d5560"/><circle cx="50" cy="62" r="8" fill="#e8745a"/><circle cx="210" cy="62" r="36" fill="#22303a"/><circle cx="210" cy="62" r="22" fill="#3d5560"/><circle cx="210" cy="62" r="8" fill="#e8745a"/><rect x="96" y="46" width="68" height="44" rx="5" fill="#22303a"/><rect x="104" y="54" width="52" height="22" rx="3" fill="#ffd98a"/><circle cx="118" cy="65" r="6" fill="#22303a"/><circle cx="142" cy="65" r="6" fill="#22303a"/><rect x="96" y="18" width="68" height="16" rx="3" fill="#e8745a"/></g>')
# lamp
o.append('<circle cx="1215" cy="650" r="330" fill="url(#lamp)" opacity=".8"/><path d="M1275 826 V760 L1330 660 L1240 590" fill="none" stroke="#e8745a" stroke-width="12" stroke-linejoin="round"/><ellipse cx="1275" cy="824" rx="54" ry="10" fill="#a94a3e"/><path d="M1262 570 L1170 606 L1200 662 L1284 606Z" fill="#e8745a"/><path d="M1170 606 L1200 662 L1192 668 L1160 612Z" fill="#fff0c0"/>')
o.append('<ellipse cx="1130" cy="846" rx="330" ry="26" fill="url(#lamp)" opacity=".85" clip-path="url(#dk)"/>')
# cassettes + plant
for i,(x,c) in enumerate([(985,'#2f7f80'),(1001,'#f3e3c0')]):
    y=802-i*24;o.append(f'<rect x="{x}" y="{y}" width="112" height="24" rx="3" fill="{c}"/><rect x="{x+12}" y="{y+6}" width="70" height="11" fill="#14121c" opacity=".35"/>')
o.append('<path d="M1420 826 l-14 -90 h120 l-14 90Z" fill="#b0563f"/><rect x="1400" y="726" width="132" height="20" fill="#d06a4c"/>')
for a in [-70,-48,-28,-8,14,34,56,76]:
    o.append(f'<path d="M0 0 C-34 -60 -26 -150 0 -190 C26 -150 34 -60 0 0Z" transform="translate(1466 730) rotate({a})" fill="{"#1f6a5a" if a%4 else "#2f8a6c"}"/><path d="M0 0 V-180" transform="translate(1466 730) rotate({a})" stroke="#8fe0b0" stroke-width="2" opacity=".5"/>')
open('rainy-desk.svg','w').write(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}"><defs>{d}</defs>{"".join(o)}</svg>')
