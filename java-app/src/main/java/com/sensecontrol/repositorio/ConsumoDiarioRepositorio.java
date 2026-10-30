package com.sensecontrol.repositorio;

import com.mongodb.client.AggregateIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Accumulators;
import com.mongodb.client.model.Aggregates;
import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.modelo.ConsumoDiario;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.gte;
import static com.mongodb.client.model.Filters.lt;

/**
 * Consumo diário calculado por agregação sobre a coleção "leituras" (ver a
 * justificativa dessa simplificação em ConsumoDiario). Mesmo fuso assumido
 * na documentação original (America/Sao_Paulo) - evita ambiguidade sobre o
 * que significa "o dia de hoje".
 */
public final class ConsumoDiarioRepositorio {

    private static final String NOME_COLECAO = "leituras";
    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");

    private MongoCollection<Document> colecao() {
        return ConexaoMongoDB.obterBanco().getCollection(NOME_COLECAO);
    }

    /** Soma o campo "valor" das leituras de um sensor dentro do dia informado. */
    public double consumoDoDia(int sensorId, LocalDate dia) {
        Bson filtro = filtroDoDia(sensorId, dia);

        AggregateIterable<Document> resultado = colecao().aggregate(List.of(
                Aggregates.match(filtro),
                Aggregates.group(null, Accumulators.sum("total", "$valor"))));

        Document documento = resultado.first();
        return (documento == null) ? 0.0 : documento.getDouble("total");
    }

    /** Histórico dos últimos `dias` dias (incluindo hoje), do mais antigo para o mais recente. */
    public List<ConsumoDiario> historicoDiario(int sensorId, int dias) {
        List<ConsumoDiario> historico = new ArrayList<>();
        LocalDate hoje = LocalDate.now(FUSO_HORARIO);

        for (int i = dias - 1; i >= 0; i--) {
            LocalDate dia = hoje.minusDays(i);
            historico.add(new ConsumoDiario(dia, consumoDoDia(sensorId, dia)));
        }
        return historico;
    }

    private Bson filtroDoDia(int sensorId, LocalDate dia) {
        ZonedDateTime inicioDia = dia.atStartOfDay(FUSO_HORARIO);
        ZonedDateTime inicioDiaSeguinte = inicioDia.plusDays(1);

        return and(
                eq("sensorId", sensorId),
                gte("timestamp", Date.from(inicioDia.toInstant())),
                lt("timestamp", Date.from(inicioDiaSeguinte.toInstant())));
    }
}
