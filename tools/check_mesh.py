"""Check generated VFX in all nested JARs. Run from the repository after universal.py."""
import io
import json
from pathlib import Path
from zipfile import ZipFile

from sys import argv

bundle = Path(argv[1]) if len(argv)>1 else next(Path("build").glob("*1.3.0-1.21.11-26.x.jar"))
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
                faces[part] = 6*len(model["elements"])
            sphere = sum(faces["arc_"+p]*n for p,n in (("hex",20),("pent",12),("sphere",3),("stars",12)))
            burst = 35*faces["arc_shards"]+24*faces["arc_sparks"]
            assert max(sphere,burst)<10000
            print(target["file"],len(parts),"solid models",sphere,"sphere faces",burst,"burst faces")
