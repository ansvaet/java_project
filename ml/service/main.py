import io
import os
import threading
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI, File, HTTPException, UploadFile
from PIL import Image, UnidentifiedImageError
from pydantic import BaseModel
from ultralytics import YOLO

from service.imo import ImoReader, find_imos

ML_DIR = Path(__file__).resolve().parent.parent
MODEL_PATH = Path(os.environ.get("MODEL_PATH", ML_DIR / "models" / "ship_cls.pt"))
OCR_DIR = Path(os.environ.get("OCR_MODEL_DIR", ML_DIR / "models" / "easyocr"))
MAX_BYTES = 10 * 1024 * 1024
IMGSZ = 224


class ClassScore(BaseModel):
    code: str
    confidence: float


class PredictResponse(BaseModel):
    code: str
    confidence: float
    top: list[ClassScore]


class ImoCandidateResponse(BaseModel):
    imo: str
    confidence: float
    with_prefix: bool
    source: str


class OcrLine(BaseModel):
    text: str
    confidence: float


class ImoResponse(BaseModel):
    imo: str | None
    candidates: list[ImoCandidateResponse]
    lines: list[OcrLine]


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
imo_reader: ImoReader | None = None


@asynccontextmanager
async def lifespan(app: FastAPI):
    global holder, imo_reader
    holder = ModelHolder(MODEL_PATH)
    imo_reader = ImoReader(OCR_DIR)
    yield
    holder = None
    imo_reader = None


app = FastAPI(title="Vessel ML service", version="1.0", lifespan=lifespan)


@app.get("/health", response_model=HealthResponse)
def health() -> HealthResponse:
    return HealthResponse(status="ok", model=MODEL_PATH.name, classes=holder.classes)


def read_image(file: UploadFile) -> Image.Image:
    data = file.file.read(MAX_BYTES + 1)
    if len(data) > MAX_BYTES:
        raise HTTPException(status_code=413, detail="Файл больше 10 МБ")
    try:
        image = Image.open(io.BytesIO(data))
        return image.convert("RGB")
    except (UnidentifiedImageError, OSError):
        raise HTTPException(status_code=415, detail="Это не картинка или формат не поддерживается")


@app.post("/predict", response_model=PredictResponse)
def predict(file: UploadFile = File(...)) -> PredictResponse:
    top = holder.predict(read_image(file))
    return PredictResponse(code=top[0].code, confidence=top[0].confidence, top=top)


@app.post("/imo", response_model=ImoResponse)
def recognize_imo(file: UploadFile = File(...)) -> ImoResponse:
    lines = imo_reader.read_lines(read_image(file))
    candidates = find_imos(lines)
    return ImoResponse(
        imo=candidates[0].imo if candidates else None,
        candidates=[ImoCandidateResponse(**vars(c)) for c in candidates],
        lines=[OcrLine(text=text, confidence=round(conf, 4)) for text, conf in lines],
    )
