import argparse
import csv
import html
import random
import re
import sys
import time
from collections import deque
from pathlib import Path

import requests

API = "https://commons.wikimedia.org/w/api.php"
USER_AGENT = "VesselRegistryCoursework/1.0 (educational project)"
ML_DIR = Path(__file__).resolve().parent.parent

SHIP_CATEGORY = re.compile(r"\(ship, (\d{4})\)$")
IMO_CATEGORY = re.compile(r"^Category:IMO (\d{7})$")
IMO_IN_TITLE = re.compile(r"IMO[\s_:.-]*(\d{7})(?!\d)")
IMAGE_TITLE = re.compile(r"\.(jpe?g|png)$", re.IGNORECASE)

SEEDS = {
    "CARGO": [("Container ships", 0), ("General cargo ships", 0), ("Bulk carriers", 0)],
    "TANKER": [("Oil tankers", 0), ("Chemical tankers", 0), ("Product tankers", 0)],
    "CRUISE": [("Cruise ships by name", 0)],
    "CARRIER": [("Aircraft carriers by class", 1)],
    "MILITARY": [("Frigates by class", 1), ("Destroyers by class", 1), ("Corvettes by class", 1)],
}
LETTERING = ["Ship letterings with IMO number", "IMO number on ships"]
SKIP_CATEGORY = ("video", "models of", " in art", "interior", "shipwreck", "incident", "operations",
                 "carrier-based", "systems", "proposed", "tugboat", "drawing", "plans", "maps", "logo",
                 "insignia", "crew", "people", "in motion", "front views", "by view", "by setting",
                 "by orientation", "by location", "by condition", "with other subjects", "museum",
                 "by year", "by era", "by shipping company", "by type")
SKIP_FILE = ("interior", "model", "drawing", "plan", "map", "logo", "insignia", "crew", "deck",
             "bridge", "engine", "cabin", "badge", "patch", "diagram", "lettering")
MANIFEST_FIELDS = ["set", "label", "imo", "file", "title", "page_url", "author", "license", "license_url",
                   "width", "height"]


class Commons:
    def __init__(self, delay: float) -> None:
        self.session = requests.Session()
        self.session.headers["User-Agent"] = USER_AGENT
        self.delay = delay
        self.requests_made = 0

    def get(self, **params) -> dict:
        params = {"action": "query", "format": "json", "formatversion": "2", "maxlag": "5", **params}
        for attempt in range(6):
            time.sleep(self.delay)
            self.requests_made += 1
            try:
                response = self.session.get(API, params=params, timeout=60)
            except (requests.ConnectionError, requests.Timeout) as e:
                wait = 10 * (attempt + 1)
                print(f"  нет связи ({type(e).__name__}), повтор через {wait} с", file=sys.stderr)
                time.sleep(wait)
                continue
            if response.status_code in (429, 500, 502, 503, 504):
                wait = int(response.headers.get("Retry-After", 5 * (attempt + 1)))
                print(f"  сервер просит подождать {wait} с", file=sys.stderr)
                time.sleep(wait)
                continue
            response.raise_for_status()
            data = response.json()
            if data.get("error", {}).get("code") == "maxlag":
                time.sleep(5 * (attempt + 1))
                continue
            return data
        raise RuntimeError(f"Commons API не отвечает: {params}")

    def members(self, category: str, kind: str, limit: int) -> list[str]:
        titles: list[str] = []
        params = {"list": "categorymembers", "cmtitle": f"Category:{category}", "cmtype": kind,
                  "cmlimit": "500", "cmprop": "title"}
        while len(titles) < limit:
            data = self.get(**params)
            titles += [m["title"] for m in data.get("query", {}).get("categorymembers", [])]
            if "continue" not in data:
                break
            params.update(data["continue"])
        return titles[:limit]

    def categories_of(self, titles: list[str]) -> dict[str, list[str]]:
        result: dict[str, list[str]] = {}
        for i in range(0, len(titles), 50):
            data = self.get(prop="categories", titles="|".join(titles[i:i + 50]), cllimit="max")
            for page in data.get("query", {}).get("pages", []):
                result[page["title"]] = [c["title"] for c in page.get("categories", [])]
        return result

    def image_info(self, titles: list[str], width: int) -> dict[str, dict]:
        result: dict[str, dict] = {}
        for i in range(0, len(titles), 50):
            data = self.get(prop="imageinfo", titles="|".join(titles[i:i + 50]),
                            iiprop="url|size|mime|extmetadata", iiurlwidth=str(width),
                            iiextmetadatafilter="Artist|LicenseShortName|LicenseUrl")
            for page in data.get("query", {}).get("pages", []):
                if page.get("imageinfo"):
                    result[page["title"]] = {**page["imageinfo"][0], "pageid": page.get("pageid")}
        return result

    def search_files(self, query: str, limit: int) -> list[str]:
        titles: list[str] = []
        offset = 0
        while len(titles) < limit:
            data = self.get(list="search", srsearch=query, srnamespace="6", srlimit="50", sroffset=str(offset))
            batch = [r["title"] for r in data.get("query", {}).get("search", [])]
            titles += batch
            if not batch or "continue" not in data:
                break
            offset = data["continue"]["sroffset"]
        return titles[:limit]


