package com.sensecontrol.config;

import com.sensecontrol.modelo.Configuracao;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Guarda a configuração em uso pela aplicação (limites e tarifas).
 *
 * É carregada do MongoDB ao conectar e substituída quando o usuário salva a
 * tela de Configurações. AtomicReference porque é lida pela thread do
 * simulador e escrita pela thread da interface.
 */
public final class ConfiguracaoSistema {

    private static final AtomicReference<Configuracao> ATUAL = new AtomicReference<>(Configuracao.PADRAO);

    private ConfiguracaoSistema() {
    }

    public static Configuracao atual() {
        return ATUAL.get();
    }

    public static void definir(Configuracao configuracao) {
        ATUAL.set(configuracao);
    }
}
