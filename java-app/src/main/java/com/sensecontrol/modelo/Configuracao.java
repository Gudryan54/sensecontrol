package com.sensecontrol.modelo;

import org.bson.Document;

import java.util.Date;

/**
 * Parâmetros do sistema que o usuário pode ajustar na tela de Configurações:
 * limites diários que disparam alertas e tarifas usadas na estimativa de custo.
 *
 * Fica salvo no MongoDB como um único documento na coleção "configuracoes"
 * (_id fixo "sistema") - exemplo de documento de configuração, um padrão
 * comum em bancos de documentos: não precisa de tabela com colunas fixas,
 * e campos novos podem ser adicionados sem migração.
 *
 * @param limiteAguaLitrosDia   acima disso, gera alerta de possível vazamento
 * @param limiteEnergiaWhDia    acima disso, gera alerta de consumo de energia
 * @param tarifaAguaReaisM3     R$ por metro cúbico (1 m³ = 1000 litros)
 * @param tarifaEnergiaReaisKwh R$ por kWh (1 kWh = 1000 Wh)
 */
public record Configuracao(double limiteAguaLitrosDia, double limiteEnergiaWhDia,
                           double tarifaAguaReaisM3, double tarifaEnergiaReaisKwh) {

    /**
     * Valores iniciais. As tarifas são apenas referência para a estimativa de
     * custo - o usuário ajusta conforme a conta da sua concessionária.
     */
    public static final Configuracao PADRAO = new Configuracao(40.0, 500.0, 12.0, 0.90);

    public double limitePara(Sensor sensor) {
        return (sensor == Sensor.AGUA) ? limiteAguaLitrosDia : limiteEnergiaWhDia;
    }

    public Document toDocument() {
        return new Document()
                .append("limiteAguaLitrosDia", limiteAguaLitrosDia)
                .append("limiteEnergiaWhDia", limiteEnergiaWhDia)
                .append("tarifaAguaReaisM3", tarifaAguaReaisM3)
                .append("tarifaEnergiaReaisKwh", tarifaEnergiaReaisKwh)
                .append("atualizadoEm", new Date());
    }

    /** Campos ausentes no documento (ex.: versão antiga) caem no valor padrão. */
    public static Configuracao fromDocument(Document documento) {
        return new Configuracao(
                numero(documento, "limiteAguaLitrosDia", PADRAO.limiteAguaLitrosDia),
                numero(documento, "limiteEnergiaWhDia", PADRAO.limiteEnergiaWhDia),
                numero(documento, "tarifaAguaReaisM3", PADRAO.tarifaAguaReaisM3),
                numero(documento, "tarifaEnergiaReaisKwh", PADRAO.tarifaEnergiaReaisKwh));
    }

    private static double numero(Document documento, String chave, double padrao) {
        Object valor = documento.get(chave);
        return (valor instanceof Number numero) ? numero.doubleValue() : padrao;
    }
}
