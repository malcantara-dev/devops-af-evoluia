package br.edu.evoluia.competencia.adapter.out.persistence;

import br.edu.evoluia.competencia.domain.NivelCompetencia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "avaliacoes", indexes = @Index(name = "ix_avaliacoes_colaborador", columnList = "colaboradorId"))
public class AvaliacaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long colaboradorId;

    private int mesesExperiencia;
    private int cursosConcluidos;
    private double mediaAvaliacoes;
    private int horasEstudoSemana;
    private int notaTesteTecnico;
    private boolean conheceRest;
    private boolean conheceBancoDados;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NivelCompetencia nivel;

    private double confianca;

    @Column(length = 500)
    private String probabilidadesJson;

    @Column(length = 40)
    private String versaoModelo;

    private Instant avaliadoEm;
    private long latenciaMs;

    protected AvaliacaoEntity() {
    }

    public Long getId() { return id; }
    public Long getColaboradorId() { return colaboradorId; }
    public void setColaboradorId(Long colaboradorId) { this.colaboradorId = colaboradorId; }
    public int getMesesExperiencia() { return mesesExperiencia; }
    public void setMesesExperiencia(int v) { this.mesesExperiencia = v; }
    public int getCursosConcluidos() { return cursosConcluidos; }
    public void setCursosConcluidos(int v) { this.cursosConcluidos = v; }
    public double getMediaAvaliacoes() { return mediaAvaliacoes; }
    public void setMediaAvaliacoes(double v) { this.mediaAvaliacoes = v; }
    public int getHorasEstudoSemana() { return horasEstudoSemana; }
    public void setHorasEstudoSemana(int v) { this.horasEstudoSemana = v; }
    public int getNotaTesteTecnico() { return notaTesteTecnico; }
    public void setNotaTesteTecnico(int v) { this.notaTesteTecnico = v; }
    public boolean isConheceRest() { return conheceRest; }
    public void setConheceRest(boolean v) { this.conheceRest = v; }
    public boolean isConheceBancoDados() { return conheceBancoDados; }
    public void setConheceBancoDados(boolean v) { this.conheceBancoDados = v; }
    public NivelCompetencia getNivel() { return nivel; }
    public void setNivel(NivelCompetencia nivel) { this.nivel = nivel; }
    public double getConfianca() { return confianca; }
    public void setConfianca(double confianca) { this.confianca = confianca; }
    public String getProbabilidadesJson() { return probabilidadesJson; }
    public void setProbabilidadesJson(String v) { this.probabilidadesJson = v; }
    public String getVersaoModelo() { return versaoModelo; }
    public void setVersaoModelo(String versaoModelo) { this.versaoModelo = versaoModelo; }
    public Instant getAvaliadoEm() { return avaliadoEm; }
    public void setAvaliadoEm(Instant avaliadoEm) { this.avaliadoEm = avaliadoEm; }
    public long getLatenciaMs() { return latenciaMs; }
    public void setLatenciaMs(long latenciaMs) { this.latenciaMs = latenciaMs; }

    static AvaliacaoEntity nova() {
        return new AvaliacaoEntity();
    }
}
