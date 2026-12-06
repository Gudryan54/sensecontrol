package com.sensecontrol.repositorio;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.modelo.Configuracao;
import org.bson.Document;

import static com.mongodb.client.model.Filters.eq;

/**
 * Acesso à coleção "configuracoes": um único documento com _id fixo
 * ("sistema") guardando limites e tarifas.
 *
 * O salvar usa replaceOne com upsert: se o documento ainda não existe, o
 * MongoDB cria; se existe, substitui - sem precisar de "INSERT ou UPDATE"
 * separados como num banco relacional.
 */
public final class ConfiguracaoRepositorio {

    private static final String NOME_COLECAO = "configuracoes";
    private static final String ID_DOCUMENTO = "sistema";

    private MongoCollection<Document> colecao() {
        return ConexaoMongoDB.obterBanco().getCollection(NOME_COLECAO);
    }

    /** @return a configuração salva, ou a padrão se ainda não houver nenhuma */
    public Configuracao carregar() {
        Document documento = colecao().find(eq("_id", ID_DOCUMENTO)).first();
        return (documento == null) ? Configuracao.PADRAO : Configuracao.fromDocument(documento);
    }

    public void salvar(Configuracao configuracao) {
        Document documento = configuracao.toDocument().append("_id", ID_DOCUMENTO);
        colecao().replaceOne(eq("_id", ID_DOCUMENTO), documento, new ReplaceOptions().upsert(true));
    }
}
