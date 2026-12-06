package com.sensecontrol.repositorio;

import com.mongodb.client.AggregateIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Accumulators;
import com.mongodb.client.model.Aggregates;
import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.modelo.ConsumoDiario;
import com.sensecontrol.modelo.Sensor;
import org.bson.Document;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.mongodb.client.model.Filters.gte;

/**
 * Consumo diário calculado por agregação sobre a coleção "leituras" (ver a
 * justificativa dessa simplificação em ConsumoDiario).
 *
 * Todo o histórico (todos os sensores, todos os dias) sai de UMA única
 * consulta de agregação - o próprio MongoDB agrupa por sensor e por dia:
 *
 * <pre>
 * db.leituras.aggregate([
 *   { $match: { timestamp: { $gte: inicioDoPeriodo } } },
 *   { $group: {
 *       _id: { sensorId: "$sensorId",
 *              dia: { $dateToString: { format: "%Y-%m-%d", date: "$timestamp",
 *                                      timezone: "America/Sao_Paulo" } } },
 *       total: { $sum: "$valor" } } }
 * ])
 * </pre>
 *
 * Antes eram 7 consultas por sensor (uma por dia) a cada atualização da tela.
 * O fuso é passado ao $dateToString para que "o dia" seja o dia de Brasília,
 * e não o dia em UTC (que vira às 21h no horário local).
 */
public final class ConsumoDiarioRepositorio {

    private static final String NOME_COLECAO = "leituras";
    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");

    private MongoCollection<Document> colecao() {
        return ConexaoMongoDB.obterBanco().getCollection(NOME_COLECAO);
    }

    /**
     * Histórico dos últimos {@code dias} dias (incluindo hoje) para cada sensor,
     * do mais antigo para o mais recente. Dias sem leitura aparecem com total 0.
     *
     * @return mapa sensorId -> lista com exatamente {@code dias} elementos
     */
    public Map<Integer, List<ConsumoDiario>> historicoPorSensor(int dias) {
        LocalDate hoje = LocalDate.now(FUSO_HORARIO);
        LocalDate inicio = hoje.minusDays(dias - 1L);
        Date inicioDoPeriodo = Date.from(inicio.atStartOfDay(FUSO_HORARIO).toInstant());

        Document chaveDoGrupo = new Document("sensorId", "$sensorId")
                .append("dia", new Document("$dateToString", new Document("format", "%Y-%m-%d")
                        .append("date", "$timestamp")
                        .append("timezone", FUSO_HORARIO.getId())));

        AggregateIterable<Document> resultado = colecao().aggregate(List.of(
                Aggregates.match(gte("timestamp", inicioDoPeriodo)),
                Aggregates.group(chaveDoGrupo, Accumulators.sum("total", "$valor"))));

        Map<Integer, Map<LocalDate, Double>> somas = new HashMap<>();
        for (Document documento : resultado) {
            Document chave = documento.get("_id", Document.class);
            Integer sensorId = chave.getInteger("sensorId");
            LocalDate dia = LocalDate.parse(chave.getString("dia"));
            double total = ((Number) documento.get("total")).doubleValue();
            somas.computeIfAbsent(sensorId, id -> new HashMap<>()).put(dia, total);
        }

        Map<Integer, List<ConsumoDiario>> historico = new HashMap<>();
        for (Sensor sensor : Sensor.values()) {
            Map<LocalDate, Double> somasDoSensor = somas.getOrDefault(sensor.getId(), Map.of());
            List<ConsumoDiario> dosDias = new ArrayList<>(dias);
            for (int i = 0; i < dias; i++) {
                LocalDate dia = inicio.plusDays(i);
                dosDias.add(new ConsumoDiario(dia, somasDoSensor.getOrDefault(dia, 0.0)));
            }
            historico.put(sensor.getId(), dosDias);
        }
        return historico;
    }

    /** Consumo de hoje de cada sensor (mesma agregação, só com o dia atual). */
    public Map<Integer, Double> consumoDeHojePorSensor() {
        Map<Integer, Double> consumo = new HashMap<>();
        historicoPorSensor(1).forEach((sensorId, dias) -> consumo.put(sensorId, dias.get(0).total()));
        return consumo;
    }
}
