# SenseControl - Aplicacao Java (Swing + MongoDB)

Reescrita do SenseControl como aplicacao desktop unica, por exigencia da disciplina: **Java com interface Swing** e **banco de dados nao relacional (MongoDB)**, sem API/backend separado. Substitui a stack anterior (Node.js/Express/React/PostgreSQL/MQTT), que permanece no repositorio (`backend/`, `frontend/`, `iot/`, `database/`) como a primeira versao implementada - ver nota no README principal.

**Estado desta entrega: fluxo completo e demonstravel de ponta a ponta** - simulador gerando leituras, tela mostrando consumo e historico em tempo real, e detector de desperdicio gerando alerta + recomendacao quando o modo "vazamento" e ativado. Autenticacao e testes de integracao com banco real ficaram fora (ver "O que nao foi implementado" no fim deste documento, por honestidade - evita prometer algo que nao esta aqui).

## Por que essas escolhas dentro da nova exigencia

- **MongoDB em vez de outro NoSQL:** driver oficial maduro para Java, documentacao abundante, e e a opcao que qualquer banca de ADS reconhece sem ambiguidade como "banco nao relacional".
- **MongoDB Atlas (nuvem) em vez de MongoDB local:** evita depender de instalar/rodar um servidor de banco na maquina - o mesmo problema de virtualizacao bloqueada que forcou o uso do GitHub Codespaces na stack anterior nao se repete aqui, porque o Atlas tem camada gratuita (M0) e so exige uma connection string.
- **Sem MQTT/broker:** a aplicacao gera e grava as leituras simuladas diretamente no MongoDB (`SimuladorSensores`, numa thread em segundo plano). Reduz peca movel; reintroduzir MQTT (Eclipse Paho) fica registrado como evolucao possivel, nao como requisito desta entrega.
- **Sem framework de ORM/mapeamento automatico:** a conversao entre objeto Java e documento MongoDB e feita a mao (`toDocument()`/`fromDocument()` em cada classe de modelo) - mais linhas de codigo, mas cada campo gravado no banco e visivel e explicavel, sem "magica" de biblioteca.
- **Sem biblioteca de grafico (ex. JFreeChart):** o historico diario e desenhado com `Graphics2D` puro (`HistoricoPanel`) - menos uma dependencia externa para falhar perto da apresentacao.
- **FlatLaf para o tema visual, apesar da regra acima:** depois que o usuario confirmou rodando de verdade que `mvn test`/`mvn package` resolvem dependencias do Maven Central sem problema no ambiente dele (Codespaces/maquina local), o calculo de risco mudou - então uma unica dependencia leve e bem estabelecida (usada em IDEs como o IntelliJ) para resolver "a tela do Swing parece datada" valeu a pena. Troca so a aparencia dos componentes padrao (botao, checkbox, campo, borda) - a logica nao muda em nada. Se a dependencia falhar ao baixar por qualquer motivo, a aplicacao cai para o tema padrao do Java automaticamente (ver `Main.aplicarTemaVisual`), nunca quebra.
- **Consumo diario por agregacao, nao por colecao separada:** ver o comentario em `modelo/ConsumoDiario.java` - simplificacao deliberada em relacao ao desenho inicial, adequada ao volume de uma demonstracao academica.

## Estrutura

```
java-app/
├── pom.xml
├── config.properties.example          # copiar para config.properties e preencher
└── src/
    ├── main/java/com/sensecontrol/
    │   ├── Main.java                              # ponto de entrada
    │   ├── config/ConfiguracaoMongo.java          # le a connection string (env var ou arquivo)
    │   ├── conexao/ConexaoMongoDB.java             # MongoClient compartilhado + teste de conexao
    │   ├── modelo/
    │   │   ├── Sensor.java                         # os 2 sensores fixos desta entrega (agua/energia)
    │   │   ├── Leitura.java                        # leitura de sensor + conversao para Document
    │   │   ├── ConsumoDiario.java                  # resultado de agregacao (data + total)
    │   │   ├── Alerta.java                         # alerta de desperdicio
    │   │   └── Recomendacao.java                   # recomendacao gerada a partir de um alerta
    │   ├── repositorio/
    │   │   ├── LeituraRepositorio.java             # colecao "leituras"
    │   │   ├── ConsumoDiarioRepositorio.java       # agregacao de consumo diario/historico
    │   │   ├── AlertaRepositorio.java               # colecao "alertas"
    │   │   └── RecomendacaoRepositorio.java        # colecao "recomendacoes"
    │   ├── simulador/SimuladorSensores.java        # gera leituras periodicamente (Etapa 2)
    │   ├── regras/DetectorDesperdicio.java         # regra de alerta de consumo de agua (Etapa 5)
    │   ├── recomendacao/GeradorRecomendacao.java   # texto da recomendacao por tipo de alerta (Etapa 6)
    │   └── ui/
    │       ├── TelaPrincipal.java                  # janela principal, orquestra tudo
    │       ├── ConsumoTilePanel.java                # tile de consumo do dia / ultima leitura
    │       ├── HistoricoPanel.java                  # grafico de barras do historico diario
    │       └── PainelAlertas.java                   # lista de alertas + recomendacoes
    └── test/java/com/sensecontrol/
        ├── modelo/LeituraTest.java                 # conversao objeto/documento (sem banco)
        ├── simulador/SimuladorSensoresTest.java     # faixas de valor simulado (sem banco)
        ├── regras/DetectorDesperdicioTest.java      # regra de desperdicio (sem banco)
        └── recomendacao/GeradorRecomendacaoTest.java # alerta de agua gera a recomendacao de vazamento
```

