# Roadmap de implementação - SenseControl (versão Java)

Substitui `docs/ROADMAP.md` como guia das próximas etapas, a partir da exigência da disciplina de reescrever o projeto em Java (Swing) com banco de dados não relacional (MongoDB). `docs/ROADMAP.md` continua existindo, sem alterações, como registro de como as Etapas 1-4 foram implementadas na stack anterior (Node.js/Express/React/PostgreSQL/MQTT) - não é mais o roadmap seguido a partir de agora.

Mesmo ciclo de sempre (analisar → planejar → implementar → testar → corrigir → documentar → próxima etapa), uma etapa por vez.

## Etapas

1. **[x] Etapa 1 - Projeto Java + conexão com MongoDB.** Projeto Maven (`java-app/`), driver oficial do MongoDB, utilitário de conexão com teste ativo de conectividade, modelagem da coleção `leituras` (ver `docs/MODELO_DADOS_NOSQL.md`).
2. **[x] Etapa 2 - Simulador de sensores (Prioridade 1).** `SimuladorSensores`: thread periódica que gera leituras plausíveis de água/energia (incluindo um modo de anomalia/vazamento) e grava direto na coleção `leituras`. Sem MQTT - ver justificativa em `java-app/README.md`.
3. **[x] Etapa 3 - Tela de consumo (Prioridade 1).** Tiles de consumo do dia e última leitura de água/energia (`ConsumoTilePanel`), atualizando por polling (`javax.swing.Timer`, 5s).
4. **[x] Etapa 4 - Gráfico de histórico (Prioridade 1).** `HistoricoPanel` - gráfico de barras do consumo diário desenhado com `Graphics2D` puro (sem JFreeChart - decisão revista para reduzir dependências externas antes de uma apresentação).
5. **[x] Etapa 5 - Detecção de desperdício e alertas (Prioridade 2).** `DetectorDesperdicio` - mesma regra conceitual já definida na documentação técnica original (consumo de água constante acima do limite esperado), gravada na coleção `alertas`.
6. **[x] Etapa 6 - Recomendações (Prioridade 2).** `GeradorRecomendacao` - coleção `recomendacoes`, gerada a partir de cada alerta.
7. **[ ] Etapa 7 - Autenticação (Prioridade 2).** Não implementada nesta entrega - não há tela de login nem coleção `usuarios`; os sensores são fixos no código. Ver `java-app/README.md`, seção "O que não foi implementado".
8. **[~] Etapa 8 - Testes automatizados (Prioridade 2).** Implementados os testes de lógica pura, sem depender de banco (`LeituraTest`, `SimuladorSensoresTest`, `DetectorDesperdicioTest`). Testes de integração com um MongoDB real ainda não foram escritos. Sem Swagger nesta versão - não existe API HTTP para documentar, já que a aplicação é um cliente único.
9. **[x] Etapa 9 - Empacotamento final.** Jar executável único (`mvn package`, `maven-shade-plugin` já inclui o driver do MongoDB) e roteiro de demonstração documentado em `java-app/README.md`.

Legenda: `[x]` concluído, `[~]` parcialmente concluído, `[ ]` não iniciado.

## O que foi reaproveitado da stack anterior

A ideia do produto, o modelo de dados conceitual (quais entidades existem e como se relacionam) e a documentação já escrita para o relatório da disciplina continuam valendo - só a implementação troca. O simulador de sensores (Etapa 2 aqui) reaproveita a mesma lógica de geração de leituras plausíveis que o simulador Node.js já tinha, só trocando a linguagem e removendo o MQTT no meio do caminho.

## Risco de prazo

Esta é uma reescrita completa de duas camadas (interface e persistência), não um ajuste - o tempo já investido nas Etapas 1-4 da stack anterior não é diretamente reaproveitável em código, só em conceito. Se o prazo apertar, o corte de escopo segue a mesma lógica do roadmap anterior: as etapas de Prioridade 2 (5 a 8) cedem antes de qualquer etapa de Prioridade 1 (2 a 4) ser comprometida, porque são elas que sustentam o roteiro de demonstração central (tela abre → simulador gera leituras → números e gráfico atualizam na tela).