def is_valid_imo(imo: str) -> bool:
    return sum(int(d) * w for d, w in zip(imo[:6], range(7, 1, -1))) % 10 == int(imo[6])


def find_ships(api: Commons, seeds: list[tuple[str, int]], min_year: int) -> set[str]:
    ships: set[str] = set()
    seen: set[str] = set()
    queue = deque((seed, depth) for seed, depth in seeds)
    while queue:
        category, depth_left = queue.popleft()
        if category in seen:
            continue
        seen.add(category)
        for title in api.members(category, "subcat", limit=3000):
            name = title.removeprefix("Category:")
            year = SHIP_CATEGORY.search(name)
            if year:
                if int(year.group(1)) >= min_year:
                    ships.add(name)
            elif depth_left > 0 and not any(word in name.lower() for word in SKIP_CATEGORY):
                queue.append((name, depth_left - 1))
    print(f"  {seeds[0][0]}…: {len(ships)} судов, просмотрено категорий: {len(seen)}")
    return ships


def pick_type_photos(api: Commons, label: str, ships: list[str], count: int, used: set[str],
                     rng: random.Random) -> list[dict]:
    picked: list[dict] = []
    rng.shuffle(ships)
    for ship in ships:
        if len(picked) >= count:
            break
        files = [t for t in api.members(ship, "file", limit=40)
                 if IMAGE_TITLE.search(t) and not any(w in t.lower() for w in SKIP_FILE) and t not in used]
        if not files:
            continue
        title = rng.choice(files)
        used.add(title)
        picked.append({"set": "classify", "label": label, "title": title})
    print(f"  {label}: выбрано {len(picked)} фото из {len(ships)} судов")
    return picked


def imo_from_categories(api: Commons, titles: list[str]) -> dict[str, str]:
    result: dict[str, str] = {}
    file_categories = api.categories_of(titles)
    ship_categories: set[str] = set()
    for title, categories in file_categories.items():
        imos = {m.group(1) for c in categories if (m := IMO_CATEGORY.match(c))}
        if len(imos) == 1:
            result[title] = imos.pop()
        else:
            ship_categories.update(c for c in categories if SHIP_CATEGORY.search(c))
    parents = api.categories_of(sorted(ship_categories))
    for title, categories in file_categories.items():
        if title in result:
            continue
        imos = {m.group(1) for c in categories for p in parents.get(c, []) if (m := IMO_CATEGORY.match(p))}
        if len(imos) == 1:
            result[title] = imos.pop()
    return result


def pick_lettering(api: Commons, used: set[str]) -> list[dict]:
    titles = [t for c in LETTERING for t in api.members(c, "file", limit=500) if IMAGE_TITLE.search(t)]
    titles = sorted(set(titles) - used)
    imos = imo_from_categories(api, titles)
    picked = []
    for title in titles:
        from_title = IMO_IN_TITLE.findall(title)
        imo = from_title[0] if len(set(from_title)) == 1 else imos.get(title)
        if imo and is_valid_imo(imo):
            used.add(title)
            picked.append({"set": "ocr_lettering", "label": "", "title": title, "imo": imo})
    print(f"  крупные надписи: {len(picked)} фото с известным IMO из {len(titles)}")
    return picked


def pick_general(api: Commons, count: int, used: set[str], rng: random.Random) -> list[dict]:
    candidates = []
    for title in api.search_files("intitle:IMO filetype:bitmap", limit=count * 3):
        imos = set(IMO_IN_TITLE.findall(title))
        if title not in used and IMAGE_TITLE.search(title) and len(imos) == 1:
            imo = imos.pop()
            if is_valid_imo(imo):
                candidates.append({"set": "ocr_general", "label": "", "title": title, "imo": imo})
    rng.shuffle(candidates)
    picked = candidates[:count]
    used.update(p["title"] for p in picked)
    print(f"  обычные фото с IMO в названии: {len(picked)} из {len(candidates)} подходящих")
    return picked


def plain(text: str) -> str:
    return html.unescape(re.sub(r"<[^>]+>", "", text or "")).strip()


