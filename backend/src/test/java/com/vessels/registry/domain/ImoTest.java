package com.vessels.registry.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ImoTest {

    @ParameterizedTest
    @ValueSource(strings = {"9074729", "9176187", "8814275"})
    void acceptsCorrectCheckDigit(String imo) {
        assertTrue(Imo.isValid(imo));
    }

    @ParameterizedTest
    @ValueSource(strings = {"9074728", "9176180", "8814270"})
    void rejectsWrongCheckDigit(String imo) {
        assertFalse(Imo.isValid(imo));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"907472", "90747290", "IMO9074729", "90a4729"})
    void rejectsWrongFormat(String imo) {
        assertFalse(Imo.isValid(imo));
    }
}
