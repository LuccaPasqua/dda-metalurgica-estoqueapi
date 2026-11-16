package br.org.sesisenai.estoqueapi.util;

import java.util.Locale;

public final class EmailUtils {

    private EmailUtils() {
    }

    // E-mail é o login do sistema: "Joao@DDA.com " e "joao@dda.com" precisam ser o mesmo usuário.
    public static String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
