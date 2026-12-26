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
for z,r,d in [(-1.48,1.26,.44),(-1.04,1.78,.32),(-.72,2.45,.32),(-.40,2.65,.8),(.40,2.45,.32),(.72,1.78,.32),(1.04,1.26,.44)]:
 gem+=oct_ring(0,3.55,z,r,d)
# fine engraved corner bands on the crown give a stronger facet read
for ang in (0,90,180,270):
 for z in (-1.35,.80):
  gem.append(cube(-1.15,5.25,z,2.3,.35,.55,True,[0,0,ang],[0,3.55,0]))
# Brass cradle encloses the pale, unfinished seed at its base. The crystal itself
# is the same true faceted renderer, stretched into a distinct raw-cut silhouette.
blank_mount=[]
for x,z,w,d in [(-2.2,-1.7,4.4,.48),(-2.2,1.22,4.4,.48),(-2.2,-1.22,.48,2.44),(1.72,-1.22,.48,2.44)]:
 blank_mount.append(cube(x,.15,z,w,.68,d))
for x in (-1.9,1.5):
 for z in (-1.55,1.12):blank_mount.append(cube(x,.68,z,.40,.65,.43))
for kind in ("pendant","amulet","crystal","blank","shard"):
 if kind=="blank":
  bones=[bone("root",[0,3.55,0]),bone("frame_blank",[0,0,0],"root",blank_mount),bone("gem_core",[0,3.55,0],"root",gem)]
 elif kind=="shard":
  bones=[bone("root",[0,3.55,0]),bone("gem_core",[0,3.55,0],"root",[cube(-.9,2.4,-.55,1.8,2.2,1.1,True,[0,0,18],[0,3.55,0])])]
 elif kind=="crystal":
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
 an["animation.modularamulets."+name]={"loop":loop,"animation_length":length,"bones":{"sway":{"rotation":kframes(length,amp)},"gem_core":{"scale":{"0.0":[1,1,1],str(length):[1,1,1]}}}}
save("animations/amulet.animation.json",{"format_version":"1.8.0","animations":an})
# Validate all exported geometry/animation data before Gradle packs it.
for path in root.rglob("*.json"):json.loads(path.read_text())
print("Generated 5 modular GeckoLib models, 11 animation clips and atlas")

