package com.sensecontrol.modelo;

import org.bson.Document;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.Date;
import java.util.Objects;

/**
 * Representa uma leitura de sensor (agua ou energia) no MongoDB.
 *
 * Equivalente, em propósito, a uma linha da antiga tabela "leituras" do
 * PostgreSQL (ver docs/BANCO_DE_DADOS.md, da implementacao anterior) - a
 * diferenca e que aqui cada leitura e um documento independente na colecao
 * "leituras", sem chave estrangeira formal para "sensores"; o vinculo e so
 * pelo campo sensorId (ver docs/MODELO_DADOS_NOSQL.md para a justificativa
 * dessa escolha de modelagem).
 *
 * A conversao de/para Document e feita manualmente (sem codec automatico de
 * POJO) de proposito: deixa explicito, linha a linha, o que vai pro banco -
 * mais facil de explicar numa apresentacao do que "magica" de biblioteca.
 */
public final class Leitura {

    public static final String TIPO_AGUA = "agua";
    public static final String TIPO_ENERGIA = "energia";

    private final String id;
    private final int sensorId;
    private final String tipo;
    private final double valor;
    private final String unidadeMedida;
    private final Instant timestamp;

    public Leitura(String id, int sensorId, String tipo, double valor, String unidadeMedida, Instant timestamp) {
        this.id = id;
        this.sensorId = sensorId;
        this.tipo = Objects.requireNonNull(tipo, "tipo nao pode ser nulo");
        this.valor = valor;
        this.unidadeMedida = Objects.requireNonNull(unidadeMedida, "unidadeMedida nao pode ser nula");
        this.timestamp = Objects.requireNonNull(timestamp, "timestamp nao pode ser nulo");
    }

    /** Cria uma leitura nova, ainda sem id (sera gerado pelo MongoDB ao inserir). */
    public static Leitura nova(int sensorId, String tipo, double valor, String unidadeMedida, Instant timestamp) {
        return new Leitura(null, sensorId, tipo, valor, unidadeMedida, timestamp);
    }

    public Document toDocument() {
        Document documento = new Document()
                .append("sensorId", sensorId)
                .append("tipo", tipo)
                .append("valor", valor)
                .append("unidadeMedida", unidadeMedida)
                .append("timestamp", Date.from(timestamp));

        if (id != null) {
            documento.append("_id", new ObjectId(id));
        }
        return documento;
    }

    public static Leitura fromDocument(Document documento) {
        Object idBruto = documento.get("_id");
        String id = (idBruto instanceof ObjectId objectId) ? objectId.toHexString() : null;

        return new Leitura(
                id,
                documento.getInteger("sensorId"),
                documento.getString("tipo"),
                documento.getDouble("valor"),
                documento.getString("unidadeMedida"),
                documento.getDate("timestamp").toInstant());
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

    public double getValor() {
        return valor;
    }

    public String getUnidadeMedida() {
        return unidadeMedida;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) return true;
        if (!(outro instanceof Leitura that)) return false;
        return sensorId == that.sensorId
                && Double.compare(valor, that.valor) == 0
                && tipo.equals(that.tipo)
                && unidadeMedida.equals(that.unidadeMedida)
                && timestamp.equals(that.timestamp);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sensorId, tipo, valor, unidadeMedida, timestamp);
    }

    @Override
    public String toString() {
        return "Leitura{sensorId=%d, tipo='%s', valor=%.3f, unidadeMedida='%s', timestamp=%s}"
                .formatted(sensorId, tipo, valor, unidadeMedida, timestamp);
    }
}
