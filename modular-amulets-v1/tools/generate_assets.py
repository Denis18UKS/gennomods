import json, math, struct, zlib, pathlib, base64, uuid
root=pathlib.Path("build/generated/amulet-assets/assets/modularamulets")
def save(path,data):
 p=root/path;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding="utf-8")
def chunk(tag,data):return struct.pack(">I",len(data))+tag+data+struct.pack(">I",zlib.crc32(tag+data)&0xffffffff)
W=H=64
# Neutral pixel-metal and directional faceted gem atlas; actual RGB supplied by renderer.
def pixel(x,y):
 if x==63 and y==63:return (255,255,255,255)
 if x<32:
  v=155+((x*13+y*7)%7)*7
  if x%8==0 or y%8==0:v=220
  if x%8==7 or y%8==7:v=92
 else:
  X=x-32;Y=y
  v=210 if (X+Y)%16<8 else 178
  if (X-Y)%16 in (0,1):v=255
  if X%8==0 and Y%8<3:v=247
 return (v,v,v,255)
raw=b"".join(b"\0"+bytes(c for x in range(W) for c in pixel(x,y)) for y in range(H))
png=b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",W,H,8,6,0,0,0))+chunk(b"IDAT",zlib.compress(raw))+chunk(b"IEND",b"")
p=root/"textures/item/amulet_atlas.png";p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(png)
def cube(x,y,z,w,h,d,gem=False,rotation=None,pivot=None):
 t=32 if gem else 0
 faces={}
 for face,(u,v) in zip(("north","south","west","east","up","down"),((0,0),(8,0),(16,0),(24,0),(0,8),(8,8))):
  faces[face]={"uv":[t+u,v],"uv_size":[8,8]}
 c={"origin":[round(x,4),round(y,4),round(z,4)],"size":[round(w,4),round(h,4),round(d,4)],"uv":faces}
 if rotation:c.update(rotation=rotation,pivot=pivot)
 return c
def bone(n,pivot,parent=None,cubes=None):
 b={"name":n,"pivot":pivot}
 if parent:b["parent"]=parent
 if cubes:b["cubes"]=cubes
 return b
# Shape follows the supplied block-built reference: 3 across, diagonal corners, 
# three-block vertical sides, stepped U-shaped neck band and hollow connector.
frame=[]
for x,y in [(x,0) for x in (-1,0,1)]+[(-2,1),(2,1)]+[(s*3,y) for s in (-1,1) for y in (2,3,4)]+[(-2,5),(2,5)]+[(x,6) for x in (-1,0,1)]:
 frame.append(cube(x-.5,y,-.55,1,1,1.1))
for x,y in [(-2,7),(2,7)]+[(x,8) for x in (-1,0,1)]:
 frame.append(cube(x-.5,y,-.5,1,1,1))
chain=[]
for s in (-1,1):
 for x,y in [(2,9),(3,10),(3,11),(3,12),(4,13),(4,14)]:
  chain.append(cube(s*x-.5,y,-.45,1,1,.9))
# Gem: concentric octagonal cut layers with angular corner bevels, broad protruding table.
def oct_ring(cx,cy,z,r,depth):
 # Overlapping axis-aligned and rotated rectangular prisms give octagonal silhouette.
 # Four slightly rotated rim pieces provide visible inclined crown faces.
 k=math.sqrt(2)-1
 c=[cube(cx-r,cy-r*k,z,2*r,2*r*k,depth,True),
    cube(cx-r*k,cy-r,z,2*r*k,2*r,depth,True)]
 w=r*math.sqrt(2)
 c.append(cube(cx-w/2,cy-w/2,z,w,w,depth,True,[0,0,45],[cx,cy,z]))
 return c
gem=[]
for z,r,d in [(-2.62,1.26,.69),(-1.93,1.78,.65),(-1.28,2.45,.73),(-.55,2.65,1.1),(.55,2.45,.73),(1.28,1.78,.65),(1.93,1.26,.69)]:
 gem+=oct_ring(0,3.55,z,r,d)
