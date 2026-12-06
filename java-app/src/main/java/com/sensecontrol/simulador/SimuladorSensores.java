package com.sensecontrol.simulador;

import com.sensecontrol.modelo.Leitura;
import com.sensecontrol.modelo.Sensor;
import com.sensecontrol.regras.DetectorDesperdicio;
import com.sensecontrol.repositorio.ConsumoDiarioRepositorio;
import com.sensecontrol.repositorio.LeituraRepositorio;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Gera leituras simuladas de água e energia periodicamente e grava no
 * MongoDB - equivalente, em propósito, ao simulador Node.js da Etapa 3
 * antiga (iot/simulator/), mas sem MQTT no meio: aqui a própria aplicação
 * Java gera e grava, numa thread em segundo plano.
 *
 * Depois de cada ciclo, aciona o DetectorDesperdicio para os dois sensores.
 *
 * Dois modos de anomalia, controlados pela interface:
 *  - vazamento de água: leitura de água alta e constante;
 *  - sobrecarga de energia: leitura de energia alta e constante.
 */
public final class SimuladorSensores {

    /*
     * Faixas "normais" pequenas de propósito: no pior caso, 5 minutos de simulação
     * normal (75 leituras) somam 30 L de água e 450 Wh de energia - abaixo dos
     * limites padrão (40 L e 500 Wh). Assim, numa demonstração de poucos minutos, o
     * alerta só aparece quando o modo de anomalia é ativado (o que os testes garantem).
     */
    static final double AGUA_LITROS_MIN = 0.05;
    static final double AGUA_LITROS_MAX = 0.40;
    /** Valor constante usado no modo "simular vazamento" - alto e repetido de propósito. */
    static final double AGUA_LITROS_ANOMALIA = 8.0;

    static final double ENERGIA_WH_MIN = 1.0;
    static final double ENERGIA_WH_MAX = 6.0;
    /** Valor constante usado no modo "simular sobrecarga". */
    static final double ENERGIA_WH_SOBRECARGA = 60.0;

    public static final int INTERVALO_SEGUNDOS = 4;

    private final LeituraRepositorio leituraRepositorio;
    private final ConsumoDiarioRepositorio consumoDiarioRepositorio;
    private final DetectorDesperdicio detectorDesperdicio;
    private final Random random = new Random();
    private final AtomicBoolean modoAnomaliaAgua = new AtomicBoolean(false);
    private final AtomicBoolean modoSobrecargaEnergia = new AtomicBoolean(false);

    private volatile ScheduledExecutorService executor;

    public SimuladorSensores() {
        this(new LeituraRepositorio(), new ConsumoDiarioRepositorio(), new DetectorDesperdicio());
    }

    public SimuladorSensores(LeituraRepositorio leituraRepositorio,
                              ConsumoDiarioRepositorio consumoDiarioRepositorio,
                              DetectorDesperdicio detectorDesperdicio) {
        this.leituraRepositorio = leituraRepositorio;
        this.consumoDiarioRepositorio = consumoDiarioRepositorio;
        this.detectorDesperdicio = detectorDesperdicio;
    }

    public synchronized void iniciar() {
        if (estaRodando()) {
            return;
        }
        executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "simulador-sensores");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleAtFixedRate(this::gerarEInserirLeituras, 0, INTERVALO_SEGUNDOS, TimeUnit.SECONDS);
    }

    public synchronized void parar() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    public boolean estaRodando() {
        ScheduledExecutorService atual = executor;
        return atual != null && !atual.isShutdown();
    }

    public void alternarModoAnomalia(boolean ativo) {
        modoAnomaliaAgua.set(ativo);
    }

    public boolean isModoAnomaliaAtivo() {
        return modoAnomaliaAgua.get();
    }

    public void alternarModoSobrecarga(boolean ativo) {
        modoSobrecargaEnergia.set(ativo);
    }

    public boolean isModoSobrecargaAtivo() {
        return modoSobrecargaEnergia.get();
    }

    /**
     * Gera e grava uma leitura de água e uma de energia (um único insertMany),
     * depois avalia o consumo do dia dos dois sensores. Qualquer exceção é
     * apenas logada - se deixar propagar, o ScheduledExecutorService cancela
     * silenciosamente todas as execuções futuras (comportamento documentado do
     * scheduleAtFixedRate), o que faria o simulador "morrer" sem avisar.
     */
    private void gerarEInserirLeituras() {
        try {
            Instant agora = Instant.now();
            leituraRepositorio.inserirVarias(List.of(
                    Leitura.nova(Sensor.AGUA.getId(), Sensor.AGUA.getTipo(), gerarValorAgua(),
                            Sensor.AGUA.getUnidadeMedida(), agora),
                    Leitura.nova(Sensor.ENERGIA.getId(), Sensor.ENERGIA.getTipo(), gerarValorEnergia(),
                            Sensor.ENERGIA.getUnidadeMedida(), agora)));

            Map<Integer, Double> consumoDeHoje = consumoDiarioRepositorio.consumoDeHojePorSensor();
            for (Sensor sensor : Sensor.values()) {
                detectorDesperdicio.avaliar(sensor, consumoDeHoje.getOrDefault(sensor.getId(), 0.0));
            }
        } catch (RuntimeException e) {
            System.err.println("[SimuladorSensores] falha ao gerar/gravar leitura: " + e.getMessage());
        }
    }

    double gerarValorAgua() {
        if (modoAnomaliaAgua.get()) {
            return AGUA_LITROS_ANOMALIA;
        }
        return AGUA_LITROS_MIN + random.nextDouble() * (AGUA_LITROS_MAX - AGUA_LITROS_MIN);
    }

    double gerarValorEnergia() {
        if (modoSobrecargaEnergia.get()) {
            return ENERGIA_WH_SOBRECARGA;
        }
        return ENERGIA_WH_MIN + random.nextDouble() * (ENERGIA_WH_MAX - ENERGIA_WH_MIN);
    }
}
