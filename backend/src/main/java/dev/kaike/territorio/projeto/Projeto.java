package dev.kaike.territorio.projeto;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

/** Projeto real do portfólio da Quanta, documentado a partir de fontes públicas. */
@Entity
@Table(name = "projeto")
public class Projeto {

    @Id
    private String id;
    private int ordem;
    private String nome;
    private String municipio;
    private String uf;
    private String areaAtuacao;
    private String contratante;
    private String atuacaoQuanta;
    private String destaqueTitulo;
    private String destaqueTexto;
    private double latitude;
    private double longitude;
    private double cameraLatitude;
    private double cameraLongitude;
    private double cameraZoom;
    private double cameraPitch;
    private double cameraBearing;
    private String marcoTitulo;
    private String marcoTexto;
    private LocalDate marcoData;
    private String marcoPeriodo;
    private String fonteNome;
    private String fonteUrl;
    private String portfolioUrl;
    private String rotuloMapa;

    protected Projeto() {
    }

    public String getId() { return id; }
    public int getOrdem() { return ordem; }
    public String getNome() { return nome; }
    public String getMunicipio() { return municipio; }
    public String getUf() { return uf; }
    public String getAreaAtuacao() { return areaAtuacao; }
    public String getContratante() { return contratante; }
    public String getAtuacaoQuanta() { return atuacaoQuanta; }
    public String getDestaqueTitulo() { return destaqueTitulo; }
    public String getDestaqueTexto() { return destaqueTexto; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public double getCameraLatitude() { return cameraLatitude; }
    public double getCameraLongitude() { return cameraLongitude; }
    public double getCameraZoom() { return cameraZoom; }
    public double getCameraPitch() { return cameraPitch; }
    public double getCameraBearing() { return cameraBearing; }
    public String getMarcoTitulo() { return marcoTitulo; }
    public String getMarcoTexto() { return marcoTexto; }
    public LocalDate getMarcoData() { return marcoData; }
    public String getMarcoPeriodo() { return marcoPeriodo; }
    public String getFonteNome() { return fonteNome; }
    public String getFonteUrl() { return fonteUrl; }
    public String getPortfolioUrl() { return portfolioUrl; }
    public String getRotuloMapa() { return rotuloMapa; }
}
