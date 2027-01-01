import math, subprocess, os
from PIL import Image, ImageDraw
W,H=480,848; FPS=16; BPM=100
def P(**k):
    d=dict(x=0,air=0,torso=0,head=0,lUp=-12,lFo=-8,rUp=12,rFo=8,lTh=-6,lSh=-4,rTh=6,rSh=4); d.update(k); return d
BEND=P(lTh=-22,lSh=6,rTh=22,rSh=-6)
CLAP=dict(lUp=-35,lFo=120,rUp=35,rFo=-120)
def arms(p,o): q=dict(p); q.update(o); return q
hip=P(x=0.1,torso=-10,head=-8,rUp=150,rFo=130,lUp=-40,lFo=40,rTh=-2,rSh=14)
frames=[hip, dict(BEND,lUp=-40,lFo=40,rUp=60,rFo=100), hip, arms(BEND,CLAP)]
def lerp(a,b,t): return {k:a[k]+(b[k]-a[k])*t for k in a}
def ease(t):
    s=min(max(t,0)/0.6,1); return s*s*(3-2*s)
def pose_at(beat):
    n=len(frames); b=(beat+0.6)%n; i=int(b)
    return lerp(frames[(i-1)%n],frames[i],ease(b-i))
def d(deg): r=math.radians(deg); return (math.sin(r),math.cos(r))
def add(a,b,s=1): return (a[0]+b[0]*s,a[1]+b[1]*s)
os.makedirs('/tmp/drive/f',exist_ok=True)
total=16*60/BPM; n=int(total*FPS)
for fi in range(n):
    beat=fi/FPS*BPM/60; p=pose_at(beat)
    im=Image.new('RGB',(W,H),(225,222,215)); g=ImageDraw.Draw(im)
    unit=H/2.5; t=math.radians(p['torso'])
    up=(math.sin(t),-math.cos(t)); side=(math.cos(t),math.sin(t))
    neck=(up[0]*0.6,up[1]*0.6)
    shL=add(neck,side,-0.17); shR=add(neck,side,0.17)
    head=add(neck,d(180-p['torso']-p['head']),0.2)
    elL=add(shL,d(p['lUp']),0.3); elR=add(shR,d(p['rUp']),0.3)
    haL=add(elL,d(p['lFo']),0.28); haR=add(elR,d(p['rFo']),0.28)
    hpL=(-0.09,0); hpR=(0.09,0)
    knL=add(hpL,d(p['lTh']),0.42); knR=add(hpR,d(p['rTh']),0.42)
    ftL=add(knL,d(p['lSh']),0.42); ftR=add(knR,d(p['rSh']),0.42)
    low=max(ftL[1],ftR[1])+0.05
    hy=H*0.96-low*unit; hx=W/2+p['x']*unit
    w=lambda q:(hx+q[0]*unit,hy+q[1]*unit)
    def seg(a,b,wd,c):
        g.line([w(a),w(b)],fill=c,width=int(wd*unit)); 
        for q in (a,b): x,y=w(q); r=wd*unit/2; g.ellipse([x-r,y-r,x+r,y+r],fill=c)
    skin=(196,140,105); top=(235,140,40); pants=(120,40,60)
    seg(hpL,knL,0.13,pants); seg(knL,ftL,0.11,pants); seg(hpR,knR,0.13,pants); seg(knR,ftR,0.11,pants)
    for f in (ftL,ftR): x,y=w(f); g.ellipse([x-14,y-6,x+14,y+8],fill=(60,40,30))
    # torso as polygon
    hl=w((-0.15,0.05)); hr=w((0.15,0.05)); sl=w(shL); sr=w(shR)
    g.polygon([sl,sr,hr,hl],fill=top)
    seg(shL,elL,0.09,top); seg(elL,haL,0.075,skin); seg(shR,elR,0.09,top); seg(elR,haR,0.075,skin)
    for h in (haL,haR): x,y=w(h); g.ellipse([x-11,y-11,x+11,y+11],fill=skin)
    seg(neck,add(neck,up,0.06),0.07,skin)
    x,y=w(head); r=0.13*unit; g.ellipse([x-r,y-r*1.15,x+r,y+r*1.15],fill=skin)
    g.ellipse([x-r*1.05,y-r*1.25,x+r*1.05,y-r*0.2],fill=(30,20,20))
    for ex in (-0.35,0.35): g.ellipse([x+ex*r-4,y-3,x+ex*r+4,y+3],fill=(20,20,20))
    g.arc([x-r*0.4,y+r*0.2,x+r*0.4,y+r*0.6],0,180,fill=(120,40,40),width=3)
    im.save(f'/tmp/drive/f/{fi:04d}.png')
subprocess.run(['ffmpeg','-y','-loglevel','error','-framerate',str(FPS),'-i','/tmp/drive/f/%04d.png','-pix_fmt','yuv420p','-vcodec','libx264','/tmp/drive/thumka_driving.mp4'],check=True)
print(n,'frames')
