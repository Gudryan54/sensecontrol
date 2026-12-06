package com.sensecontrol.simulador;

import com.sensecontrol.modelo.Leitura;
import com.sensecontrol.modelo.Sensor;
import com.sensecontrol.regras.DetectorDesperdicio;
import com.sensecontrol.repositorio.ConsumoDiarioRepositorio;
import com.sensecontrol.repositorio.LeituraRepositorio;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Gera leituras simuladas de água e energia periodicamente e grava via
 * LeituraRepositorio - equivalente, em propósito, ao simulador Node.js da
 * Etapa 3 antiga (iot/simulator/), mas sem MQTT no meio: aqui a própria
 * aplicação Java gera e grava, numa thread em segundo plano.
 *
 * Também aciona o DetectorDesperdicio (Etapa 5) depois de cada leitura de
 * água, reaproveitando o mesmo gancho que o backend Node tinha logo após
 * registrar uma leitura.
 */
public final class SimuladorSensores {

    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");

    /*
     * Faixa "normal" pequena de propósito: com média de ~0,2 L por leitura (a cada 4 s),
     * o consumo do dia leva mais de 10 minutos para passar do limite de 40 L. Assim, numa
     * demonstração de poucos minutos, o alerta só aparece quando o vazamento é ativado -
     * com a faixa antiga (0,3 a 2,5 L) o limite era atingido em ~2 minutos mesmo sem vazamento.
     */
    static final double AGUA_LITROS_MIN = 0.05;
    static final double AGUA_LITROS_MAX = 0.40;
    /** Valor constante usado no modo "simular vazamento" - alto e repetido de propósito. */
    static final double AGUA_LITROS_ANOMALIA = 8.0;

    static final double ENERGIA_WH_MIN = 80.0;
    static final double ENERGIA_WH_MAX = 350.0;

    private static final int INTERVALO_SEGUNDOS = 4;

    private final LeituraRepositorio leituraRepositorio;
    private final ConsumoDiarioRepositorio consumoDiarioRepositorio;
    private final DetectorDesperdicio detectorDesperdicio;
    private final Random random = new Random();
    private final AtomicBoolean modoAnomaliaAgua = new AtomicBoolean(false);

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
        return executor != null && !executor.isShutdown();
    }

    public void alternarModoAnomalia(boolean ativo) {
        modoAnomaliaAgua.set(ativo);
    }

    public boolean isModoAnomaliaAtivo() {
        return modoAnomaliaAgua.get();
    }

    /**
     * Gera e grava uma leitura de água e uma de energia, depois avalia o
     * consumo de água do dia. Qualquer exceção é apenas logada - se deixar
     * propagar, o ScheduledExecutorService cancela silenciosamente todas as
     * execuções futuras (comportamento documentado do scheduleAtFixedRate),
     * o que faria o simulador "morrer" sem avisar na interface.
     */
    private void gerarEInserirLeituras() {
        try {
            Instant agora = Instant.now();

            leituraRepositorio.inserir(Leitura.nova(
                    Sensor.AGUA.getId(), Sensor.AGUA.getTipo(), gerarValorAgua(), Sensor.AGUA.getUnidadeMedida(), agora));

            leituraRepositorio.inserir(Leitura.nova(
                    Sensor.ENERGIA.getId(), Sensor.ENERGIA.getTipo(), gerarValorEnergia(), Sensor.ENERGIA.getUnidadeMedida(), agora));

            double consumoAguaHoje = consumoDiarioRepositorio.consumoDoDia(Sensor.AGUA.getId(), LocalDate.now(FUSO_HORARIO));
            detectorDesperdicio.avaliarConsumoDeAgua(consumoAguaHoje);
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
        return ENERGIA_WH_MIN + random.nextDouble() * (ENERGIA_WH_MAX - ENERGIA_WH_MIN);
    }
}
