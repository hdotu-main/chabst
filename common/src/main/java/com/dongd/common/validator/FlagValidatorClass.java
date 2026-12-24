package com.dongd.common.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class FlagValidatorClass implements ConstraintValidator<FlagValidator, Object> {

    private String[] value;

    @Override
    public boolean isValid(Object num, ConstraintValidatorContext constraintValidatorContext) {
        if (num == null)
            return true;

        for (String s : value) {
            if (num.toString().equals(s))
                return true;
        }

        return false;
    }

    @Override
    public void initialize(FlagValidator flagValidator) {
        value = flagValidator.value();
    }
}