def file_name(row: dict, info: dict) -> str:
    extension = ".png" if info["mime"] == "image/png" else ".jpg"
    stem = str(info.get("pageid") or re.sub(r"[^A-Za-z0-9]+", "_", row["title"].removeprefix("File:"))[:60])
    if row["set"] == "classify":
        return f"classify/{row['label']}/{stem}{extension}"
    return f"ocr/{row['set']}/{stem}{extension}"


def download(session: requests.Session, url: str, target: Path, delay: float) -> bool:
    for attempt in range(5):
        time.sleep(delay)
        try:
            response = session.get(url, timeout=120)
        except (requests.ConnectionError, requests.Timeout):
            time.sleep(10 * (attempt + 1))
            continue
        if response.status_code == 429 or response.status_code >= 500:
            time.sleep(int(response.headers.get("Retry-After", 10 * (attempt + 1))))
            continue
        if response.status_code != 200 or not response.headers.get("Content-Type", "").startswith("image/"):
            return False
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(response.content)
        return True
    return False


def main() -> None:
    parser = argparse.ArgumentParser(description="Проверочная выборка фото судов с Wikimedia Commons")
    parser.add_argument("--out", type=Path, default=ML_DIR / "data" / "commons")
    parser.add_argument("--per-class", type=int, default=100, help="фото на каждый тип судна")
    parser.add_argument("--ocr-general", type=int, default=450, help="обычных фото с IMO в названии")
    parser.add_argument("--min-year", type=int, default=1960, help="суда не старше этого года постройки")
    parser.add_argument("--width", type=int, default=1280, help="ширина скачиваемой копии, px")
    parser.add_argument("--min-width", type=int, default=600, help="пропускать фото уже этой ширины")
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--delay", type=float, default=1.0, help="пауза между запросами, с")
    parser.add_argument("--dry-run", action="store_true", help="только собрать список, ничего не скачивать")
    args = parser.parse_args()

    api = Commons(args.delay)
    rng = random.Random(args.seed)
    used: set[str] = set()
    rows: list[dict] = []

    print("Ищу суда по типам…")
    ships_by_class = {label: find_ships(api, seeds, args.min_year) for label, seeds in SEEDS.items()}
    ambiguous = {s for a in ships_by_class for b in ships_by_class if a < b
                 for s in ships_by_class[a] & ships_by_class[b]}
    for label, ships in ships_by_class.items():
        rows += pick_type_photos(api, label, sorted(ships - ambiguous), args.per_class, used, rng)

    print("Ищу фото с известным номером IMO…")
    rows += pick_lettering(api, used)
    rows += pick_general(api, args.ocr_general, used, rng)

    print("Запрашиваю ссылки и лицензии…")
    infos = api.image_info([r["title"] for r in rows], args.width)
    manifest = []
    for row in rows:
        info = infos.get(row["title"])
        if not info or info.get("mime") not in ("image/jpeg", "image/png") or info.get("width", 0) < args.min_width:
            continue
        meta = info.get("extmetadata", {})
        manifest.append({
            "set": row["set"], "label": row["label"], "imo": row.get("imo", ""),
            "file": file_name(row, info), "title": row["title"], "page_url": info["descriptionurl"],
            "author": plain(meta.get("Artist", {}).get("value")),
            "license": plain(meta.get("LicenseShortName", {}).get("value")),
            "license_url": plain(meta.get("LicenseUrl", {}).get("value")),
            "width": info.get("thumbwidth") or info.get("width"), "height": info.get("thumbheight") or info.get("height"),
            "_url": info.get("thumburl") or info["url"],
        })

    args.out.mkdir(parents=True, exist_ok=True)
    if not args.dry_run:
        session = requests.Session()
        session.headers["User-Agent"] = USER_AGENT
        for label in SEEDS:
            (args.out / "classify" / label).mkdir(parents=True, exist_ok=True)
        done = []
        for i, row in enumerate(manifest, 1):
            target = args.out / row["file"]
            if target.exists() or download(session, row["_url"], target, args.delay / 2):
                done.append(row)
            if i % 50 == 0:
                print(f"  скачано {len(done)} из {i}")
        manifest = done

    name = "manifest_dry_run.csv" if args.dry_run else "manifest.csv"
    with (args.out / name).open("w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=MANIFEST_FIELDS, extrasaction="ignore")
        writer.writeheader()
        writer.writerows(manifest)

    counts: dict[str, int] = {}
    for row in manifest:
        key = row["label"] or row["set"]
        counts[key] = counts.get(key, 0) + 1
    print(f"\nИтого {len(manifest)} фото, запросов к API: {api.requests_made}")
    for key, value in counts.items():
        print(f"  {key:<14} {value}")
    print(f"Список: {args.out / name}")


if __name__ == "__main__":
    main()
