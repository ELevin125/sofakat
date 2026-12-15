import numpy as np
from PIL import Image,ImageFilter
from playwright.sync_api import sync_playwright
with sync_playwright() as p:
    b=p.chromium.launch();pg=b.new_page(viewport={'width':1920,'height':1080},device_scale_factor=4/3)
    for n in ('dusk-coast','rainy-desk'):
        pg.set_content('<style>body{margin:0}</style>'+open(n+'.svg').read());pg.screenshot(path=n+'_raw.png')
rng=np.random.default_rng(1)
for n in ('dusk-coast','rainy-desk'):
    im=Image.open(n+'_raw.png').convert('RGB').filter(ImageFilter.GaussianBlur(.7))
    a=np.asarray(im).astype(np.float32)/255;h,w,_=a.shape
    lum=a.mean(2,keepdims=True);hi=np.clip((lum-.62)/.38,0,1)*a
    H=Image.fromarray((hi*255).astype('uint8'))
    g=np.asarray(H.filter(ImageFilter.GaussianBlur(34))).astype(np.float32)/255
    g2=np.asarray(H.filter(ImageFilter.GaussianBlur(9))).astype(np.float32)/255
    a=1-(1-a)*(1-g*np.array([.75,.42,.32]))*(1-g2*.25)
    a[:,:,0]=np.roll(a[:,:,0],2,1);a[:,:,2]=np.roll(a[:,:,2],-2,1)
    a=a*.95+.028
    s=rng.normal(0,1,(h//2+1,w//2+1)).astype(np.float32);s=np.asarray(Image.fromarray(s).resize((w,h),Image.BICUBIC))
    a+=(s*.017+rng.normal(0,.010,(h,w)))[:,:,None]
    y,x=np.mgrid[0:h,0:w];r=((x/w-.5)**2+(y/h-.5)**2);a*=(1-r*.5)[:,:,None]
    Image.fromarray((np.clip(a,0,1)*255).astype('uint8')).save(n+'.jpg',quality=87)