## Como configurar o MongoDB Atlas (gratuito)

1. Criar conta em https://www.mongodb.com/cloud/atlas/register
2. Criar um cluster gratuito (opcao **M0 Free**)
3. Em **Database Access**, criar um usuario com senha
4. Em **Network Access**, liberar o IP da sua maquina (ou `0.0.0.0/0` para fins academicos - nunca em um sistema real)
5. Em **Connect → Drivers**, copiar a connection string (comeca com `mongodb+srv://`) e substituir `<password>` pela senha do passo 3

Depois, escolha uma das duas formas de informar essa string para a aplicacao:

- Variavel de ambiente: `export SENSECONTROL_MONGO_URI="mongodb+srv://..."`
- Arquivo: copiar `config.properties.example` para `config.properties` (mesma pasta) e preencher `mongodb.uri`

`config.properties` esta no `.gitignore` - nunca vai pro GitHub com a senha dentro.

## Como rodar

Pre-requisitos: JDK 21+ e Maven (ambos ja presentes no GitHub Codespaces do projeto; localmente, confirme com `java -version` e `mvn -version`).

```bash
cd java-app

# compila e roda os testes (nao precisa de MongoDB configurado - ver a secao de testes abaixo)
mvn test

# gera o jar executavel (com o driver do MongoDB incluso)
mvn package

# roda a aplicacao (precisa da connection string configurada - ver secao acima)
java -jar target/sensecontrol-java.jar
```

**Nota sobre verificacao, com honestidade:** o ambiente usado para montar este modulo bloqueia acesso ao Maven Central por politica de rede do sandbox, entao nao foi possivel rodar `mvn test`/`mvn package` aqui para confirmar a compilacao de ponta a ponta. Todo o codigo foi revisado linha a linha contra a API do driver do MongoDB (`mongodb-driver-sync` 5.2.1) e do JUnit 5, e a estrutura de chaves/classes foi conferida de novo nesta entrega - mas o primeiro `mvn test` real precisa ser rodado por quem for continuar (Codespaces ou maquina local), **antes** de apresentar ao professor. Se aparecer algum erro de compilacao, me mande a mensagem completa que eu corrijo - e se for erro de versao de dependencia no Maven Central, veja https://mvnrepository.com/artifact/org.mongodb/mongodb-driver-sync e ajuste a versao no `pom.xml`.

## Roteiro de demonstracao sugerido

0. **Antes de gravar:** clicar em **"Limpar dados de hoje"** (confirma a pergunta). Isso apaga do MongoDB as leituras, alertas e recomendacoes de *hoje* - necessario porque o detector so gera **um alerta por dia**; sem limpar, uma segunda demonstracao no mesmo dia nao mostra o alerta aparecendo. Dias anteriores nao sao afetados (o grafico de historico continua com eles).
1. Abrir a aplicacao (`java -jar target/sensecontrol-java.jar`) - a tela mostra "Conectado ao MongoDB" e os tiles de agua/energia; o card de agua mostra o **limite diario de 40 litros**.
2. Clicar em **"Iniciar simulação"** - a cada ~4 segundos uma leitura nova de agua e uma de energia sao geradas e gravadas no MongoDB.
3. Esperar um ciclo de atualizacao (ate 5 segundos) - os tiles e os graficos de historico comecam a preencher com os valores reais gravados no banco. Em modo normal, a agua gera ~0,05 a 0,40 L por leitura: o limite nao e atingido em uma demonstracao de poucos minutos.
4. Marcar a caixa **"Simular vazamento de agua"** - o simulador passa a gravar 8 L por leitura. Em ~20-30 segundos o consumo do dia passa de 40 litros (`DetectorDesperdicio.LIMITE_AGUA_LITROS_POR_DIA`): o card de agua fica **vermelho** ("Acima do limite diario") e o alerta aparece no painel da direita, junto com a recomendacao "Verifique possiveis vazamentos".
5. Abrir o MongoDB Atlas (aba "Browse Collections" do cluster) e mostrar as colecoes `leituras`, `alertas` e `recomendacoes` sendo preenchidas - evidencia visual de que e o MongoDB real recebendo os dados, nao algo simulado so na tela.

