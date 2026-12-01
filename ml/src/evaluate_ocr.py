import argparse
import csv
import sys
import time
from pathlib import Path

from PIL import Image

ML_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ML_DIR))

from service.imo import ImoReader, find_imos, normalize  # noqa: E402

SET_NAMES = {
    "ocr_lettering": "Крупные надписи на борту",
    "ocr_general": "Обычные фото судов",
}


def evaluate(reader: ImoReader, rows: list[dict], root: Path, max_side: int) -> list[dict]:
    results = []
    for i, row in enumerate(rows, 1):
        image = Image.open(root / row["file"]).convert("RGB")
        image.thumbnail((max_side, max_side))
        start = time.perf_counter()
        lines = reader.read_lines(image)
        seconds = time.perf_counter() - start
        candidates = find_imos(lines)
        best = candidates[0].imo if candidates else ""
        digits = normalize(" ".join(text for text, _ in lines).replace(" ", ""))
        results.append({
            **row,
            "predicted": best,
            "candidates": " ".join(c.imo for c in candidates),
            "correct": best == row["imo"],
            "found": row["imo"] in {c.imo for c in candidates},
            "digits_in_text": row["imo"] in digits,
            "seconds": round(seconds, 2),
            "text": " | ".join(text for text, _ in lines)[:300],
        })
        if i % 25 == 0:
            print(f"  {i}/{len(rows)}")
    return results


def summary(results: list[dict]) -> dict:
    n = len(results)
    correct = sum(r["correct"] for r in results)
    wrong = sum(bool(r["predicted"]) and not r["correct"] for r in results)
    return {
        "n": n,
        "correct": correct,
        "found": sum(r["found"] for r in results),
        "wrong": wrong,
        "nothing": sum(not r["predicted"] for r in results),
        "digits_in_text": sum(r["digits_in_text"] for r in results),
        "seconds": sum(r["seconds"] for r in results) / n if n else 0.0,
    }


def pct(part: int, whole: int) -> str:
    return f"{part} ({part / whole:.0%})" if whole else "—"


def main() -> None:
    parser = argparse.ArgumentParser(description="Точность распознавания номера IMO на фото с известным номером")
    parser.add_argument("--data", type=Path, default=ML_DIR / "data" / "commons")
    parser.add_argument("--out", type=Path, default=ML_DIR / "results" / "ocr")
    parser.add_argument("--max-side", type=int, default=1280, help="уменьшать фото до этой стороны, px")
    parser.add_argument("--limit", type=int, default=0, help="не больше N фото из каждого набора (0 — все)")
    args = parser.parse_args()

    with (args.data / "manifest.csv").open(encoding="utf-8") as f:
        rows = [r for r in csv.DictReader(f) if r["set"] in SET_NAMES and r["imo"]]

    reader = ImoReader(ML_DIR / "models" / "easyocr")
    reader.read_lines(Image.new("RGB", (64, 64), "white"))
    all_results = []
    lines = ["# Распознавание номера IMO", "",
             "Фото с Wikimedia Commons, номер судна известен из названия файла или категории.", "",
             "| Набор | Фото | Верный номер | Номер среди кандидатов | Чужой номер | Ничего не найдено "
             "| Цифры есть в тексте OCR | Время, с |",
             "|---|---|---|---|---|---|---|---|"]
    for set_name, title in SET_NAMES.items():
        subset = [r for r in rows if r["set"] == set_name]
        if args.limit:
            subset = subset[:args.limit]
        if not subset:
            continue
        print(f"{title}: {len(subset)} фото")
        results = evaluate(reader, subset, args.data, args.max_side)
        all_results += results
        s = summary(results)
        lines.append(f"| {title} | {s['n']} | {pct(s['correct'], s['n'])} | {pct(s['found'], s['n'])} "
                     f"| {pct(s['wrong'], s['n'])} | {pct(s['nothing'], s['n'])} "
                     f"| {pct(s['digits_in_text'], s['n'])} | {s['seconds']:.1f} |")

    lines += ["", "**Верный номер** — лучший кандидат совпал с настоящим IMO. "
              "**Чужой номер** — найден номер с верной контрольной цифрой, но не тот. "
              "**Цифры есть в тексте OCR** — семь цифр номера встречаются в распознанном тексте подряд, "
              "даже если поиск их не выбрал.", "", "## Примеры ошибок", "",
              "| Фото | Настоящий | Найден | Текст OCR |", "|---|---|---|---|"]
    mistakes = [r for r in all_results if not r["correct"] and r["text"]][:15]
    for r in mistakes:
        lines.append(f"| [{r['title'].removeprefix('File:')}]({r['page_url']}) | {r['imo']} "
                     f"| {r['predicted'] or '—'} | {r['text'].replace('|', '/')} |")
    lines.append("")

    args.out.mkdir(parents=True, exist_ok=True)
    (args.out / "metrics.md").write_text("\n".join(lines), encoding="utf-8")
    fields = ["set", "imo", "predicted", "candidates", "correct", "found", "digits_in_text", "seconds", "title",
              "page_url", "author", "license", "text"]
    with (args.out / "details.csv").open("w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=fields, extrasaction="ignore")
        writer.writeheader()
        writer.writerows(all_results)
    print("\n".join(lines[:8 + len(SET_NAMES)]))
    print(f"Сохранено в {args.out}")


if __name__ == "__main__":
    main()
