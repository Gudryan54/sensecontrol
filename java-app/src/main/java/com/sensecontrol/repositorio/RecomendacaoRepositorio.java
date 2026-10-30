package com.sensecontrol.repositorio;

import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Sorts;
import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.modelo.Recomendacao;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

/** Acesso à coleção "recomendacoes" (Etapa 6). */
public final class RecomendacaoRepositorio {

    private static final String NOME_COLECAO = "recomendacoes";

    private MongoCollection<Document> colecao() {
        return ConexaoMongoDB.obterBanco().getCollection(NOME_COLECAO);
    }

    public Recomendacao inserir(Recomendacao recomendacao) {
        Document documento = recomendacao.toDocument();
        colecao().insertOne(documento);
        return Recomendacao.fromDocument(documento);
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
