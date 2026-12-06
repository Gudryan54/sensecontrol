package com.sensecontrol.repositorio;

import com.mongodb.client.MongoCollection;
import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.modelo.Recomendacao;
import org.bson.Document;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static com.mongodb.client.model.Filters.gte;
import static com.mongodb.client.model.Filters.in;

/** Acesso à coleção "recomendacoes" (Etapa 6). */
public final class RecomendacaoRepositorio {

    private static final String NOME_COLECAO = "recomendacoes";
    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");

    private MongoCollection<Document> colecao() {
        return ConexaoMongoDB.obterBanco().getCollection(NOME_COLECAO);
    }

    public Recomendacao inserir(Recomendacao recomendacao) {
        Document documento = recomendacao.toDocument();
        colecao().insertOne(documento);
        return Recomendacao.fromDocument(documento);
    }

    /**
     * Busca, numa única consulta ($in), as recomendações dos alertas informados.
     *
     * @return mapa alertaId -> recomendação
     */
    public Map<String, Recomendacao> buscarPorAlertas(Collection<String> alertaIds) {
        Map<String, Recomendacao> porAlerta = new HashMap<>();
        if (alertaIds.isEmpty()) {
            return porAlerta;
        }
        for (Document documento : colecao().find(in("alertaId", alertaIds))) {
            Recomendacao recomendacao = Recomendacao.fromDocument(documento);
            porAlerta.put(recomendacao.getAlertaId(), recomendacao);
        }
        return porAlerta;
    }

    /** Apaga as recomendações criadas hoje - usado pelo botão "Limpar dados de hoje". */
    public long excluirCriadasHoje() {
        Date inicioDeHoje = Date.from(LocalDate.now(FUSO_HORARIO).atStartOfDay(FUSO_HORARIO).toInstant());
        return colecao().deleteMany(gte("criadoEm", inicioDeHoje)).getDeletedCount();
    }

    public long excluirTodas() {
        return colecao().deleteMany(new Document()).getDeletedCount();
    }
}
