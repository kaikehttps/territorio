package dev.kaike.territorio.simulacao;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

/** Item a conferir na próxima visita. Fica aberto até uma vistoria marcá-lo como resolvido. */
@Entity
@Table(name = "pendencia")
public class Pendencia {

    public enum Situacao { ABERTA, RESOLVIDA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String projetoId;
    private Long localId;
    private String titulo;
    private String descricao;
    @Enumerated(EnumType.STRING)
    private Situacao situacao;
    private boolean inicial;
    private LocalDate abertaEm;
    private Long abertaNaVistoriaId;
    private Long resolvidaNaVistoriaId;
    private String resolucao;

    protected Pendencia() {
    }

    /** Pendência aberta durante uma vistoria do visitante. */
    public Pendencia(String projetoId, Long localId, String titulo, String descricao, LocalDate abertaEm, Long abertaNaVistoriaId) {
        this.projetoId = projetoId;
        this.localId = localId;
        this.titulo = titulo;
        this.descricao = descricao;
        this.situacao = Situacao.ABERTA;
        this.inicial = false;
        this.abertaEm = abertaEm;
        this.abertaNaVistoriaId = abertaNaVistoriaId;
    }

    public void resolver(Long vistoriaId, String nota) {
        this.situacao = Situacao.RESOLVIDA;
        this.resolvidaNaVistoriaId = vistoriaId;
        this.resolucao = nota;
    }

    /** Usado ao restaurar a demonstração: a pendência do cenário volta a ficar aberta. */
    public void reabrir() {
        this.situacao = Situacao.ABERTA;
        this.resolvidaNaVistoriaId = null;
        this.resolucao = null;
    }

    public boolean estaAberta() { return situacao == Situacao.ABERTA; }

    public Long getId() { return id; }
    public String getProjetoId() { return projetoId; }
    public Long getLocalId() { return localId; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public Situacao getSituacao() { return situacao; }
    public boolean isInicial() { return inicial; }
    public LocalDate getAbertaEm() { return abertaEm; }
    public Long getAbertaNaVistoriaId() { return abertaNaVistoriaId; }
    public Long getResolvidaNaVistoriaId() { return resolvidaNaVistoriaId; }
    public String getResolucao() { return resolucao; }
}
