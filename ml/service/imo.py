import re
import threading
from dataclasses import dataclass
from pathlib import Path

import numpy as np
from PIL import Image

LOOKALIKES = str.maketrans({
    "O": "0", "o": "0", "D": "0", "Q": "0",
    "I": "1", "l": "1", "i": "1", "|": "1", "!": "1",
    "Z": "2", "z": "2",
    "S": "5", "s": "5",
    "G": "6", "b": "6",
    "T": "7",
    "B": "8",
    "g": "9", "q": "9",
})
DIGITISH = "0-9OoDQIli|!ZzSsGbTBgq"
WITH_PREFIX = re.compile(rf"[I1l|]\s*M\s*[O0]\W{{0,3}}((?:[{DIGITISH}]\s?){{7}})")
BARE = re.compile(rf"(?<![0-9A-Za-z])([{DIGITISH}]{{7}})(?![0-9A-Za-z])")


@dataclass(frozen=True)
class ImoCandidate:
    imo: str
    confidence: float
    with_prefix: bool
    source: str


def is_valid_imo(imo: str) -> bool:
    if not re.fullmatch(r"\d{7}", imo):
        return False
    total = sum(int(d) * w for d, w in zip(imo[:6], range(7, 1, -1)))
    return total % 10 == int(imo[6])


def normalize(raw: str) -> str:
    return raw.replace(" ", "").translate(LOOKALIKES)


def find_imos(lines: list[tuple[str, float]]) -> list[ImoCandidate]:
    found: dict[str, ImoCandidate] = {}

    def add(raw: str, confidence: float, with_prefix: bool, source: str) -> None:
        imo = normalize(raw)
        if not is_valid_imo(imo):
            return
        if not with_prefix and sum(c.isdigit() for c in raw) < 5:
            return
        candidate = ImoCandidate(imo, round(confidence, 4), with_prefix, source)
        current = found.get(imo)
        if current is None or (candidate.with_prefix, candidate.confidence) > (current.with_prefix, current.confidence):
            found[imo] = candidate

    for text, confidence in lines:
        for match in WITH_PREFIX.finditer(text):
            add(match.group(1), confidence, True, text)
        for match in BARE.finditer(text):
            add(match.group(1), confidence, False, text)

    for (first, c1), (second, c2) in zip(lines, lines[1:]):
        if re.fullmatch(r"\W*[I1l|]\s*M\s*[O0]\W*", first):
            for match in BARE.finditer(second):
                add(match.group(1), min(c1, c2), True, f"{first} {second}")

    return sorted(found.values(), key=lambda c: (c.with_prefix, c.confidence), reverse=True)


class ImoReader:
    def __init__(self, model_dir: Path) -> None:
        self.model_dir = model_dir
        self._reader = None
        self._lock = threading.Lock()

    def _get_reader(self):
        if self._reader is None:
            import easyocr

            self.model_dir.mkdir(parents=True, exist_ok=True)
            self._reader = easyocr.Reader(
                ["en"],
                gpu=False,
                model_storage_directory=str(self.model_dir),
                user_network_directory=str(self.model_dir),
                verbose=False,
            )
        return self._reader

    def read_lines(self, image: Image.Image) -> list[tuple[str, float]]:
        with self._lock:
            reader = self._get_reader()
            results = reader.readtext(np.array(image), detail=1, paragraph=False)
        return [(text, float(confidence)) for _, text, confidence in results]
