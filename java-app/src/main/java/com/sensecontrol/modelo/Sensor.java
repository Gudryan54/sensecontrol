package com.sensecontrol.modelo;

/**
 * Os dois sensores fixos desta entrega (um de água, um de energia).
 *
 * Na stack anterior isso era uma linha na tabela "sensores" do PostgreSQL,
 * cadastrada via API. Nesta versão, como ainda não existe tela de
 * cadastro (fica para uma etapa futura, se o tempo permitir), os sensores
 * da demonstração são fixos aqui - o suficiente para o simulador, a tela
 * de consumo e os alertas funcionarem de ponta a ponta.
 */
public enum Sensor {

    AGUA(1, "agua", "litros"),
    ENERGIA(2, "energia", "kWh");

    private final int id;
    private final String tipo;
    private final String unidadeMedida;

    Sensor(int id, String tipo, String unidadeMedida) {
        this.id = id;
        this.tipo = tipo;
        this.unidadeMedida = unidadeMedida;
    }

    public int getId() {
        return id;
    }

    public String getTipo() {
        return tipo;
    }

    public String getUnidadeMedida() {
        return unidadeMedida;
    }

    public static Sensor porId(int id) {
        for (Sensor sensor : values()) {
            if (sensor.id == id) {
                return sensor;
            }
        }
        throw new IllegalArgumentException("Nenhum sensor cadastrado com id " + id);
    }
}
