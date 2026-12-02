package dev.kaike.territorio.simulacao;

import jakarta.persistence.Basic;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Foto registrada durante uma vistoria simulada. */
@Entity
@Table(name = "foto_vistoria")
public class FotoDaVistoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long vistoriaId;
    private int ordem;
    private String nome;
    private String tipo;
    private int tamanho;
    @Basic(fetch = FetchType.LAZY)
    private byte[] conteudo;
    private Instant criadaEm;

    protected FotoDaVistoria() {
    }

    public FotoDaVistoria(Long vistoriaId, int ordem, String nome, String tipo, byte[] conteudo, Instant criadaEm) {
        this.vistoriaId = vistoriaId;
        this.ordem = ordem;
        this.nome = nome;
        this.tipo = tipo;
        this.tamanho = conteudo.length;
        this.conteudo = conteudo;
        this.criadaEm = criadaEm;
    }

    public Long getId() { return id; }
    public Long getVistoriaId() { return vistoriaId; }
    public int getOrdem() { return ordem; }
    public String getNome() { return nome; }
    public String getTipo() { return tipo; }
    public int getTamanho() { return tamanho; }
    public byte[] getConteudo() { return conteudo; }
    public Instant getCriadaEm() { return criadaEm; }
}
