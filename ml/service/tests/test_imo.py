import pytest

from service.imo import find_imos, is_valid_imo, normalize


@pytest.mark.parametrize("imo", ["9074729", "9176187", "8814275"])
def test_valid_check_digit(imo):
    assert is_valid_imo(imo)


@pytest.mark.parametrize("imo", ["9074728", "907472", "90747290", "abcdefg"])
def test_invalid_imo(imo):
    assert not is_valid_imo(imo)


def test_normalize_fixes_lookalike_letters():
    assert normalize("9O7 4729") == "9074729"
    assert normalize("BBl4275") == "8814275"


def test_prefixed_number():
    result = find_imos([("IMO 9074729", 0.9)])
    assert [c.imo for c in result] == ["9074729"]
    assert result[0].with_prefix


def test_ocr_confusions_inside_number():
    assert [c.imo for c in find_imos([("IMO 9O7472g", 0.8)])] == ["9074729"]
    assert [c.imo for c in find_imos([("1M0.9074729", 0.8)])] == ["9074729"]


def test_prefix_and_number_in_separate_boxes():
    result = find_imos([("IMO", 0.95), ("9074729", 0.7)])
    assert result[0].imo == "9074729"
    assert result[0].with_prefix


def test_wrong_check_digit_is_ignored():
    assert find_imos([("IMO 9074728", 0.99)]) == []


def test_bare_number_needs_mostly_real_digits():
    assert [c.imo for c in find_imos([("call 9074729 now", 0.9)])] == ["9074729"]
    assert find_imos([("SOBOlOG", 0.9)]) == []


def test_prefixed_candidate_ranked_first():
    result = find_imos([("9176187", 0.99), ("IMO 9074729", 0.6)])
    assert [c.imo for c in result] == ["9074729", "9176187"]


def test_words_and_longer_numbers_are_not_imo():
    assert find_imos([("PANAMA", 0.9), ("19074729", 0.9), ("9074729A", 0.9)]) == []
