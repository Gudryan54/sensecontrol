package com.sensecontrol.conexao;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.sensecontrol.config.ConfiguracaoMongo;
import org.bson.Document;

/**
 * Ponto unico de acesso ao MongoDB.
 *
 * Mantem um unico MongoClient durante a vida da aplicacao (o driver ja
 * gerencia um pool de conexoes internamente - nao ha motivo para abrir mais
 * de um client), e expoe um metodo de verificacao de conectividade usado
 * pela tela principal e por quem for testar a Etapa 1 isoladamente.
 */
public final class ConexaoMongoDB {

    private static MongoClient clienteCompartilhado;

    private ConexaoMongoDB() {
    }

    public static synchronized MongoClient obterClient() {
        if (clienteCompartilhado == null) {
            clienteCompartilhado = MongoClients.create(ConfiguracaoMongo.obterUriConexao());
        }
        return clienteCompartilhado;
    }

    public static MongoDatabase obterBanco() {
        return obterClient().getDatabase(ConfiguracaoMongo.obterNomeBanco());
    }

    /**
     * Testa a conexao de forma ativa (o driver e "lazy": criar o MongoClient
     * nao abre conexao nenhuma, so acontece na primeira operacao real).
     * Usa o comando administrativo "ping", que nao le/escreve dados -
     * so confirma que o servidor respondeu.
     *
     * @return null se a conexao funcionou, ou a mensagem de erro caso contrario
     */
    public static String testarConexao() {
        try {
            Document resposta = obterBanco().runCommand(new Document("ping", 1));
            boolean ok = resposta.get("ok") instanceof Number numero && numero.doubleValue() == 1.0;
            return ok ? null : "O servidor respondeu, mas sem confirmar o ping.";
        } catch (MongoException e) {
            return e.getMessage();
        }
    }

    public static synchronized void encerrar() {
        if (clienteCompartilhado != null) {
            clienteCompartilhado.close();
            clienteCompartilhado = null;
        }
    }
}
