package dev.kaike.territorio.simulacao;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Etapa ou trecho de um projeto acompanhada na simulação; cada medição pertence a uma etapa. */
@Entity
@Table(name = "etapa")
public class Etapa {

    @Id
    private String id;
    private String projetoId;
    private Long localId;
    private int ordem;
    private String nome;
    private int avancoPrevisto;

    protected Etapa() {
    }

    public String getId() { return id; }
    public String getProjetoId() { return projetoId; }
    public Long getLocalId() { return localId; }
    public int getOrdem() { return ordem; }
    public String getNome() { return nome; }
    public int getAvancoPrevisto() { return avancoPrevisto; }
}
