import sys
from PIL import Image, ImageChops
a=Image.open(sys.argv[1]).convert('RGB'); b=Image.open(sys.argv[2]).convert('RGB')
d=ImageChops.difference(a,b)
def stat(name,box=None):
    c=d.crop(box) if box else d; px=list(c.getdata()); n=len(px); m=[max(p) for p in px]
    print('%-22s mean %.2f | >8: %.1f%% | >24: %.1f%% | >64: %.1f%%'%(name,sum(sum(p) for p in px)/3/n,*[100*sum(1 for v in m if v>t)/n for t in (8,24,64)]))
stat('whole image')
for name,box in (('sky',(0,0,854,140)),('ground (far left)',(0,320,300,480)),('leaves',(255,195,325,258)),('glass',(325,195,380,255)),('wall',(382,197,566,255)),('pillar',(640,90,760,280)),('water',(375,278,540,330)),('glowstone',(150,240,218,292)),('plants',(600,268,665,310)),('shadows on ground',(700,262,854,290))): stat(name,box)
