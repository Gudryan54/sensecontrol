# SenseControl - Aplicação Java (Swing + MongoDB)

Aplicação desktop de monitoramento do consumo de **água e energia**: leituras de sensores (simulados) gravadas no **MongoDB**, painel em tempo real, histórico diário, detecção automática de desperdício com alertas e recomendações, estimativa de custo em reais e configurações salvas no banco.

Reescrita do SenseControl por exigência da disciplina: **Java com interface Swing** e **banco de dados não relacional (MongoDB)**, tudo numa única aplicação, sem API/backend separado. A stack anterior (Node.js/Express/React/PostgreSQL/MQTT) permanece no repositório (`backend/`, `frontend/`, `iot/`, `database/`) como a primeira versão implementada.

## Funcionalidades

**Painel**
- 4 indicadores do dia: água (L), energia (Wh), custo estimado (R$) e alertas não lidos; água e energia com barra de progresso até o limite diário, ficando vermelhos quando ele é ultrapassado
- Gráficos de linha **em tempo real** (últimas 30 leituras de cada sensor) e de barras com os **últimos 7 dias**, com linha do limite e tooltip ao passar o mouse
- Coluna de alertas recentes, com a recomendação de cada um e o botão "Marcar como lido"
- Notificação pop-up quando surge um alerta novo

**Simulação** (barra inferior)
- Iniciar/pausar o simulador (uma leitura de água e uma de energia a cada 4 segundos)
- **Simular vazamento de água** (8 L por leitura) e **simular sobrecarga de energia** (60 Wh por leitura); com o consumo normal, os limites não são atingidos numa demonstração de poucos minutos
- **Limpar dados de hoje**, para repetir a demonstração (o detector gera só um alerta de cada tipo por dia)

**Leituras**: tabela com as leituras gravadas, filtro por sensor e quantidade, e **exportação para CSV** (abre no Excel com acentos e vírgula decimal).

**Alertas**: histórico completo com recomendações, filtro "somente não lidos" e "marcar todos como lidos".

**Configurações** (salvas na coleção `configuracoes`): limites diários de água e energia, tarifas (R$/m³ e R$/kWh), geração de **histórico de demonstração** dos 6 dias anteriores e "apagar todos os dados".

**Tema claro/escuro** (botão no canto superior direito).

## Arquitetura

```
 ┌────────────────────────── ui (Swing) ───────────────────────────┐
 │ TelaPrincipal ─ TelaDashboard / TelaLeituras / TelaAlertas /    │
 │                 TelaConfiguracoes   + componentes (cards,       │
 │                 gráficos Graphics2D, ícones vetoriais, tema)    │
 └───────┬─────────────────────────────────────────────┬───────────┘
         │ SwingWorker (consultas fora da thread da tela)│
 ┌───────▼────────┐  ┌──────────────────┐  ┌───────────▼──────────┐
 │ servico         │  │ simulador        │  │ regras / recomendacao│
 │ DashboardServico│  │ SimuladorSensores│─▶│ DetectorDesperdicio  │
 └───────┬─────────┘  │ (thread própria) │  │ CalculadoraCusto     │
         │            └────────┬─────────┘  │ GeradorRecomendacao  │
         │                     │            └───────────┬──────────┘
 ┌───────▼─────────────────────▼────────────────────────▼──────────┐
 │ repositorio: Leitura / ConsumoDiario / Alerta / Recomendacao /   │
 │              Configuracao   (driver oficial mongodb-driver-sync) │
 └───────────────────────────────┬──────────────────────────────────┘
                                 ▼
          MongoDB Atlas: leituras · alertas · recomendacoes · configuracoes
```

- **A interface nunca consulta o banco direto na thread da tela**: um `javax.swing.Timer` dispara a cada 4 s e o `DashboardServico` roda num `SwingWorker`. A tela não trava esperando o MongoDB.
- **Histórico em uma única agregação**: `$match` → `$group` por `{sensorId, dia}` (com `$dateToString` no fuso de Brasília) → `$sum`. Antes eram 14 consultas por atualização. Ver `ConsumoDiarioRepositorio`.
- **Conversão objeto ↔ documento feita à mão** (`toDocument()`/`fromDocument()`), sem ORM: cada campo gravado no banco fica visível e explicável.
- **Gráficos e ícones com `Graphics2D` puro**, sem biblioteca externa de gráficos e sem imagens/emoji (que no Windows costumam virar quadradinhos).
- **FlatLaf** (tema moderno usado em IDEs como o IntelliJ) é a única dependência visual. Se faltar, o app cai para o tema padrão do Java e continua funcionando.

O modelo das coleções e a lista de operações do MongoDB usadas estão em [`docs/MODELO_DADOS_NOSQL.md`](../docs/MODELO_DADOS_NOSQL.md).

