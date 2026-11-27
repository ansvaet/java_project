import io
import os
import threading
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI, File, HTTPException, UploadFile
from PIL import Image, UnidentifiedImageError
from pydantic import BaseModel
from ultralytics import YOLO

ML_DIR = Path(__file__).resolve().parent.parent
MODEL_PATH = Path(os.environ.get("MODEL_PATH", ML_DIR / "models" / "ship_cls.pt"))
MAX_BYTES = 10 * 1024 * 1024
IMGSZ = 224


class ClassScore(BaseModel):
    code: str
    confidence: float


class PredictResponse(BaseModel):
    code: str
    confidence: float
    top: list[ClassScore]


class HealthResponse(BaseModel):
    status: str
    model: str
    classes: list[str]


class ModelHolder:
    def __init__(self, path: Path) -> None:
        self.model = YOLO(str(path))
        self.lock = threading.Lock()
        self.classes = [self.model.names[i] for i in sorted(self.model.names)]

    def predict(self, image: Image.Image) -> list[ClassScore]:
        with self.lock:
            result = self.model.predict(image, imgsz=IMGSZ, device="cpu", verbose=False)[0]
        scores = result.probs.data.tolist()
        ranked = sorted(zip(self.classes, scores), key=lambda pair: pair[1], reverse=True)
        return [ClassScore(code=code, confidence=round(score, 4)) for code, score in ranked]


holder: ModelHolder | None = None


@asynccontextmanager
async def lifespan(app: FastAPI):
    global holder
    holder = ModelHolder(MODEL_PATH)
    yield
    holder = None


app = FastAPI(title="Vessel ML service", version="1.0", lifespan=lifespan)


@app.get("/health", response_model=HealthResponse)
def health() -> HealthResponse:
    return HealthResponse(status="ok", model=MODEL_PATH.name, classes=holder.classes)


@app.post("/predict", response_model=PredictResponse)
def predict(file: UploadFile = File(...)) -> PredictResponse:
    data = file.file.read(MAX_BYTES + 1)
    if len(data) > MAX_BYTES:
        raise HTTPException(status_code=413, detail="Файл больше 10 МБ")
    try:
        image = Image.open(io.BytesIO(data))
        image = image.convert("RGB")
    except (UnidentifiedImageError, OSError):
        raise HTTPException(status_code=415, detail="Это не картинка или формат не поддерживается")

    top = holder.predict(image)
    return PredictResponse(code=top[0].code, confidence=top[0].confidence, top=top)
