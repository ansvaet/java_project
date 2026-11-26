import argparse
import shutil
from pathlib import Path

from ultralytics import YOLO

ML_DIR = Path(__file__).resolve().parent.parent


def main() -> None:
    parser = argparse.ArgumentParser(description="Дообучение YOLO-классификатора типов судов")
    parser.add_argument("--data", type=Path, default=ML_DIR / "data" / "ships")
    parser.add_argument("--model", default="yolo11n-cls.pt", help="предобученные веса или .yaml для обучения с нуля")
    parser.add_argument("--epochs", type=int, default=20)
    parser.add_argument("--imgsz", type=int, default=224)
    parser.add_argument("--batch", type=int, default=32)
    parser.add_argument("--workers", type=int, default=4)
    parser.add_argument("--fraction", type=float, default=1.0, help="доля train для пробного запуска")
    parser.add_argument("--project", type=Path, default=ML_DIR / "runs")
    parser.add_argument("--name", default="ships")
    parser.add_argument("--out", type=Path, default=ML_DIR / "models" / "ship_cls.pt")
    parser.add_argument("--plots", action=argparse.BooleanOptionalAction, default=True)
    args = parser.parse_args()

    model = YOLO(args.model)
    model.train(
        data=str(args.data),
        epochs=args.epochs,
        imgsz=args.imgsz,
        batch=args.batch,
        workers=args.workers,
        fraction=args.fraction,
        device="cpu",
        patience=5,
        seed=42,
        deterministic=True,
        project=str(args.project),
        name=args.name,
        exist_ok=True,
        plots=args.plots,
    )

    best = Path(model.trainer.best)
    args.out.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(best, args.out)
    print(f"Лучшие веса: {best}")
    print(f"Скопированы в: {args.out}")


if __name__ == "__main__":
    main()
