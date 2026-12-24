"""The few small parts of worn armor that stand off it, also over a trim. PARTS: enhancement -> name -> grid (rows, '/' between); W: enhancement -> slot -> placements
(part, bone, x y z of its foot in the bone's pixels, turn x y z, both sides?, motion)"""

PARTS = {
    "anchored": {"horn": "..5/.54/44./32.", "barb": ".5../.45./3432"},
    "drift": {"chip": ".5./545/434/.2."},
    "upfall": {"tuft": "..5../5.4.5/43434/23332"},
    "chained": {"tail": ".4./3.3/3.3/.4./.5./.4./3.3/3.3/.4."},
    "pinned": {"nail": "666/.4./.3."},
    "rebound": {"lip": ".4554./344443/122221"},
    "hushed": {"feeler": ".55/44./.4./.3.", "fluff": ".5.4./45454"},
}
W = {
    "anchored": {
        "head": [("horn", "head", (5, -6, -2), (0, -20, 8), 1, "")],
        "chest": [("barb", "arm", (1.4, -2.9, 0), (0, 90, 0), 1, "")],
    },
    "drift": {
        "head": [("chip", "head", (0, -5.6, -5.3), (0, 0, 0), 0, "")],
        "chest": [("chip", "arm", (1.6, -4.2, 0), (0, 0, 0), 1, "bob")],
    },
    "upfall": {
        "head": [("tuft", "head", (0, -7.6, -5.2), (-8, 0, 0), 0, "")],
        "chest": [("tuft", "arm", (1.6, -2.6, -1.6), (0, 0, 6), 1, "")],
    },
    "chained": {
        "chest": [("tail", "arm", (3.4, 8.5, 0), (0, 90, 0), 1, "sway")],
        "legs": [("tail", "leg", (2.4, 11.5, -2.8), (0, 0, 0), 0, "sway")],
    },
    "pinned": {
        "head": [("nail", "head", (3, -8.6, 0), (0, 90, 0), 1, "")],
        "chest": [("nail", "arm", (1.4, -2.8, 0), (0, 0, 12), 1, "")],
    },
    "rebound": {
        "head": [("lip", "head", (0, -5, -5.3), (0, 0, 0), 0, "")],
        "chest": [("lip", "arm", (3.6, 1.2, 0), (0, 90, 8), 1, "")],
    },
    "hushed": {
        "head": [("feeler", "head", (1.8, -8.6, -3), (-20, -15, 0), 1, "sway")],
        "chest": [("fluff", "arm", (1.4, -2.7, 0), (0, 90, 0), 1, "")],
    },
}
