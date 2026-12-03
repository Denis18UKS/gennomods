from pathlib import Path
import json,struct,zlib
p=Path("project")
for file in [p/"gradle.properties",p/"src/main/resources/META-INF/neoforge.mods.toml"]:
 file.write_text(file.read_text().replace("1.5.0-beta.2","1.5.0-beta.3"))
a=p/"src/main/resources/assets/newdawn"
# Original 16x16 pixel art, forged steel, brass and lavender accents.
pal={".":(0,0,0,0),"k":(23,20,24,255),"d":(48,43,49,255),"s":(77,83,91,255),"l":(144,151,154,255),"b":(145,99,49,255),"g":(220,172,86,255),"p":(176,126,218,255),"h":(226,198,248,255),"w":(237,221,185,255)}
sprites={
"npc_tool":[
"................","...kkkkkkkkkk...","..klsssssssdk...","..ksgdddddbsk...","..ksdkkkkkdsk...","..ksdkhhhkdsk...","..ksdkhphkdsk...","..ksdkkhkkdsk...","..ksdkpppkdsk...","..kskpppppk sk..".replace(" ",""),"..ksdkkkkkdsk...","..ksdddddddsk...","..ksgbbbbgssk...","..kdsssssssdk...","...kkkkkkkkkk...","................"],
"dialogue_tool":[
"................","..kkkkkkkkkk....",".klsssssssdk....",".ksbbbbbbbsk....",".ksgwwwwwgsk....",".ksgwkkwwgsk....",".ksgwwwwwgsk....",".ksgwkkkwgsk....",".ksgwwwwwgsk....",".ksgbbbkkkkkkkk.",".kdsssklpppphpk.","..kkkkkppkkpppk.","......kpppppppk.","......kkpppkkkk.","........kpk.....",".........k......"],
"save_card":[
"................","..kkkkkkkkkk....",".klsssssssgbk...",".kslwwwwlsbbbk..",".kslwwkwlsbsgk..",".kslwwkwlsbsgk..",".kslwwwwlsbsgk..",".ksddddddsbsgk..",".kspppppppbsgk..",".ksphhhhhpbsgk..",".ksphkkhhpbsgk..",".ksphhhhhpbsgk..",".ksphkkkhpbsgk..",".kdsssssssbddk..","..kkkkkkkkkkk...","................"]}
def chunk(t,d):return struct.pack(">I",len(d))+t+d+struct.pack(">I",zlib.crc32(t+d)&0xffffffff)
for name,rows in sprites.items():
 rows=[r[:16].ljust(16,".") for r in rows]
 assert len(rows)==16
 raw=b"".join(b"\0"+b"".join(bytes(pal[c]) for c in r) for r in rows)
 png=b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",16,16,8,6,0,0,0))+chunk(b"IDAT",zlib.compress(raw))+chunk(b"IEND",b"")
 dest=a/"textures/item"/(name+".png");dest.parent.mkdir(parents=True,exist_ok=True);dest.write_bytes(png)
 (a/"models/item"/(name+".json")).write_text(json.dumps({"parent":"minecraft:item/generated","textures":{"layer0":"newdawn:item/"+name}}))

j=p/"src/main/java/com/denis/newdawn"
network=j/"network/NewDawnNetwork.java"
s=network.read_text().replace('PROTOCOL_VERSION = "11"','PROTOCOL_VERSION = "12"')
assert "com.denis.newdawn.resource.StoryAssets.register(registrar);" in s
network.write_text(s.replace("com.denis.newdawn.resource.StoryAssets.register(registrar);","com.denis.newdawn.resource.StoryAssets.register(registrar);\n        com.denis.newdawn.resource.ResourceImport.register(registrar);"))
