package dev.kaike.territorio.simulacao;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** O que uma vistoria fez com uma pendência: abriu, manteve ou resolveu. Compõe o histórico. */
@Entity
@Table(name = "vistoria_pendencia")
public class MudancaDePendencia {

    public enum Acao { ABERTA, MANTIDA, RESOLVIDA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long vistoriaId;
    private Long pendenciaId;
    @Enumerated(EnumType.STRING)
    private Acao acao;
    private String nota;

    protected MudancaDePendencia() {
    }

    public MudancaDePendencia(Long vistoriaId, Long pendenciaId, Acao acao, String nota) {
        this.vistoriaId = vistoriaId;
        this.pendenciaId = pendenciaId;
        this.acao = acao;
        this.nota = nota;
    }

    public Long getId() { return id; }
    public Long getVistoriaId() { return vistoriaId; }
    public Long getPendenciaId() { return pendenciaId; }
    public Acao getAcao() { return acao; }
    public String getNota() { return nota; }
}
