# ML: определение типа судна по фото

Классификатор дообучается из предобученной модели YOLO11n-cls (Ultralytics)
на датасете «Game of Deep Learning: Ship datasets».
Классы совпадают с кодами `vessel_types` в базе: CARGO, MILITARY, CARRIER, CRUISE, TANKER.

## Окружение

Нужен Python 3.12. Команды выполняются из папки `ml/`.

```powershell
py -3.12 -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

## Данные

1. Скачать датасет с Kaggle:
   https://www.kaggle.com/datasets/arpitjain007/game-of-deep-learning-ship-datasets
2. Распаковать архив в `ml/data/raw/`.
3. Разложить картинки по папкам классов и разбить на train/val/test (70/15/15):

```powershell
python src/prepare_data.py data/raw data/ships
```

Папка `data/` в Git не попадает.
