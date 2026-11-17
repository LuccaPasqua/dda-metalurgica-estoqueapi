package br.org.sesisenai.estoqueapi.exception;

// Mensagem única para e-mail inexistente, senha errada ou usuário desativado:
// assim a API não revela quais e-mails estão cadastrados.
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("E-mail ou senha inválidos.");
    }
}
