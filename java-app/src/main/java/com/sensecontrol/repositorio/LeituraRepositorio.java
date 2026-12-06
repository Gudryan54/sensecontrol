package com.sensecontrol.repositorio;

import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.modelo.Leitura;
import org.bson.Document;
import org.bson.conversions.Bson;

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

    /**
     * Insere várias leituras numa única ida ao banco (insertMany) - usado pelo
     * simulador (água + energia a cada ciclo) e pelo gerador de histórico de demonstração.
     */
    public void inserirVarias(List<Leitura> leituras) {
        if (leituras.isEmpty()) {
            return;
        }
        List<Document> documentos = new ArrayList<>(leituras.size());
        for (Leitura leitura : leituras) {
            documentos.add(leitura.toDocument());
        }
        colecao().insertMany(documentos);
    }

    /** Lista as leituras de um sensor, mais recentes primeiro. */
    public List<Leitura> listarPorSensor(int sensorId, int limite) {
        return listarRecentes(sensorId, limite);
    }

    /**
     * Lista as leituras mais recentes primeiro.
     *
     * @param sensorId id do sensor, ou null para todos os sensores
     */
    public List<Leitura> listarRecentes(Integer sensorId, int limite) {
        Bson filtro = (sensorId == null) ? new Document() : Filters.eq("sensorId", sensorId);
        FindIterable<Document> resultado = colecao()
                .find(filtro)
                .sort(Sorts.descending("timestamp"))
                .limit(limite);

        List<Leitura> leituras = new ArrayList<>();
        for (Document documento : resultado) {
            leituras.add(Leitura.fromDocument(documento));
        }
        return leituras;
    }

    /** Busca a leitura mais recente de um sensor. */
    public Optional<Leitura> buscarUltima(int sensorId) {
        List<Leitura> ultima = listarRecentes(sensorId, 1);
        return ultima.isEmpty() ? Optional.empty() : Optional.of(ultima.get(0));
    }

    /**
     * Apaga as leituras do dia informado - usado pelo botão "Limpar dados de hoje",
     * para recomeçar a demonstração do zero (o consumo do dia volta a 0).
     *
     * @return quantidade de documentos apagados
     */
    public long excluirDoDia(LocalDate dia) {
        return excluirDoPeriodo(dia, dia.plusDays(1));
    }

    /** Apaga as leituras com data entre inicio (inclusive) e fim (exclusive). */
    public long excluirDoPeriodo(LocalDate inicio, LocalDate fimExclusivo) {
        Date de = Date.from(inicio.atStartOfDay(FUSO_HORARIO).toInstant());
        Date ate = Date.from(fimExclusivo.atStartOfDay(FUSO_HORARIO).toInstant());
        return colecao().deleteMany(Filters.and(
                Filters.gte("timestamp", de),
                Filters.lt("timestamp", ate))).getDeletedCount();
    }

    /** Apaga todas as leituras - usado em "Apagar todos os dados" na tela de Configurações. */
    public long excluirTodas() {
        return colecao().deleteMany(new Document()).getDeletedCount();
    }

    /** Conta quantas leituras existem no total. */
    public long contarTodas() {
        return colecao().countDocuments();
    }
}
