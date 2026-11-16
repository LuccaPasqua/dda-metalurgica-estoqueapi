package br.org.sesisenai.estoqueapi.validation;

import br.org.sesisenai.estoqueapi.util.CnpjUtils;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CnpjConstraintValidator implements ConstraintValidator<ValidCnpj, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        return CnpjUtils.isValid(value);
    }
}
