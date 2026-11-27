import io
from pathlib import Path

import pytest
from fastapi.testclient import TestClient
from PIL import Image

from service.main import ML_DIR, MAX_BYTES, app

CLASSES = ["CARGO", "CARRIER", "CRUISE", "MILITARY", "TANKER"]
TEST_DIR = ML_DIR / "data" / "ships" / "test"


@pytest.fixture(scope="module")
def client():
    with TestClient(app) as c:
        yield c


def jpeg_bytes(color=(40, 90, 160), size=(320, 200)) -> bytes:
    buffer = io.BytesIO()
    Image.new("RGB", size, color).save(buffer, format="JPEG")
    return buffer.getvalue()


def test_health(client):
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["classes"] == CLASSES


def test_predict_returns_ranked_classes(client):
    response = client.post("/predict", files={"file": ("ship.jpg", jpeg_bytes(), "image/jpeg")})
    assert response.status_code == 200
    body = response.json()
    assert body["code"] in CLASSES
    assert [s["code"] for s in body["top"]][0] == body["code"]
    assert sorted(s["code"] for s in body["top"]) == CLASSES
    confidences = [s["confidence"] for s in body["top"]]
    assert confidences == sorted(confidences, reverse=True)
    assert sum(confidences) == pytest.approx(1.0, abs=0.01)


def test_png_with_alpha_is_accepted(client):
    buffer = io.BytesIO()
    Image.new("RGBA", (64, 64), (0, 0, 0, 0)).save(buffer, format="PNG")
    response = client.post("/predict", files={"file": ("ship.png", buffer.getvalue(), "image/png")})
    assert response.status_code == 200


def test_not_an_image_is_rejected(client):
    response = client.post("/predict", files={"file": ("notes.txt", b"hello", "text/plain")})
    assert response.status_code == 415


def test_too_large_file_is_rejected(client):
    response = client.post("/predict", files={"file": ("big.jpg", b"0" * (MAX_BYTES + 1), "image/jpeg")})
    assert response.status_code == 413


def test_missing_file_is_rejected(client):
    assert client.post("/predict").status_code == 422


@pytest.mark.skipif(not TEST_DIR.exists(), reason="нет data/ships, запустите prepare_data.py")
@pytest.mark.parametrize("label", CLASSES)
def test_real_photos_from_test_split(client, label):
    photos = sorted((TEST_DIR / label).glob("*.jpg"))[:5]
    hits = 0
    for photo in photos:
        response = client.post("/predict", files={"file": (photo.name, photo.read_bytes(), "image/jpeg")})
        assert response.status_code == 200
        hits += response.json()["code"] == label
    assert hits >= 3