## Correcoes da revisao de dezembro/2026

- **Recomendacao especifica nunca aparecia (bug):** o detector gravava o alerta com tipo `consumo_agua_acima_do_normal`, mas o `GeradorRecomendacao` procurava `consumo_acima_do_normal` - strings diferentes, entao sempre caia na recomendacao generica. Agora os dois usam a mesma constante (`Alerta.TIPO_CONSUMO_AGUA_ACIMA_DO_NORMAL`) e ha um teste (`GeradorRecomendacaoTest`) cobrindo isso.
- **Unidade de energia errada (bug):** o sensor de energia era exibido em `kWh`, mas o simulador gera valores em Wh (80 a 350 por leitura) - a tela mostrava milhares de "kWh". Unidade corrigida para `Wh`.
- **Alerta disparava sem vazamento:** com a faixa normal antiga (0,3 a 2,5 L a cada 4 s) o limite de 40 L era atingido em ~2 minutos so com consumo normal. Faixa reduzida para 0,05 a 0,40 L, com teste garantindo que 5 minutos de consumo normal (pior caso) nao passam do limite.
- **Botao "Limpar dados de hoje"** e **destaque do limite no card de agua**, para a demonstracao poder ser repetida e o alerta ficar evidente na tela.

## O que esta pronto nesta entrega

- **Etapa 1 - Projeto Java + MongoDB.** `pom.xml`, conexao, teste ativo de conectividade.
- **Etapa 2 - Simulador de sensores.** `SimuladorSensores` gera leituras de agua/energia periodicamente numa thread de fundo, com modo de anomalia (vazamento) controlavel pela interface.
- **Etapa 3 - Tela de consumo.** Tiles de agua/energia (`ConsumoTilePanel`) com consumo do dia e ultima leitura, atualizando por polling (`javax.swing.Timer`, a cada 5s).
- **Etapa 4 - Grafico de historico.** `HistoricoPanel` desenha o consumo diario dos ultimos 7 dias por sensor.
- **Etapa 5 - Deteccao de desperdicio.** `DetectorDesperdicio` gera um alerta quando o consumo de agua do dia passa do limite esperado, sem repetir o mesmo alerta no mesmo dia.
- **Etapa 6 - Recomendacoes.** `GeradorRecomendacao` cria uma recomendacao textual a partir de cada alerta, exibida junto dele.
- **Testes automatizados** da logica pura (conversao objeto/documento, faixas de geracao simulada, regra de desperdicio, escolha da recomendacao) - nenhum deles depende de um MongoDB real rodando.
- **Empacotamento** - `mvn package` ja gera um jar executavel unico, com o driver do MongoDB incluso (`maven-shade-plugin`, configurado desde a Etapa 1).

## O que não foi implementado (por honestidade, não por esquecimento)

- **Etapa 7 - Autenticação/login.** Não há tela de login nem coleção `usuarios` - os dois sensores e o fluxo de dados são fixos nesta entrega. Não é necessário para demonstrar o conceito ao professor, mas é código que ainda falta se a disciplina exigir login especificamente.
- **Cadastro de usuários/dispositivos/sensores pela interface.** Os sensores são fixos no código (`modelo/Sensor.java`) - não existe tela para cadastrar um sensor novo.
- **Testes de integração com MongoDB real.** Os testes automatizados cobrem só lógica que não depende de banco. Testar o caminho completo (inserir e ler de um MongoDB de verdade) ainda não foi escrito.
- **Swagger/documentação de API.** Não se aplica a esta versão - não existe API HTTP, a aplicação é um cliente único (o mesmo já estava registrado em `docs/ROADMAP_JAVA.md`).
- **MQTT.** Ver a justificativa acima - decisão deliberada, não pendência esquecida.

Se o professor perguntar especificamente sobre algum desses pontos, a resposta honesta é: "está no roadmap como próximo passo, mas não era necessário para demonstrar o fluxo principal (sensor → banco → tela → alerta) que é o núcleo do projeto."
