import argparse
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
from ultralytics import YOLO

ML_DIR = Path(__file__).resolve().parent.parent
IMAGE_SUFFIXES = {".jpg", ".jpeg", ".png"}


def collect(split_dir: Path, classes: list[str]) -> list[tuple[Path, int]]:
    samples = []
    for index, name in enumerate(classes):
        for path in sorted((split_dir / name).iterdir()):
            if path.suffix.lower() in IMAGE_SUFFIXES:
                samples.append((path, index))
    return samples


def confusion(model: YOLO, samples: list[tuple[Path, int]], n: int, imgsz: int) -> list[list[int]]:
    matrix = [[0] * n for _ in range(n)]
    paths = [str(p) for p, _ in samples]
    results = model.predict(paths, imgsz=imgsz, device="cpu", stream=True, verbose=False)
    for (_, true), result in zip(samples, results):
        matrix[true][result.probs.top1] += 1
    return matrix


def per_class(matrix: list[list[int]]) -> list[tuple[float, float, float, int]]:
    n = len(matrix)
    rows = []
    for i in range(n):
        tp = matrix[i][i]
        predicted = sum(matrix[r][i] for r in range(n))
        actual = sum(matrix[i])
        precision = tp / predicted if predicted else 0.0
        recall = tp / actual if actual else 0.0
        f1 = 2 * precision * recall / (precision + recall) if precision + recall else 0.0
        rows.append((precision, recall, f1, actual))
    return rows


def save_plot(matrix: list[list[int]], classes: list[str], path: Path) -> None:
    fig, ax = plt.subplots(figsize=(6, 5))
    ax.imshow(matrix, cmap="Blues")
    ax.set_xticks(range(len(classes)), classes, rotation=45, ha="right")
    ax.set_yticks(range(len(classes)), classes)
    ax.set_xlabel("Предсказано")
    ax.set_ylabel("На самом деле")
    peak = max(max(row) for row in matrix) or 1
    for i, row in enumerate(matrix):
        for j, value in enumerate(row):
            ax.text(j, i, value, ha="center", va="center",
                    color="white" if value > peak / 2 else "black")
    ax.set_title("Матрица ошибок (test)")
    fig.tight_layout()
    fig.savefig(path, dpi=150)
    plt.close(fig)


def main() -> None:
    parser = argparse.ArgumentParser(description="Оценка классификатора на тестовой выборке")
    parser.add_argument("--weights", type=Path, default=ML_DIR / "models" / "ship_cls.pt")
    parser.add_argument("--data", type=Path, default=ML_DIR / "data" / "ships")
    parser.add_argument("--split", default="test")
    parser.add_argument("--imgsz", type=int, default=224)
    parser.add_argument("--out", type=Path, default=ML_DIR / "results")
    args = parser.parse_args()

    model = YOLO(str(args.weights))
    classes = [model.names[i] for i in sorted(model.names)]
    samples = collect(args.data / args.split, classes)
    matrix = confusion(model, samples, len(classes), args.imgsz)
    rows = per_class(matrix)

    total = sum(sum(r) for r in matrix)
    accuracy = sum(matrix[i][i] for i in range(len(classes))) / total
    macro_f1 = sum(r[2] for r in rows) / len(rows)

    lines = [
        f"# Результаты на выборке `{args.split}`",
        "",
        f"Картинок: {total}. Accuracy: **{accuracy:.3f}**. Macro F1: **{macro_f1:.3f}**.",
        "",
        "| Класс | Precision | Recall | F1 | Картинок |",
        "|---|---|---|---|---|",
    ]
    for name, (precision, recall, f1, support) in zip(classes, rows):
        lines.append(f"| {name} | {precision:.3f} | {recall:.3f} | {f1:.3f} | {support} |")
    lines += ["", "![Матрица ошибок](confusion_matrix.png)", ""]

    args.out.mkdir(parents=True, exist_ok=True)
    (args.out / "metrics.md").write_text("\n".join(lines), encoding="utf-8")
    save_plot(matrix, classes, args.out / "confusion_matrix.png")
    print("\n".join(lines[:-2]))
    print(f"Сохранено в {args.out}")


if __name__ == "__main__":
    main()
