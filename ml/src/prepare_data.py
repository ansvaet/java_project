import argparse
import csv
import random
import shutil
import sys
from collections import Counter, defaultdict
from pathlib import Path

CLASSES = {
    "1": "CARGO",
    "2": "MILITARY",
    "3": "CARRIER",
    "4": "CRUISE",
    "5": "TANKER",
}
SPLITS = (("train", 0.70), ("val", 0.15), ("test", 0.15))


def find_labels(raw_dir: Path) -> tuple[Path, Path]:
    csv_path = next(raw_dir.rglob("train.csv"), None)
    if csv_path is None:
        sys.exit(f"Не найден train.csv внутри {raw_dir}")
    images_dir = csv_path.parent / "images"
    if not images_dir.is_dir():
        sys.exit(f"Рядом с {csv_path} нет папки images")
    return csv_path, images_dir


def read_labels(csv_path: Path) -> dict[str, list[str]]:
    by_class: dict[str, list[str]] = defaultdict(list)
    with csv_path.open(newline="", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        if reader.fieldnames != ["image", "category"]:
            sys.exit(f"Ожидались колонки image,category, а в файле: {reader.fieldnames}")
        for row in reader:
            label = CLASSES.get(row["category"].strip())
            if label is None:
                sys.exit(f"Неизвестная категория {row['category']!r} у {row['image']}")
            by_class[label].append(row["image"].strip())
    return by_class


def split(files: list[str], rng: random.Random) -> dict[str, list[str]]:
    files = sorted(files)
    rng.shuffle(files)
    result: dict[str, list[str]] = {}
    start = 0
    for i, (name, share) in enumerate(SPLITS):
        end = len(files) if i == len(SPLITS) - 1 else start + round(len(files) * share)
        result[name] = files[start:end]
        start = end
    return result


def main() -> None:
    parser = argparse.ArgumentParser(description="Раскладывает датасет судов по папкам классов")
    parser.add_argument("raw_dir", type=Path, help="папка с распакованным архивом Kaggle")
    parser.add_argument("out_dir", type=Path, help="куда сложить train/val/test")
    parser.add_argument("--seed", type=int, default=42)
    args = parser.parse_args()

    csv_path, images_dir = find_labels(args.raw_dir)
    by_class = read_labels(csv_path)

    if args.out_dir.exists():
        shutil.rmtree(args.out_dir)

    rng = random.Random(args.seed)
    counts: Counter[tuple[str, str]] = Counter()
    missing = 0
    for label, files in sorted(by_class.items()):
        for split_name, names in split(files, rng).items():
            target = args.out_dir / split_name / label
            target.mkdir(parents=True, exist_ok=True)
            for name in names:
                source = images_dir / name
                if not source.exists():
                    missing += 1
                    continue
                shutil.copy2(source, target / name)
                counts[(split_name, label)] += 1

    print(f"{'класс':<10}" + "".join(f"{s:>8}" for s, _ in SPLITS))
    for label in sorted(by_class):
        print(f"{label:<10}" + "".join(f"{counts[(s, label)]:>8}" for s, _ in SPLITS))
    print(f"{'всего':<10}" + "".join(f"{sum(v for (s, _), v in counts.items() if s == name):>8}"
                                     for name, _ in SPLITS))
    if missing:
        print(f"Внимание: {missing} файлов из train.csv не найдено в {images_dir}")


if __name__ == "__main__":
    main()
