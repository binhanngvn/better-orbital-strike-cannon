"""Check generated VFX in all nested JARs. Run from the repository after universal.py."""
import io
import struct
import math
from collections import Counter
import json
from pathlib import Path
from zipfile import ZipFile

from sys import argv

bundle = Path(argv[1]) if len(argv)>1 else next(Path("build").glob("*1.3.0-DEMO-1.21.11-26.x.jar"))
root = "assets/betterorbitalstrike/"
parts = {f"{theme}_{part}" for theme in ("ion","solar") for part in ("core","dial","rim","wave")}
parts.update("arc_"+p for p in "stars sparks shards hex pent sphere gate seal cross".split())
parts.update(("stab_mark","stab_halo"))

with ZipFile(bundle) as outer:
    targets = json.loads(outer.read("fabric.mod.json"))["jars"]
    assert len(targets)==5
    for target in targets:
        with ZipFile(io.BytesIO(outer.read(target["file"]))) as jar:
            faces = {}
            for part in sorted(parts):
                item = json.loads(jar.read(root+"items/"+part+".json"))
                assert item["model"]["model"]=="betterorbitalstrike:item/"+part
                model = json.loads(jar.read(root+"models/item/"+part+".json"))
                assert model["elements"]
                for element in model["elements"]:
                    assert all(a<b for a,b in zip(element["from"],element["to"])),part
                    assert set(element["faces"])=={"north","south","up","down","east","west"},part
                    for face in element["faces"].values():
                        texture = model["textures"][face["texture"].removeprefix("#")]
                        assert root+"textures/"+texture.split(":")[1]+".png" in jar.namelist()
                data=jar.read(root+"mesh/item/"+part+".bin")
                count=struct.unpack_from(">I",data)[0]
                assert 0<count<=30000 and len(data)==4+49*count
                edges=Counter()
                for shade,*coords in struct.iter_unpack(">B12f",data[4:]):
                    assert 0<=shade<6 and all(math.isfinite(x) for x in coords)
                    a,b,c,d=[tuple(coords[i:i+3]) for i in range(0,12,3)]
                    assert len({a,b,c,d})>=3
                    for u,v in ((a,b),(b,c),(c,d),(d,a)):
                        if u!=v:edges[u,v]+=1
                for (u,v),n in edges.items():
                    assert n==1 and edges[v,u]==1,(part,u,v,n,edges[v,u])
                if part in {"arc_pent","arc_hex","arc_stars","arc_sphere","arc_sparks","arc_shards"}:
                    strokes=jar.read(root+"mesh/item/"+part+".strokes")
                    assert struct.unpack_from(">I",strokes)[0]==count
                    offset,total,stroke_count=4,0,0
                    while offset<len(strokes):
                        sections,sides,closed=struct.unpack_from(">HB?",strokes,offset)
                        assert sections and sides
                        stroke_count+=1
                        total+=sections*sides
                        offset+=4+12*sections
                    assert total==count and offset==len(strokes),part
                    stars={"arc_stars":9,"arc_shards":6,"arc_sparks":12}
                    if part in stars:
                        assert stroke_count==stars[part],part
                faces[part]=count
            sphere = sum(faces["arc_"+p]*n for p,n in (("hex",20),("pent",12),("sphere",3),("stars",12)))
            burst = 35*faces["arc_shards"]+24*faces["arc_sparks"]
            print(target["file"],len(parts),"closed meshes",sphere,"sphere faces",burst,"burst faces")
