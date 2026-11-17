package br.org.sesisenai.estoqueapi.util;

import java.util.Locale;
import java.util.regex.Pattern;

public final class CnpjUtils {

    // 12 posições alfanuméricas + 2 dígitos verificadores numéricos.
    private static final Pattern FORMAT = Pattern.compile("^[0-9A-Z]{12}[0-9]{2}$");
    private static final int[] FIRST_DIGIT_WEIGHTS = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] SECOND_DIGIT_WEIGHTS = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private CnpjUtils() {
    }

    // Remove a máscara (. / -) e espaços e deixa as letras em maiúsculas,
    // para "12.345.678/0001-95" e "12345678000195" serem o mesmo documento.
    public static String normalize(String cnpj) {
        if (cnpj == null) {
            return null;
        }
        String normalized = cnpj.replaceAll("[\\s./-]", "").toUpperCase(Locale.ROOT);
        return normalized.isEmpty() ? null : normalized;
    }

    // Aceita o CNPJ numérico e o alfanumérico (novos CNPJs emitidos pela Receita desde julho/2026):
    // cada caractere vale (código ASCII - 48) e os dois dígitos verificadores seguem o módulo 11.
    public static boolean isValid(String cnpj) {
        String value = normalize(cnpj);
        if (value == null || !FORMAT.matcher(value).matches()) {
            return false;
        }
        if (value.chars().distinct().count() == 1) {
            return false; // 00000000000000, 11111111111111...
        }

        int firstDigit = checkDigit(value, FIRST_DIGIT_WEIGHTS);
        int secondDigit = checkDigit(value, SECOND_DIGIT_WEIGHTS);

        return value.charAt(12) - '0' == firstDigit && value.charAt(13) - '0' == secondDigit;
    }

    private static int checkDigit(String value, int[] weights) {
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            sum += (value.charAt(i) - '0') * weights[i];
        }
        int remainder = sum % 11;
        return remainder < 2 ? 0 : 11 - remainder;
    }
}
