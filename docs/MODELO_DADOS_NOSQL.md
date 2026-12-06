# Modelo de dados (MongoDB) - versão Java

Documenta o modelo de dados da reescrita em Java/Swing/MongoDB (ver `docs/upx3-facens` e a exigência da disciplina). Mantém o mesmo propósito de cada entidade já descrito em `docs/BANCO_DE_DADOS.md` (modelo relacional da implementação anterior), traduzido para coleções de documentos - **sem chaves estrangeiras formais**, que é a diferença estrutural central entre os dois modelos.

**Estado atual:** `leituras`, `alertas`, `recomendacoes` e `configuracoes` estão implementadas (Etapas 1, 5 e 6 do `docs/ROADMAP_JAVA.md`). `usuarios`, `dispositivos` e `sensores` continuam só no desenho planejado abaixo - os dois sensores usados nesta entrega (água/energia) são fixos no código (`com.sensecontrol.modelo.Sensor`), não cadastrados dinamicamente. `consumo_diario` não existe como coleção própria: o consumo diário é calculado por agregação sobre `leituras` sob demanda (ver `com.sensecontrol.repositorio.ConsumoDiarioRepositorio` e a nota em `com.sensecontrol.modelo.ConsumoDiario`), simplificação adotada no lugar do UPSERT incremental descrito originalmente.

## Coleção `leituras` (implementada)

```json
{
  "_id": ObjectId("..."),
  "sensorId": 7,
  "tipo": "agua",
  "valor": 12.345,
  "unidadeMedida": "litros",
  "timestamp": ISODate("2026-10-09T14:00:00Z")
}
```

- `sensorId` é um número simples (não uma referência formal) - o vínculo com o sensor é só pelo valor, igual ao que era `sensor_id` (FK) no PostgreSQL, mas sem o banco garantir a integridade. Essa verificação, quando necessária, passa a ser responsabilidade da camada de repositório/serviço em Java.
- `valor` é `double` em vez de `DECIMAL(10,3)` - o MongoDB não tem um tipo decimal de ponto fixo tão direto quanto o SQL (existe `Decimal128`, mas adiciona complexidade de conversão em Java sem ganho relevante no volume de dados de um MVP acadêmico); ponto flutuante é aceitável aqui porque os valores não são somados em cascata sem controle (ver `consumo_diario` abaixo).
- Sem índice composto explícito nesta etapa (o volume de leituras de um MVP acadêmico não justifica); fica registrado como ajuste natural quando `listarPorSensor` for usada com volume maior (`db.leituras.createIndex({ sensorId: 1, timestamp: -1 })`, equivalente ao índice que existia no PostgreSQL).

## Coleção `alertas` (implementada)

```json
{
  "_id": ObjectId("..."),
  "sensorId": 1,
  "tipo": "consumo_agua_acima_do_normal",
  "descricao": "Consumo de água hoje (52,3 litros) está acima do limite diário de 40 litros - possível vazamento.",
  "nivelSeveridade": "alto",
  "lido": false,
  "criadoEm": ISODate("2026-10-30T18:00:00Z")
}
```

`tipo` pode ser `consumo_agua_acima_do_normal` (possível vazamento) ou `consumo_energia_acima_do_normal` (aparelho ligado sem necessidade). O campo `lido` é alterado pelo botão "Marcar como lido" com `updateOne` + `$set` (só esse campo muda; o resto do documento não é regravado).

Sem `usuarioId` nesta entrega - como não existe coleção `usuarios` nem tela de login, o alerta é só por sensor. `nivelSeveridade` é validado na aplicação (`Alerta.NIVEL_BAIXO/MEDIO/ALTO`), não no banco (MongoDB não tem `CHECK` nativo).

## Coleção `recomendacoes` (implementada)

```json
{
  "_id": ObjectId("..."),
  "alertaId": "6720...",
  "titulo": "Verifique possíveis vazamentos",
  "descricao": "O consumo de água de hoje está bem acima do normal...",
  "criadoEm": ISODate("2026-10-30T18:00:00Z")
}
```

Vinculada ao alerta que a gerou (`alertaId`), não a um usuário - mesma razão do item acima. `GeradorRecomendacao` decide o texto por `tipo` de alerta, de forma fixa e explicável (sem Machine Learning, fora do escopo do MVP).

## Coleção `configuracoes` (implementada)

```json
{
  "_id": "sistema",
  "limiteAguaLitrosDia": 40.0,
  "limiteEnergiaWhDia": 500.0,
  "tarifaAguaReaisM3": 12.0,
  "tarifaEnergiaReaisKwh": 0.90,
  "atualizadoEm": ISODate("2026-12-06T18:00:00Z")
}
```

