package com.vessels.registry.validation;

import com.vessels.registry.domain.Imo;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ImoValidator implements ConstraintValidator<ValidImo, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || !value.matches("\\d{7}")) {
            return true;
        }
        return Imo.isValid(value);
    }
}