# Individual shard icons, generated from the same palette.
PALETTE={"ruby":16719928,"sapphire":1462015,"emerald":2218319,"amethyst":10761709,"amber":16752667,"aquamarine":2415085,"diamond":14218751,"onyx":4733256,"topaz":16768813,"jade":10544963,"moonstone":8894719,"sunstone":16762967,"silver":13027798,"garnet":10426170,"tourmaline":3329228,"opal":15263202,"citrine":15241013,"quartz_crystal":16055551,"tanzanite":7686344,"lazurite":3775449,"agate":13613199,"rhodonite":13911691,"larimar":10214632,"labradorite":6841731,"malachite":9424204,"heliodor":15779388,"alexandrite":7683240,"morganite":15380164,"blank":13544056}
for name,col in PALETTE.items():
 def shard_pixel(x,y):
  if not (3<=y<=13 and max(2,7-y//2)<=x<=min(13,17-y//2)):return (0,0,0,0)
  v=1.0 if x+y<13 else .72 if x<8 else .48
  return tuple(min(255,int(((col>>s)&255)*v+35)) for s in (16,8,0))+(255,)
 data=b"".join(b"\0"+bytes(c for x in range(16) for c in shard_pixel(x,y)) for y in range(16))
 p=root/("textures/item/shards/"+name+".png");p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",16,16,8,6,0,0,0))+chunk(b"IDAT",zlib.compress(data))+chunk(b"IEND",b""))

# Pixel-art codex: dark leather cover, gilt spine and corner clasps,
# inset violet gemstone, ivory page edges. 32x32 native pixel texture.
def write_icon(name,grid):
 h=len(grid);w=len(grid[0])
 data=b"".join(b"\0"+bytes(c for pixel in row for c in pixel) for row in grid)
 p=root/("textures/item/"+name+".png");p.parent.mkdir(parents=True,exist_ok=True)
 p.write_bytes(b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",w,h,8,6,0,0,0))+chunk(b"IDAT",zlib.compress(data))+chunk(b"IEND",b""))
def canvas():return [[(0,0,0,0) for _ in range(32)]for _ in range(32)]
def rgb(h):return tuple(bytes.fromhex(h))+(255,)
def poly(grid,points,color):
 for y in range(32):
  for x in range(32):
   inside=False
   for i,(ax,ay) in enumerate(points):
    bx,by=points[(i+1)%len(points)]
    if (ay>y+.5)!=(by>y+.5) and x+.5<(bx-ax)*(y+.5-ay)/(by-ay)+ax:inside=not inside
   if inside:grid[y][x]=rgb(color)
def rect(g,x,y,w,h,c):poly(g,[(x,y),(x+w,y),(x+w,y+h),(x,y+h)],c)
g=canvas()
poly(g,[(4,7),(24,3),(29,6),(29,25),(8,30),(3,26)],"1b1524")
poly(g,[(8,10),(28,6),(28,25),(8,29)],"bba98b")
poly(g,[(9,12),(27,8),(27,23),(9,27)],"ead6ae")
for y in (17,20,23,26):poly(g,[(9,y),(27,y-4),(27,y-3),(9,y+1)],"bdab8f")
poly(g,[(3,6),(23,2),(27,5),(26,24),(7,28),(3,25)],"30263e")
poly(g,[(5,7),(23,4),(25,6),(24,23),(7,26),(5,24)],"514064")
poly(g,[(7,8),(22,5),(23,7),(22,22),(8,25),(7,23)],"362a49")
poly(g,[(3,6),(6,7),(6,26),(3,25)],"9e7547")
for y in (8,13,19,24):rect(g,3,y,4,1,"e6bc74")
for x,y in [(8,8),(21,5),(8,22),(21,20)]:
 rect(g,x,y,3,2,"c69957");rect(g,x,y,1,1,"f7db9a")
poly(g,[(14,9),(18,9),(21,12),(20,17),(16,21),(11,18),(10,13)],"c99b59")
poly(g,[(14,10),(18,10),(20,13),(19,17),(16,20),(12,17),(11,13)],"7743b1")
poly(g,[(14,10),(18,10),(16,14),(11,13)],"e5c4ff")
poly(g,[(11,13),(16,14),(16,20),(12,17)],"ac77e6")
poly(g,[(16,14),(20,13),(19,17),(16,20)],"633293")
rect(g,13,12,2,1,"fff1ff")
write_icon("guide",g)

# Pixel-art deepslate ore textures: dark layered matrix, angular coloured crystal
# clusters with dark outlines, cut faces and small specular glints.
ORE_PALETTE={"ruby":16719928,"sapphire":1462015,"emerald":2218319,"amethyst":10761709,"amber":16752667,"aquamarine":2415085,"diamond":14218751,"onyx":4733256,"topaz":16768813,"jade":10544963,"moonstone":8894719,"sunstone":16762967,"silver":13027798,"garnet":10426170,"tourmaline":3329228,"opal":15263202,"citrine":15241013,"quartz_crystal":16055551,"tanzanite":7686344,"lazurite":3775449,"agate":13613199,"rhodonite":13911691,"larimar":10214632,"labradorite":6841731,"malachite":9424204,"heliodor":15779388,"alexandrite":7683240,"morganite":15380164}
for name,col in ORE_PALETTE.items():
 import random
 rng=random.Random(name)
 grid=[[] for _ in range(16)]
 for y in range(16):
  for x in range(16):
   v=47+((x*5+y*3)%11)+rng.randrange(-7,8)
   if (y+(x//4))%5==0:v-=12
   grid[y].append((v,v+2,v+5,255))
 def shade(x,y,fac,white=0):
  if 0<=x<16 and 0<=y<16:
   grid[y][x]=tuple(max(0,min(255,round(((col>>s)&255)*fac+white))) for s in (16,8,0))+(255,)
 for cx,cy in [(3,4),(11,6),(6,12),(13,13)]:
  for dx,dy in [(0,-2),(-1,-1),(0,-1),(1,-1),(-2,0),(-1,0),(0,0),(1,0),(2,0),(-1,1),(0,1),(1,1),(0,2)]:
   shade(cx+dx,cy+dy,.52,17)
  for dx,dy,k,w in [(-1,-1,.97,40),(0,-1,1,85),(1,-1,.85,22),(-1,0,1,24),(0,0,1,20),(1,0,.82,14),(-1,1,.72,12),(0,1,.78,15),(1,1,.58,12),(0,2,.61,12)]:shade(cx+dx,cy+dy,k,w)
 h=w=16
 data=b"".join(b"\0"+bytes(c for pixel in row for c in pixel) for row in grid)
 p=root/("textures/block/"+name+"_ore.png");p.parent.mkdir(parents=True,exist_ok=True)
 p.write_bytes(b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",w,h,8,6,0,0,0))+chunk(b"IDAT",zlib.compress(data))+chunk(b"IEND",b""))