Um único documento com `_id` fixo (`"sistema"`) - padrão comum de "documento de configuração" em bancos de documentos. É gravado com `replaceOne(..., upsert: true)`: cria se não existir, substitui se existir, sem "INSERT ou UPDATE" separados. Campos ausentes (ex.: um documento de uma versão antiga) caem no valor padrão ao ler (`Configuracao.fromDocument`), então adicionar um campo novo não exige migração - diferente de um `ALTER TABLE` no modelo relacional.

## Operações do MongoDB usadas pela aplicação

| Operação | Onde | Para quê |
|---|---|---|
| `insertMany` | `LeituraRepositorio.inserirVarias` | Simulador grava água + energia numa única ida ao banco; gerador de histórico grava ~288 leituras de uma vez |
| `aggregate` (`$match` + `$group` + `$dateToString` + `$sum`) | `ConsumoDiarioRepositorio.historicoPorSensor` | Consumo por sensor e por dia (fuso de Brasília) em **uma** consulta |
| `find` + `sort` + `limit` | `LeituraRepositorio.listarRecentes`, `AlertaRepositorio.listar` | Gráfico em tempo real, tabela de leituras, lista de alertas |
| `find` com `$in` | `RecomendacaoRepositorio.buscarPorAlertas` | Recomendações de vários alertas numa consulta só |
| `countDocuments` | `AlertaRepositorio.contarNaoLidos` | Contador de alertas no menu e no card |
| `updateOne` / `updateMany` + `$set` | `AlertaRepositorio.marcarComoLido` / `marcarTodosComoLidos` | Marcar alertas como lidos |
| `replaceOne` com upsert | `ConfiguracaoRepositorio.salvar` | Salvar limites e tarifas |
| `deleteMany` | repositórios (`excluirDoDia`, `excluirTodas`...) | "Limpar dados de hoje" e "Apagar todos os dados" |

## Coleções planejadas (ainda não implementadas)

| Coleção | Campos principais | Diferença em relação à tabela SQL equivalente |
|---|---|---|
| `usuarios` | `_id`, `nome`, `email`, `senhaHash`, `perfil` | `perfil` (`comum`/`tecnico`/`admin`) valida na aplicação, não no banco |
| `dispositivos` | `_id`, `localId`, `nome`, `identificadorMac`, `status` | Unicidade de `identificadorMac` precisaria de índice único, já que não existe `UNIQUE` declarativo como no SQL |
| `sensores` | `_id`, `dispositivoId`, `tipo`, `unidadeMedida` | Cadastro dinâmico de sensores - nesta entrega os sensores são fixos no código (`Sensor.java`) |

`consumo_diario` deixou de estar nesta lista: a decisão final (ver abaixo) foi não manter essa coleção, calculando o total por agregação sob demanda.

## Por que não usar sub-documentos embutidos (ex.: sensores dentro do documento do dispositivo)

Seria possível, e é um padrão comum em MongoDB, embutir `sensores` dentro de `dispositivos` (um documento por dispositivo, com a lista de sensores dentro). Não foi essa a escolha, por dois motivos concretos para este projeto: `leituras` cresce continuamente e rápido (um documento a cada poucos segundos, por sensor) - embutir isso dentro do documento do dispositivo faria esse documento crescer sem limite, o que o MongoDB trata mal (limite de 16 MB por documento, além de piorar toda escrita no dispositivo); e manter cada entidade em sua própria coleção, com o mesmo formato "plano" que o modelo relacional já tinha, deixa mais fácil explicar a migração numa apresentação - cada tabela antiga virou uma coleção nova, sem reorganizar o relacionamento entre elas.

## Consistência: por que não existe mais uma coleção `consumo_diario` separada

O desenho original (e o PostgreSQL da stack anterior) mantinha um total diário pré-calculado, atualizado a cada leitura na mesma transação. Essa entrega simplificou isso: `ConsumoDiarioRepositorio.historicoPorSensor()` soma `leituras` por agregação (`$match` + `$group`/`$sum`, agrupando por sensor e por dia com `$dateToString` no fuso de Brasília) a cada consulta, em vez de manter um total incremental. Isso elimina de vez o problema de inconsistência entre `leituras` e um total separado (não existe segunda escrita para falhar) - o custo é uma consulta de agregação a mais a cada atualização da tela, imperceptível no volume de uma demonstração acadêmica. Se o volume de leituras crescesse muito (produção real, não é o caso aqui), valeria voltar ao total incremental para não recalcular a soma inteira do dia a cada consulta.
