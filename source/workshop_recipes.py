"""Keep vanilla routes and mirror their parts in dedicated Create recipes."""
from pathlib import Path
import json

recipes=Path(__file__).parent/'res/data/bellwake/recipe'
def save(name,data):
    (recipes/(name+'.json')).write_text(json.dumps(data,indent=2)+'\n')
for path in sorted(recipes.glob('*.json')):
    recipe=json.loads(path.read_text())
    kind=recipe['type']
    if kind=='minecraft:stonecutting':
        save('saw_'+path.stem, dict(type='create:cutting', ingredients=[recipe['ingredient']],
                                  processing_time=50, results=[recipe['result']]))
    elif kind=='minecraft:crafting_shapeless' or path.stem in ('ore_radar','mob_radar'):
        if kind=='minecraft:crafting_shapeless':
            parts=recipe['ingredients']
            # A is the armor blank. Keep it at the join in every suit.
            rows={3:['BAC'],4:['BAC',' D '],5:[' B ','CAD',' E '],6:['BAC','DEF']}[len(parts)]
            key=dict(zip('ABCDEF',parts))
        else:
            rows,key=recipe['pattern'],recipe['key']
        save('mechanical_'+path.stem,dict(type='create:mechanical_crafting',category='misc',pattern=rows,
             key=key,result=recipe['result'],accept_mirrored=False,show_notification=False))
for metal,dye in dict(iron='gray',rusted='red',ivory='white',ochre='yellow',verdigris='cyan').items():
    parts=['create:iron_sheet','create:iron_sheet','minecraft:iron_nugget','minecraft:'+dye+'_dye']
    save(metal+'_plating',dict(type='create:compacting', ingredients=[dict(item=p) for p in parts],
                               results=[dict(id='bellwake:'+metal+'_plating',count=1)]))
