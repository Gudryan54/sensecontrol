package com.sensecontrol.repositorio;

import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Sorts;
import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.modelo.Recomendacao;
import org.bson.Document;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static com.mongodb.client.model.Filters.gte;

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

    /** Apaga as recomendações criadas hoje - usado pelo botão "Limpar dados de hoje". */
    public long excluirCriadasHoje() {
        Date inicioDeHoje = Date.from(LocalDate.now(FUSO_HORARIO).atStartOfDay(FUSO_HORARIO).toInstant());
        return colecao().deleteMany(gte("criadoEm", inicioDeHoje)).getDeletedCount();
    }

    public List<Recomendacao> listarRecentes(int limite) {
        FindIterable<Document> resultado = colecao()
                .find()
                .sort(Sorts.descending("criadoEm"))
                .limit(limite);

        List<Recomendacao> recomendacoes = new ArrayList<>();
        for (Document documento : resultado) {
            recomendacoes.add(Recomendacao.fromDocument(documento));
        }
        return recomendacoes;
    }
}
