"""Check the two ships for disconnected blocks and the liner for a clear port breach."""
from liner import beam
from ship import make


def check_hull(kind):
    ship = make(kind)
    remaining = {p for p, block in ship.blocks.items() if block != "water"}
    count = len(remaining)
    todo = [remaining.pop()]
    while todo:
        x, y, z = todo.pop()
        for neighbor in ((x-1,y,z), (x+1,y,z), (x,y-1,z), (x,y+1,z), (x,y,z-1), (x,y,z+1)):
            if neighbor in remaining:
                remaining.remove(neighbor)
                todo.append(neighbor)
    assert not remaining, f"{kind} detached blocks at {sorted(remaining)[:10]}"
    print(f"PASS {kind} has one connected hull with {count} non-water blocks")
    return ship


def check_atrium(liner):
    for (x,y,z), block in liner.blocks.items():
        if -12 <= x <= 4 and 3 <= y <= 11 and 28 <= z <= 44:
            assert "_stairs" not in block, (x,y,z,block)
    # Follow the flare of the shell along the entire former tear. Only the
    # missing plate may pass through the port side below the promenade.
    opening = {(y,z) for y in (5,6) for z in (35,36,37)}
    for z in range(21,51):
        for y in range(2,12):
            wall = -beam(y,z)
            if (y,z) in opening:
                for x in range(-12,1):
                    assert liner.get(x,y,z) == "water", (x,y,z,liner.get(x,y,z))
            else:
                shell = liner.get(wall,y,z)
                assert shell and shell.endswith(("_plating", "_stained_glass", "dark_prismarine")), (wall,y,z,shell)
            if y in (7,11):
                for x in range(wall,-7):
                    assert liner.get(x,y,z) not in (None,"water"), (x,y,z)
    print("PASS port hull and promenade restored around a single 3 by 2 waterline opening")
    print("PASS clear swim path through the side to the mosaic with no atrium stairs")


if __name__ == "__main__":
    check_hull("tug")
    check_atrium(check_hull("liner"))
