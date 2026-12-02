package dev.kaike.territorio.projeto;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

/**
 * Fotografia documental de um projeto. Quando a reutilização não está confirmada pela fonte,
 * {@code arquivo} é nulo e a interface oferece "Ver fotografia na fonte".
 */
@Entity
@Table(name = "foto_documental")
public class FotoDocumental {

    public enum Papel { PRINCIPAL, ANTES, DEPOIS }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String projetoId;
    @Enumerated(EnumType.STRING)
    private Papel papel;
    private int ordem;
    private String arquivo;
    private Integer largura;
    private Integer altura;
    private boolean reutilizacaoConfirmada;
    private boolean permiteRecorte;
    private String baseReutilizacao;
    private String textoAlternativo;
    private String legenda;
    private String credito;
    private LocalDate dataRegistro;
    private String fonteNome;
    private String fonteUrl;

    protected FotoDocumental() {
    }

    public Long getId() { return id; }
    public String getProjetoId() { return projetoId; }
    public Papel getPapel() { return papel; }
    public int getOrdem() { return ordem; }
    public String getArquivo() { return arquivo; }
    public Integer getLargura() { return largura; }
    public Integer getAltura() { return altura; }
    public boolean isReutilizacaoConfirmada() { return reutilizacaoConfirmada; }
    public boolean isPermiteRecorte() { return permiteRecorte; }
    public String getBaseReutilizacao() { return baseReutilizacao; }
    public String getTextoAlternativo() { return textoAlternativo; }
    public String getLegenda() { return legenda; }
    public String getCredito() { return credito; }
    public LocalDate getDataRegistro() { return dataRegistro; }
    public String getFonteNome() { return fonteNome; }
    public String getFonteUrl() { return fonteUrl; }
}
