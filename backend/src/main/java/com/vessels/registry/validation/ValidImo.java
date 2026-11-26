package com.vessels.registry.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ImoValidator.class)
public @interface ValidImo {

    String message() default "Неверная контрольная цифра IMO";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
