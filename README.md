# SenseControl

Sistema inteligente de monitoramento e controle para o consumo consciente de água e energia elétrica, desenvolvido como projeto acadêmico da disciplina UPX 3 (Usina de Projetos Experimentais) - Curso de Análise e Desenvolvimento de Sistemas, FACENS.

## O problema

Hoje, o consumidor comum só percebe quanto gastou de água e energia quando a conta chega no fim do mês, sem visibilidade em tempo real do consumo e sem entender qual comportamento causou o aumento do gasto. Isso dificulta identificar a tempo desperdícios como vazamentos ou equipamentos ligados sem necessidade.

## O que o SenseControl faz

Monitora, em tempo real, o consumo de água e de energia elétrica de uma residência ou pequeno estabelecimento a partir de sensores (físicos ou simulados), apresenta esses dados em um dashboard, identifica padrões e possíveis desperdícios por meio de regras simples e explicáveis, gera alertas e recomenda ações para reduzir consumo e custo.

## Mudança de stack (exigência da disciplina)

A partir da Etapa 1 da versão Java (ver `docs/ROADMAP_JAVA.md`), o projeto está sendo reescrito como uma aplicação desktop única em **Java com interface Swing**, usando **MongoDB (banco não relacional)** no lugar do PostgreSQL - exigência da disciplina, sem API/backend separado. A implementação anterior (`backend/`, `frontend/`, `iot/`, `database/`), em Node.js/Express/React/PostgreSQL/MQTT, **permanece no repositório** como a primeira versão implementada (Etapas 1-4, concluídas e funcionando) e continua documentada normalmente abaixo - não foi descartada, só deixou de ser a stack seguida a partir daqui. A versão atual está em `java-app/`.

## Documentação

- [`docs/ARQUITETURA.md`](docs/ARQUITETURA.md) - arquitetura da solução, diagrama e papel de cada componente.
- [`docs/DECISOES_DE_TECNOLOGIA.md`](docs/DECISOES_DE_TECNOLOGIA.md) - stack escolhida e comparação com as alternativas consideradas.
- [`docs/BANCO_DE_DADOS.md`](docs/BANCO_DE_DADOS.md) - modelo de dados completo.
- [`docs/ROADMAP.md`](docs/ROADMAP.md) - ordem de implementação por etapas e prioridades do MVP (stack anterior, Etapas 1-4, concluída).
- [`docs/ROADMAP_JAVA.md`](docs/ROADMAP_JAVA.md) - roadmap da versão atual (Java/Swing/MongoDB), seguido a partir de agora.
- [`docs/MODELO_DADOS_NOSQL.md`](docs/MODELO_DADOS_NOSQL.md) - modelo de dados da versão Java (coleções MongoDB).
- [`docs/COMO_RODAR.md`](docs/COMO_RODAR.md) - passo a passo de execução da stack anterior (atualizado a cada etapa concluída até a Etapa 4).
- [`java-app/README.md`](java-app/README.md) - passo a passo de execução da versão Java atual.

A documentação técnica completa original do produto (requisitos, casos de uso, UML, backlog detalhado) foi elaborada separadamente pelo grupo e serviu de base para todos os documentos acima.

## Estrutura do repositório

```
sensecontrol/
├── java-app/         # Versão atual: aplicação Java (Swing + MongoDB) - a partir da Etapa 1 (nova)
├── backend/          # Stack anterior - API REST (Node.js/TypeScript/Express), Etapa 2
├── frontend/         # Stack anterior - Dashboard web (React/TypeScript/Vite), Etapa 4
├── iot/              # Stack anterior - broker MQTT e simulador de sensores, Etapa 3
├── database/         # Stack anterior - migrations SQL do schema + dados de demonstração
├── docs/             # Documentação de arquitetura, decisões técnicas, banco de dados e roadmap
├── docker-compose.yml
├── .env.example
└── LICENSE
```

## Status do projeto

**Trabalho acadêmico em desenvolvimento.** Este repositório está sendo construído em etapas, cada uma implementada, testada e documentada antes de avançar para a próxima.

### Versão atual (Java/Swing/MongoDB) - veja `docs/ROADMAP_JAVA.md`

- [x] Etapa 1 - Projeto Java + conexão com MongoDB, modelagem da coleção `leituras`.
- [x] Etapa 2 - Simulador de sensores (água/energia, com modo de vazamento).
- [x] Etapa 3 - Tela de consumo (tiles de água/energia).
- [x] Etapa 4 - Gráfico de histórico diário.
- [x] Etapa 5 - Detecção de desperdício e alertas.
- [x] Etapa 6 - Recomendações.
- [ ] Etapa 7 - Autenticação (não implementada - ver `java-app/README.md`).
- [~] Etapa 8 - Testes automatizados (lógica pura cobrida; testes de integração com banco real ainda não).
- [x] Etapa 9 - Empacotamento final (jar executável único).
- [x] Etapa 10 - Interface completa: menu lateral com Painel, Leituras (tabela + CSV), Alertas e Configurações; tema claro/escuro; alertas também de energia; custo estimado em R$; configurações salvas no MongoDB.

Fluxo demonstrável de ponta a ponta nesta entrega: simulador gera leituras → MongoDB grava → tela mostra consumo/histórico → modo de vazamento gera alerta + recomendação. Roteiro de demonstração completo em `java-app/README.md`.

### Stack anterior (Node.js/React/PostgreSQL) - concluída até a Etapa 4, veja `docs/ROADMAP.md`

- [x] Etapa 1 - Estrutura do repositório, Docker Compose (banco de dados + broker MQTT), schema do banco e dados de demonstração.
- [x] Etapa 2 - Backend: API de cadastros e leituras.
- [x] Etapa 3 - Simulador IoT + ingestão via MQTT.
- [x] Etapa 4 - Dashboard.
- Etapas 5-9 não foram implementadas nesta stack - o projeto migrou para Java/MongoDB antes de chegar nelas (ver "Mudança de stack" acima).

## Como rodar (estado atual)

- **Versão Java (atual):** veja [`java-app/README.md`](java-app/README.md).
- **Stack anterior (Node/React/PostgreSQL, Etapas 1-4):** veja [`docs/COMO_RODAR.md`](docs/COMO_RODAR.md) - já é possível subir o banco de dados, a API REST, o simulador de sensores IoT publicando leituras via MQTT (incluindo um modo que simula um possível vazamento) e o dashboard web mostrando consumo atual e histórico de água/energia, atualizando ao vivo conforme novas leituras chegam.

## Equipe

Curso de Análise e Desenvolvimento de Sistemas - FACENS - UPX 3

- Gudryan (líder do grupo)
- William Consorte de Almeida
- Arieli Leopisi Rodrigues de Oliveira
- Bernard Motta Rosa
- Lydia Alves de Souza
- Nathaly Marsura

## Licença

Distribuído sob a licença MIT (veja [`LICENSE`](LICENSE)) - trabalho acadêmico, sem fins comerciais.
