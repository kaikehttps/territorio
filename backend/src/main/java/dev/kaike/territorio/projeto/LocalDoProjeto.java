package dev.kaike.territorio.projeto;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Local documentado de um projeto (estação, canteiro, trecho de via, reservatório...), com a fonte
 * geográfica da posição e o nível de precisão que essa fonte permite afirmar.
 */
@Entity
@Table(name = "projeto_local")
public class LocalDoProjeto {

    /** EXATA: o elemento mapeado é o próprio local. APROXIMADA: ponto representativo. MUNICIPAL: só o município. */
    public enum Precisao { EXATA, APROXIMADA, MUNICIPAL }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String projetoId;
    private int ordem;
    private String codigo;
    private String nome;
    private String descricao;
    private String tipo;
    @Enumerated(EnumType.STRING)
    private Precisao precisao;
    private String municipio;
    private String uf;
    private double latitude;
    private double longitude;
    private double zoom;
    private boolean principal;
    private String fonteNome;
    private String fonteUrl;

    protected LocalDoProjeto() {
    }

    public Long getId() { return id; }
    public String getProjetoId() { return projetoId; }
    public int getOrdem() { return ordem; }
    public String getCodigo() { return codigo; }
    public String getNome() { return nome; }
    public String getDescricao() { return descricao; }
    public String getTipo() { return tipo; }
    public Precisao getPrecisao() { return precisao; }
    public String getMunicipio() { return municipio; }
    public String getUf() { return uf; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public double getZoom() { return zoom; }
    public boolean isPrincipal() { return principal; }
    public String getFonteNome() { return fonteNome; }
    public String getFonteUrl() { return fonteUrl; }
}