## Estrutura

```
java-app/src/main/java/com/sensecontrol/
├── Main.java                         # aplica o tema e abre a janela
├── config/                           # connection string + configuração em uso
├── conexao/ConexaoMongoDB.java       # MongoClient único + teste de conexão (ping)
├── modelo/                           # Leitura, Alerta, Recomendacao, Configuracao, Sensor, ConsumoDiario
├── repositorio/                      # acesso às coleções do MongoDB
├── servico/                          # DashboardServico: monta os dados do Painel
├── simulador/                        # SimuladorSensores + GeradorHistoricoDemo
├── regras/                           # DetectorDesperdicio, CalculadoraCusto
├── recomendacao/                     # GeradorRecomendacao
└── ui/
    ├── TelaPrincipal.java            # janela, menu lateral, cabeçalho, barra de simulação
    ├── telas/                        # Painel, Leituras, Alertas, Configurações
    ├── componentes/                  # cards, gráficos, ícones, notificação, botões
    └── tema/Tema.java                # cores (claro/escuro), fontes, formato pt-BR
```

## Como configurar o MongoDB Atlas (gratuito)

1. Criar conta em https://www.mongodb.com/cloud/atlas/register
2. Criar um cluster gratuito (opção **M0 Free**)
3. Em **Database Access**, criar um usuário com senha
4. Em **Network Access**, liberar o IP da sua máquina (ou `0.0.0.0/0` para fins acadêmicos, nunca num sistema real)
5. Em **Connect → Drivers**, copiar a connection string (começa com `mongodb+srv://`) e substituir `<password>` pela senha do passo 3

Depois, informe essa string de uma das duas formas:

- Variável de ambiente: `export SENSECONTROL_MONGO_URI="mongodb+srv://..."`
- Arquivo: copiar `config.properties.example` para `config.properties` (nesta pasta) e preencher `mongodb.uri`

`config.properties` está no `.gitignore`: nunca vai para o GitHub com a senha dentro.

## Como rodar

Pré-requisitos: JDK 21+ e Maven.

```bash
cd java-app
mvn test        # testes automatizados (não precisam de MongoDB)
mvn package     # gera o jar executável (com driver do MongoDB e FlatLaf inclusos)
java -jar target/sensecontrol-java.jar
```

## Roteiro de demonstração

1. **Preparar (antes de gravar):** em *Configurações*, clicar em **Gerar histórico dos últimos 6 dias**; depois, no rodapé, **Limpar dados de hoje**. O painel fica com histórico preenchido e o dia de hoje zerado.
2. **Iniciar simulação**: o status muda para "Ao vivo" e os gráficos de tempo real começam a se mover.
3. **Simular vazamento de água**: em ~20 a 30 s o card de água fica vermelho, a barra de hoje passa da linha do limite, aparece a notificação e o alerta com a recomendação "Verifique possíveis vazamentos".
4. (Opcional) **Simular sobrecarga de energia**: mesmo fluxo para energia.
5. **Marcar como lido**: o contador do menu diminui (`updateOne` no MongoDB).
6. Mostrar *Leituras* (filtro + exportar CSV), *Alertas* e *Configurações* (alterar um limite e salvar).
7. Abrir o MongoDB Atlas (*Browse Collections*) e mostrar as coleções `leituras`, `alertas`, `recomendacoes` e `configuracoes` com os documentos gravados.

## Testes automatizados

`mvn test` roda 23 testes de lógica pura, sem precisar de banco:

- conversão objeto ↔ documento (`LeituraTest`, `ConfiguracaoTest`)
- faixas do simulador, incluindo a garantia de que **o consumo normal não dispara alerta em 5 minutos** e de que **as anomalias disparam em menos de 30 s** (`SimuladorSensoresTest`)
- regra de desperdício e texto do alerta (`DetectorDesperdicioTest`)
- custo em reais (`CalculadoraCustoTest`)
- recomendação certa para cada tipo de alerta (`GeradorRecomendacaoTest`)
- histórico de demonstração sempre abaixo dos limites (`GeradorHistoricoDemoTest`)

## O que não foi implementado (por honestidade, não por esquecimento)

- **Autenticação/login** e cadastro de usuários: não há coleção `usuarios`.
- **Cadastro de sensores pela interface**: os dois sensores (água e energia) são fixos em `modelo/Sensor.java`.
- **Sensores físicos/MQTT**: as leituras são simuladas pela própria aplicação. A evolução natural é um ESP32 com sensor de fluxo (água) e sensor de corrente (energia) publicando via MQTT.
- **Testes de integração com um MongoDB real**: os testes cobrem a lógica que não depende de banco.
- **Tarifa real por faixas**: a estimativa usa uma tarifa única por unidade; contas reais têm faixas, taxas fixas e impostos.
