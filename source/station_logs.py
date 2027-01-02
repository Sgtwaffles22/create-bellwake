"""Four signed field logs on the existing lecterns. Short lines fit the vanilla 114-pixel page."""
import json
from pathlib import Path

LOGS={
    'breakwater': ('A Blue Thread','BREAKWATER',[
        "Tess came up with a blue thread caught in her glove. Said she'd brushed a sleeve on the way into Sounding.\n\nI asked who was in it. She said nobody.",
        "Word is there's a blue Lineman suit by the moon pool at Sounding. Good for 1,200 m in deep seas.\n\nLook for lights on the cliff about 500 m down.",
        "Take the Sounder off the stand here. Six hundred metres in deep water, if all four seals hold.\n\nBring a full backtank. I spent the last of mine finding Tess."
    ]),
    'sounding': ('Two Knocks','SOUNDING',[
        "Found the blue suit by the moon pool. One loose stitch at the cuff.\n\nI was trying it on when somebody knocked twice on the glass.",
        "We found a crate marked BATHYAL, its lid bent out from inside.\n\nTess swears they keep a Breaker suit down there. Rated for 1,800 m.",
        "The blue suit holds to 1,200 m in the deep seas. Find the floating platform. Its bell line leads straight to Bathyal, about a kilometre down."
    ]),
    'bathyal': ('The Last Hundred','BATHYAL',[
        "I owe Tess a week's pay. The Breaker is real. We got it out of the crate with two bars and a very patient man on the crank.",
        "Its plate says 1,800 m. That leaves precious little room at the bottom.\n\nA rumour came up the cable about a spare set in the trench. Nobody wants to go and count.",
        "Take the chart and sonar from the locker. Run a shaft into the sonar and tap it with the chart.\n\nTwo knocks means haul me up. I made Tess promise."
    ]),
    'trench': ('The Answer','TRENCH',[
        "The spare was here. Same cast boots, same 1,800 m plate. Somebody had polished the glass with a scrap of blue cloth.",
        "I was winding the vault drive when I heard Tess on the line. Two knocks.\n\nI knocked twice to answer. The bell went up empty.",
        "I can see the cable end swinging in the light outside.\n\nIt stopped knocking as soon as it left the bottom.\n\nSomething in the vault kept answering."
    ])
}

def lectern(station,entry=None):
    title,place,pages=entry if entry is not None else LOGS[station]
    def page(body):
        return json.dumps({"text":"","extra":[
            {"text":place+"\n","color":"dark_red","bold":True},
            {"text":title+"\n\n","color":"dark_gray","italic":True},
            {"text":body,"color":"black"}
        ]},separators=(',',':'))
    content=dict(title=title,author="E. Venn",generation=0,resolved=True,
                 pages=[page(body) for body in pages])
    book=dict(id='minecraft:written_book',count=1,components={'minecraft:written_book_content':content})
    return dict(id="minecraft:lectern",Book=book,Page=0)

def recovery_tables():
    """Expose the same originals to /loot for older or already visited stations."""
    folder=Path('res/data/bellwake/loot_table/station_logs')
    folder.mkdir(parents=True,exist_ok=True)
    for station in LOGS:
        book=lectern(station)['Book']
        item=dict(type='minecraft:item',name=book['id'],functions=[
            dict(function='minecraft:set_components',components=book['components'])])
        table=dict(type='minecraft:chest',pools=[dict(rolls=1,entries=[item])])
        (folder/(station+'.json')).write_text(json.dumps(table,indent=2)+'\n')

if __name__=='__main__':
    recovery_tables()
