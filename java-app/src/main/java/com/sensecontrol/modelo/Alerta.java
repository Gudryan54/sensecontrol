package com.sensecontrol.modelo;

import org.bson.Document;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.Date;
import java.util.Objects;

/**
 * Alerta gerado pela detecção de padrões de desperdício (Etapa 5).
 * Equivalente à tabela "alertas" da implementação anterior.
 */
public final class Alerta {

    public static final String NIVEL_BAIXO = "baixo";
    public static final String NIVEL_MEDIO = "medio";
    public static final String NIVEL_ALTO = "alto";

    /**
     * Tipo do alerta de consumo de água acima do limite diário. Fica aqui (e não
     * em DetectorDesperdicio) para que quem GERA o alerta e quem GERA a
     * recomendação usem exatamente a mesma string - antes eram dois literais
     * diferentes e a recomendação específica de vazamento nunca era escolhida.
     */
    public static final String TIPO_CONSUMO_AGUA_ACIMA_DO_NORMAL = "consumo_agua_acima_do_normal";

    /** Tipo do alerta de consumo de energia acima do limite diário. */
    public static final String TIPO_CONSUMO_ENERGIA_ACIMA_DO_NORMAL = "consumo_energia_acima_do_normal";

    /** Tipo de alerta de "consumo acima do limite" correspondente a cada sensor. */
    public static String tipoPara(Sensor sensor) {
        return (sensor == Sensor.AGUA) ? TIPO_CONSUMO_AGUA_ACIMA_DO_NORMAL : TIPO_CONSUMO_ENERGIA_ACIMA_DO_NORMAL;
    }

    /** Título curto, legível, para exibir na interface. */
    public String getTitulo() {
        return switch (tipo) {
            case TIPO_CONSUMO_AGUA_ACIMA_DO_NORMAL -> "Consumo de água acima do limite";
            case TIPO_CONSUMO_ENERGIA_ACIMA_DO_NORMAL -> "Consumo de energia acima do limite";
            default -> "Padrão de consumo fora do esperado";
        };
    }

    private final String id;
    private final int sensorId;
    private final String tipo;
    private final String descricao;
    private final String nivelSeveridade;
    private final boolean lido;
    private final Instant criadoEm;

    public Alerta(String id, int sensorId, String tipo, String descricao, String nivelSeveridade,
                   boolean lido, Instant criadoEm) {
        this.id = id;
        this.sensorId = sensorId;
        this.tipo = Objects.requireNonNull(tipo);
        this.descricao = Objects.requireNonNull(descricao);
        this.nivelSeveridade = Objects.requireNonNull(nivelSeveridade);
        this.lido = lido;
        this.criadoEm = Objects.requireNonNull(criadoEm);
    }

    public static Alerta novo(int sensorId, String tipo, String descricao, String nivelSeveridade) {
        return new Alerta(null, sensorId, tipo, descricao, nivelSeveridade, false, Instant.now());
    }

    public Document toDocument() {
        Document documento = new Document()
                .append("sensorId", sensorId)
                .append("tipo", tipo)
                .append("descricao", descricao)
                .append("nivelSeveridade", nivelSeveridade)
                .append("lido", lido)
                .append("criadoEm", Date.from(criadoEm));

        if (id != null) {
            documento.append("_id", new ObjectId(id));
        }
        return documento;
    }

    public static Alerta fromDocument(Document documento) {
        Object idBruto = documento.get("_id");
        String id = (idBruto instanceof ObjectId objectId) ? objectId.toHexString() : null;

        return new Alerta(
                id,
                documento.getInteger("sensorId"),
                documento.getString("tipo"),
                documento.getString("descricao"),
                documento.getString("nivelSeveridade"),
                Boolean.TRUE.equals(documento.getBoolean("lido")),
                documento.getDate("criadoEm").toInstant());
    }

    public String getId() {
        return id;
    }

    public int getSensorId() {
        return sensorId;
    }

    public String getTipo() {
        return tipo;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getNivelSeveridade() {
        return nivelSeveridade;
    }

    public boolean isLido() {
        return lido;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
