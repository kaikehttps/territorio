package dev.kaike.territorio.simulacao;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

/** Vistoria simulada: uma medição de etapa, num local (opcional), de um projeto. */
@Entity
@Table(name = "vistoria")
public class Vistoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String projetoId;
    private Long localId;
    private String etapaId;
    private LocalDate dataVistoria;
    private int avancoAnterior;
    private int avancoMedido;
    private int avancoPrevisto;
    private String observacao;
    private boolean inicial;
    private Instant registradaEm;

    protected Vistoria() {
    }

    public Vistoria(String projetoId, Long localId, Etapa etapa, LocalDate dataVistoria, int avancoAnterior,
                    int avancoMedido, String observacao, Instant registradaEm) {
        this.projetoId = projetoId;
        this.localId = localId;
        this.etapaId = etapa.getId();
        this.dataVistoria = dataVistoria;
        this.avancoAnterior = avancoAnterior;
        this.avancoMedido = avancoMedido;
        // O previsto da etapa é copiado: o histórico continua correto mesmo se o planejamento mudar depois.
        this.avancoPrevisto = etapa.getAvancoPrevisto();
        this.observacao = observacao;
        this.inicial = false;
        this.registradaEm = registradaEm;
    }

    public Long getId() { return id; }
    public String getProjetoId() { return projetoId; }
    public Long getLocalId() { return localId; }
    public String getEtapaId() { return etapaId; }
    public LocalDate getDataVistoria() { return dataVistoria; }
    public int getAvancoAnterior() { return avancoAnterior; }
    public int getAvancoMedido() { return avancoMedido; }
    public int getAvancoPrevisto() { return avancoPrevisto; }
    public String getObservacao() { return observacao; }
    public boolean isInicial() { return inicial; }
    public Instant getRegistradaEm() { return registradaEm; }
}
