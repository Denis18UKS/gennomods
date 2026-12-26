import json
from pathlib import Path
root=Path(__file__).resolve().parents[1]
data=root/"src/main/resources/data/modularamulets"
read=lambda p:json.loads(p.read_text(encoding="utf-8"))
spec=read(root/"docs/ore-generation.json")
assert len(spec)==28
for zone in ("other","swamp","mangrove"):
 suffix="" if zone=="other" else "_"+zone
 modifier=read(data/"neoforge/biome_modifier"/("add_gem_ores"+suffix+".json"))
 assert len(modifier["features"])==28 and len(set(modifier["features"]))==28
 assert modifier["step"]=="underground_ores"
 for name,cfg in spec.items():
  ore=name+"_ore"; feature=ore+suffix
  assert "modularamulets:"+feature in modifier["features"]
  placed=read(data/"worldgen/placed_feature"/(feature+".json"))
  configured=read(data/"worldgen/configured_feature"/(ore+".json"))
  assert placed["feature"]=="modularamulets:"+ore
  assert configured["config"]["size"]==cfg["size"]
  assert configured["config"]["discard_chance_on_air_exposure"]==0
  freq=placed["placement"][0]
  actual=freq["count"] if freq["type"]=="minecraft:count" else 1/freq["chance"]
  assert actual==cfg["attempts_per_chunk"][zone]
  assert placed["placement"][2]["height"]["min_inclusive"]["absolute"]==-59
  assert placed["placement"][2]["height"]["max_inclusive"]["absolute"]==cfg["max"]
  assert placed["placement"][-1]["type"]=="minecraft:biome"
  assert cfg["attempts_per_chunk"]["swamp"]>cfg["attempts_per_chunk"]["mangrove"]>cfg["attempts_per_chunk"]["other"]
for name,cfg in spec.items():
 for kind in ("smelting","blasting"):
  recipe=read(data/"recipe"/(kind+"_"+name+".json"))
  assert recipe["type"]=="minecraft:"+kind
  assert recipe["ingredient"]=={"item":"modularamulets:"+name+"_ore"}
  assert recipe["result"]=={"id":"modularamulets:"+name,"count":1}
 loot=read(data/"loot_table/blocks"/(name+"_ore.json"))
 children=loot["pools"][0]["entries"][0]["children"]
 assert children[0]["name"]=="modularamulets:"+name+"_ore"
 assert children[1]["name"]=="modularamulets:"+name+"_shard"
tag=read(data/"tags/worldgen/biome/ordinary_overworld.json")
assert set(tag["remove"])=={"minecraft:swamp","minecraft:mangrove_swamp"}
print("PASS: 28 configured ores, 84 placed features, 3 biome modifiers, 56 guaranteed smelting/blasting recipes and 28 ore loot tables")
