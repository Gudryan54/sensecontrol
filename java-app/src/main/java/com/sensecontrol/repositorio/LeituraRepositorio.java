package com.sensecontrol.repositorio;

import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.modelo.Leitura;
import org.bson.Document;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * Acesso a colecao "leituras" no MongoDB.
 *
 * Equivalente ao antigo leituras.service.ts do backend Node (Etapa 2/3) -
 * mesma responsabilidade (gravar e consultar leituras), trocando SQL por
 * chamadas ao driver do MongoDB.
 */
public final class LeituraRepositorio {

    private static final String NOME_COLECAO = "leituras";
    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");

    private MongoCollection<Document> colecao() {
        return ConexaoMongoDB.obterBanco().getCollection(NOME_COLECAO);
    }

    /** Insere uma nova leitura e retorna a mesma leitura com o id gerado pelo MongoDB. */
    public Leitura inserir(Leitura leitura) {
        Document documento = leitura.toDocument();
        colecao().insertOne(documento);
        return Leitura.fromDocument(documento);
    }

    /** Lista as leituras de um sensor, mais recentes primeiro. */
    public List<Leitura> listarPorSensor(int sensorId, int limite) {
        FindIterable<Document> resultado = colecao()
                .find(Filters.eq("sensorId", sensorId))
                .sort(Sorts.descending("timestamp"))
                .limit(limite);

        List<Leitura> leituras = new ArrayList<>();
        for (Document documento : resultado) {
            leituras.add(Leitura.fromDocument(documento));
        }
        return leituras;
    }

    /** Busca a leitura mais recente de um sensor, usada pelos tiles de consumo da Etapa 3. */
    public Optional<Leitura> buscarUltima(int sensorId) {
        Document documento = colecao()
                .find(Filters.eq("sensorId", sensorId))
                .sort(Sorts.descending("timestamp"))
                .limit(1)
                .first();

        return (documento == null) ? Optional.empty() : Optional.of(Leitura.fromDocument(documento));
    }

    /**
     * Apaga as leituras do dia informado - usado pelo botão "Limpar dados de hoje",
     * para recomeçar a demonstração do zero (o consumo do dia volta a 0).
     *
     * @return quantidade de documentos apagados
     */
    public long excluirDoDia(LocalDate dia) {
        Date inicio = Date.from(dia.atStartOfDay(FUSO_HORARIO).toInstant());
        Date fim = Date.from(dia.plusDays(1).atStartOfDay(FUSO_HORARIO).toInstant());
        return colecao().deleteMany(Filters.and(
                Filters.gte("timestamp", inicio),
                Filters.lt("timestamp", fim))).getDeletedCount();
    }

    /** Conta quantas leituras existem no total - usado so para o teste de conexao da Etapa 1. */
    public long contarTodas() {
        return colecao().countDocuments();
    }
}
