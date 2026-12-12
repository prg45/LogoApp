import json, sys
# id, word, article, syllables, category, sounds "k:initial,..."
ITEMS = """
kanne|Kanne|die|Kan-ne|dinge|k:initial
tanne|Tanne|die|Tan-ne|natur|t:initial
katze|Katze|die|Kat-ze|tiere|k:initial
tatze|Tatze|die|Tat-ze|tiere|t:initial
tasche|Tasche|die|Ta-sche|dinge|sch:medial
tasse|Tasse|die|Tas-se|dinge|s:medial
maus|Maus|die|Maus|tiere|m:initial
haus|Haus|das|Haus|dinge|h:initial
hose|Hose|die|Ho-se|kleidung|h:initial
rose|Rose|die|Ro-se|natur|r:initial
hase|Hase|der|Ha-se|tiere|h:initial
nase|Nase|die|Na-se|koerper|n:initial
hund|Hund|der|Hund|tiere|h:initial
mund|Mund|der|Mund|koerper|m:initial
kuh|Kuh|die|Kuh|tiere|k:initial
schuh|Schuh|der|Schuh|kleidung|sch:initial
bus|Bus|der|Bus|fahrzeuge|b:initial
nuss|Nuss|die|Nuss|essen|n:initial
ball|Ball|der|Ball|dinge|
mond|Mond|der|Mond|natur|
fisch|Fisch|der|Fisch|tiere|sch:final
apfel|Apfel|der|Ap-fel|essen|
auto|Auto|das|Au-to|fahrzeuge|
sonne|Sonne|die|Son-ne|natur|
tiger|Tiger|der|Ti-ger|tiere|
schnecke|Schnecke|die|Schne-cke|tiere|sch:initial
banane|Banane|die|Ba-na-ne|essen|
telefon|Telefon|das|Te-le-fon|dinge|
karotte|Karotte|die|Ka-rot-te|essen|k:initial
elefant|Elefant|der|E-le-fant|tiere|
giraffe|Giraffe|die|Gi-raf-fe|tiere|
tomate|Tomate|die|To-ma-te|essen|t:initial
krokodil|Krokodil|das|Kro-ko-dil|tiere|k:initial
hubschrauber|Hubschrauber|der|Hub-schrau-ber|fahrzeuge|sch:medial
erdbeere|Erdbeere|die|Erd-bee-re|essen|
schildkroete|Schildkröte|die|Schild-krö-te|tiere|sch:initial
pinguin|Pinguin|der|Pin-gu-in|tiere|
schmetterling|Schmetterling|der|Schmet-ter-ling|tiere|sch:initial
spinne|Spinne|die|Spin-ne|tiere|sch:initial
buch|Buch|das|Buch|spielzeug|
puzzle|Puzzle|das|Puz-zle|spielzeug|
buntstift|Buntstift|der|Bunt-stift|spielzeug|sch:medial
seifenblasen|Seifenblasen|die|Sei-fen-bla-sen|spielzeug|
drachen|Drachen|der|Dra-chen|spielzeug|
roller|Roller|der|Rol-ler|spielzeug|
teddy|Teddy|der|Ted-dy|spielzeug|
trommel|Trommel|die|Trom-mel|spielzeug|
wuerfel|Würfel|der|Wür-fel|spielzeug|
trinken|Trinken|-|Trin-ken|alltag|
essen|Essen|-|Es-sen|alltag|
toilette|Toilette|die|Toi-let-te|alltag|
schlafen|Schlafen|-|Schla-fen|alltag|
spielen|Spielen|-|Spie-len|alltag|
mehr|Mehr|-|Mehr|alltag|
fertig|Fertig|-|Fer-tig|alltag|
ja|Ja|-|Ja|alltag|
nein|Nein|-|Nein|alltag|
hilfe|Hilfe|-|Hil-fe|alltag|
aua|Aua|-|Au-a|alltag|
kuscheln|Kuscheln|-|Ku-scheln|alltag|
draussen|Nach draußen|-|Nach drau-ßen|alltag|
"""
PAIRS = [("kanne","tanne","k–t"),("katze","tatze","k–t"),("tasche","tasse","sch–s"),
         ("maus","haus","m–h"),("hose","rose","h–r"),("hase","nase","h–n"),
         ("hund","mund","h–m"),("kuh","schuh","k–sch"),("bus","nuss","b–n")]
