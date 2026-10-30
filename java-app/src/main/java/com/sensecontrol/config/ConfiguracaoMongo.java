package com.sensecontrol.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Centraliza a leitura da string de conexao do MongoDB.
 *
 * Ordem de prioridade (a primeira que existir vence):
 *   1. Variavel de ambiente SENSECONTROL_MONGO_URI
 *   2. Arquivo config.properties na raiz do modulo java-app (NUNCA commitado -
 *      veja config.properties.example para o formato esperado)
 *
 * Isso segue a mesma regra do projeto inteiro: nenhuma credencial fica
 * hardcoded no codigo-fonte.
 */
public final class ConfiguracaoMongo {

    private static final String VARIAVEL_AMBIENTE = "SENSECONTROL_MONGO_URI";
    private static final String ARQUIVO_PROPRIEDADES = "config.properties";
    private static final String CHAVE_PROPRIEDADE = "mongodb.uri";

    private static final String NOME_BANCO_PADRAO = "sensecontrol";

    private ConfiguracaoMongo() {
    }

    /**
     * @return a connection string do MongoDB (ex: MongoDB Atlas ou instancia local)
     * @throws IllegalStateException se nenhuma das duas fontes de configuracao tiver a URI
     */
    public static String obterUriConexao() {
        String viaAmbiente = System.getenv(VARIAVEL_AMBIENTE);
        if (viaAmbiente != null && !viaAmbiente.isBlank()) {
            return viaAmbiente.trim();
        }

        String viaArquivo = lerDoArquivoDeProperties();
        if (viaArquivo != null && !viaArquivo.isBlank()) {
            return viaArquivo.trim();
        }

        throw new IllegalStateException(
                "Nenhuma string de conexao do MongoDB foi encontrada. Configure a variavel de "
                        + "ambiente " + VARIAVEL_AMBIENTE + ", ou copie config.properties.example para "
                        + "config.properties e preencha '" + CHAVE_PROPRIEDADE + "'. Veja o README do "
                        + "java-app para o passo a passo de criacao de um cluster gratuito no MongoDB Atlas.");
    }

    public static String obterNomeBanco() {
        String viaAmbiente = System.getenv("SENSECONTROL_MONGO_DATABASE");
        return (viaAmbiente != null && !viaAmbiente.isBlank()) ? viaAmbiente.trim() : NOME_BANCO_PADRAO;
    }

    private static String lerDoArquivoDeProperties() {
        Path caminho = Path.of(ARQUIVO_PROPRIEDADES);
        if (!Files.exists(caminho)) {
            return null;
        }

        try (InputStream entrada = Files.newInputStream(caminho)) {
            Properties propriedades = new Properties();
            propriedades.load(entrada);
            return propriedades.getProperty(CHAVE_PROPRIEDADE);
        } catch (IOException e) {
            throw new IllegalStateException("Nao foi possivel ler " + ARQUIVO_PROPRIEDADES, e);
        }
    }
}