# fine engraved corner bands on the crown give a stronger facet read
for ang in (0,90,180,270):
 for z in (-2.05,1.50):
  gem.append(cube(-1.15,5.25,z,2.3,.35,.55,True,[0,0,ang],[0,3.55,0]))
for kind in ("pendant","amulet","crystal"):
 if kind=="crystal":
  bones=[bone("root",[0,3.55,0]),bone("gem_core",[0,3.55,0],"root",gem)]
 else:
  bones=[bone("root",[0,9,0]),bone("chain_fixed",[0,9,0],"root",chain),
    bone("sway",[0,8.5,0],"root"),bone("frame_body",[0,6,0],"sway",frame)]
  if kind=="amulet":bones.append(bone("gem_core",[0,3.55,0],"sway",gem))
 save("geo/"+kind+".geo.json",{"format_version":"1.12.0","minecraft:geometry":[{"description":{"identifier":"geometry."+kind,"texture_width":64,"texture_height":64,"visible_bounds_width":2,"visible_bounds_height":2,"visible_bounds_offset":[0,.5,0]},"bones":bones}]})
def kframes(length,amp,channel="rotation"):
 return {str(round(length*i/20,4)):[round(amp*math.sin(2*math.pi*i/20),5),0,round(.6*amp*math.sin(2*math.pi*i/20+math.pi/2),5)] for i in range(21)}
an={}
for name,length,amp,loop in [("idle",2.4,.8,True),("walk",.9,5,True),("run",.72,10,True),("jump",.6,13,False),("land",.6,8,False),("fall",1.0,6,True),("stop",.8,5,False),("sneak",1.2,3,True),("elytra",1.2,7,True),("creative_fly",1.6,4,True),("activate",.8,3,False)]:
 an["animation.modularamulets."+name]={"loop":loop,"animation_length":length,"bones":{"sway":{"rotation":kframes(length,amp)},"gem_core":{"scale":{"0.0":[1,1,1],str(length/2):[1.015,1.015,1.015],str(length):[1,1,1]}}}}
save("animations/amulet.animation.json",{"format_version":"1.8.0","animations":an})
# Validate all exported geometry/animation data before Gradle packs it.
for path in root.rglob("*.json"):json.loads(path.read_text())
print("Generated 3 modular GeckoLib models, 11 animation clips and atlas")

# Individual shard icons, generated from the same palette.
PALETTE={"ruby":16719928,"sapphire":1462015,"emerald":2218319,"amethyst":10761709,"amber":16752667,"aquamarine":2415085,"diamond":14218751,"onyx":4733256,"topaz":16768813,"jade":10544963,"moonstone":8894719,"sunstone":16762967,"silver":13027798,"garnet":10426170,"tourmaline":3329228,"opal":15263202,"citrine":15241013,"quartz_crystal":16055551,"tanzanite":7686344,"lazurite":3775449,"agate":13613199,"rhodonite":13911691,"larimar":10214632,"labradorite":6841731,"malachite":9424204,"heliodor":15779388,"alexandrite":7683240,"morganite":15380164,"blank":13544056}
for name,col in PALETTE.items():
 def shard_pixel(x,y):
  if not (3<=y<=13 and max(2,7-y//2)<=x<=min(13,17-y//2)):return (0,0,0,0)
  v=1.0 if x+y<13 else .72 if x<8 else .48
  return tuple(min(255,int(((col>>s)&255)*v+35)) for s in (16,8,0))+(255,)
 data=b"".join(b"\0"+bytes(c for x in range(16) for c in shard_pixel(x,y)) for y in range(16))
 p=root/("textures/item/shards/"+name+".png");p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",16,16,8,6,0,0,0))+chunk(b"IDAT",zlib.compress(data))+chunk(b"IEND",b""))