items = []
for line in ITEMS.strip().splitlines():
    i, w, art, syl, cat, snd = line.split("|")
    it = {"id": i, "word": w, "syllables": syl.replace(" ", "-").split("-"),
          "image": f"images/{i}.png", "category": cat}
    if art != "-":
        it["article"] = art
    if snd:
        it["sounds"] = [{"sound": s.split(":")[0], "position": s.split(":")[1]} for s in snd.split(",")]
    items.append(it)
pairs = [{"id": f"{a}-{b}", "a": a, "b": b, "contrast": c} for a, b, c in PAIRS]
pid = lambda c: [p["id"] for p in pairs if p["contrast"] in c]
def snd(sounds, pos):
    return [i["id"] for i in items if any(x["sound"] in sounds and (pos is None or x["position"] == pos) for x in i.get("sounds", []))]
# The bundled words for practising (everyday words like „Ja“ or „Trinken“ are for the picture board).
words = [i for i in items if i["category"] != "alltag"]
ids = lambda xs: [i["id"] for i in xs]
of = lambda *cats: ids(i for i in items if i["category"] in cats)
TAFEL = ["bildertafel", "bilder-kino"]
KINO_TIERE = ["katze", "hund", "kuh", "maus", "hase", "fisch", "tiger", "elefant", "giraffe",
              "krokodil", "pinguin", "schildkroete", "schnecke", "schmetterling", "spinne"]
sets = [
  {"id": "paare-alle", "title": "Alle Wortpaare", "pairs": [p["id"] for p in pairs]},
  {"id": "paare-k-t", "title": "k – t (Kanne / Tanne)", "pairs": pid(["k–t"])},
  {"id": "paare-sch", "title": "sch – s / sch – k (Tasche / Tasse)", "pairs": pid(["sch–s", "k–sch"])},
  {"id": "paare-reime", "title": "Reimwörter (Maus / Haus)", "pairs": pid(["m–h","h–r","h–n","h–m","b–n"])},
  {"id": "silben-alle", "title": "Wörter mit 1 bis 3 Silben", "items": ids(i for i in words if len(i["syllables"]) <= 3), "games": ["silben-trommel"]},
  {"id": "silben-1-2", "title": "Wörter mit 1 oder 2 Silben", "items": ids(i for i in words if len(i["syllables"]) <= 2), "games": ["silben-trommel"]},
  {"id": "benennen-alle", "title": "Alle Wörter", "items": ids(words), "games": ["was-ist-das"]},
  {"id": "benennen-tiere", "title": "Tiere", "items": [i["id"] for i in items if i["category"] == "tiere"], "games": ["was-ist-das"]},
  {"id": "benennen-k-t", "title": "Wörter mit k und t am Anfang", "items": snd(["k", "t"], "initial"), "games": ["was-ist-das"]},
  # Sets with an icon are also the bundled boards of „Bildertafel“, in this order.
  {"id": "tafel-alltag", "title": "Alltag", "icon": "kuscheln", "items": of("alltag"), "games": ["bildertafel"]},
  {"id": "kino-tiere", "title": "Tiere", "icon": "katze", "items": KINO_TIERE, "games": TAFEL},
  {"id": "tafel-essen", "title": "Essen und Trinken", "icon": "apfel", "items": ["trinken"] + of("essen"), "games": TAFEL},
  {"id": "tafel-spielsachen", "title": "Spielsachen", "icon": "ball", "items": ["ball", "auto", "teddy"] + [i for i in of("spielzeug") if i != "teddy"], "games": TAFEL},
  {"id": "tafel-fahrzeuge", "title": "Fahrzeuge", "icon": "auto", "items": of("fahrzeuge"), "games": TAFEL},
  {"id": "tafel-alle", "title": "Alle Wörter", "items": ids(items), "games": TAFEL},
  {"id": "benennen-sch", "title": "Wörter mit sch", "items": snd(["sch"], None), "games": ["was-ist-das"]},
]
json.dump({"items": items, "minimalPairs": pairs, "wordSets": sets}, open(sys.argv[1], "w"), ensure_ascii=False, indent=2)
