package dev.kaike.territorio.web;

/** Pedido bem formado que viola uma regra do domínio (ex.: medição menor que a anterior). */
public class RegraDeNegocioException extends RuntimeException {

    public RegraDeNegocioException(String mensagem) {
        super(mensagem);
    }
}
