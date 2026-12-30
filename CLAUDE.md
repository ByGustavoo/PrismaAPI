# PrismaAPI

## O que é

API REST do PrismaWeb, em Spring Boot. Concentra as regras de negócio, a persistência em
PostgreSQL e os endpoints consumidos pela aplicação web. O contrato é o que o PrismaWeb consome: as
rotas em `src/api/rotasApi.ts` e os tipos em `src/types/dto/` de lá; deste lado, cada endpoint se
documenta no `*Docs` (Swagger) e no `collection.json`. Mudou comportamento aqui, muda lá no mesmo
trabalho. Quando o PrismaWeb passa a depender de algo que esta API ainda não tem, a pendência fica num
`API_CONTRACT.md` na raiz de lá, que só existe até ela ser implementada.

## Tipo

Backend / API — release: branch + Pull Request (`origin`: `ByGustavoo/PrismaAPI`).

## Stack

- Java 25 (toolchain declarada em `build.gradle.kts`)
- Spring Boot 4.1.1, Gradle com Kotlin DSL
- PostgreSQL + Flyway (`spring-boot-starter-flyway`, `flyway-database-postgresql`)
- Spring Data JPA, Spring Web MVC, Jackson 3 (`tools.jackson`)
- MapStruct 1.6.3 + Lombok (com `lombok-mapstruct-binding`)
- Log4j2 — Logback e `spring-boot-starter-logging` são **excluídos** em
  `configurations.configureEach`; não reintroduza dependências que os tragam de volta
- Springdoc OpenAPI 3.1.0 (Swagger UI)
- JUnit 5 + `spring-boot-starter-test` e os starters de teste por módulo do Spring Boot 4
  (`flyway-test`, `webmvc-test`, `data-jpa-test`); cobertura via JaCoCo
- Docker (build em dois estágios) e GitHub Actions (build no PR; imagem, tag e Release no merge para `main`)

## Estrutura

```
src/main/java/br/com/prismaapi/
  PrismaAPIApplication.java
  config/          CorsConfig (origens por propriedade), DataBaseConfig, JacksonConfig, RedisConfig;
                   cache/ com as anotações compostas de limpeza (LimparCachesDeLancamento, ...DeFatura etc.)
  controller/      um pacote por recurso: <Recurso>Controller + <Recurso>Docs (mapeamento e OpenAPI)
  enums/           enums do domínio, só com as constantes (sem `descricao`, que nenhum código lia);
                   campo só quando é usado, como `prioridade` em SeveridadeAviso e o rótulo de MesDoAno
  exceptions/      uma RuntimeException por falha de negócio, dto/ e handler/GlobalExceptionHandler
  model/dto/       DTOs de entrada (`<Nome>RequestDTO`) e saída (`<Nome>ResponseDTO`), e projeções por
                   recurso; registro que só circula entre services não leva o sufixo DTO
  model/entity/    entidades JPA
  model/mapper/    mappers MapStruct; texto/TextoMapper expõe o textoOuNulo como @Named("textoOuNulo"),
                   e é por ele que campo de texto opcional em branco vira null. Entidade montada a partir
                   de DTO ou de outra entidade (o lançamento do pagamento de parcela, da recorrente e da
                   transferência do investimento, as movimentações do cadastro) sai de um método de mapper,
                   não de uma sequência de setters no service
  repository/      repositórios Spring Data, Specifications e BuscaSemAcento (busca com unaccent)
  service/         regras de negócio e cálculos (faturas, saldo, previsão, dashboard, relatórios, avisos);
                   cada método faz uma coisa, e o público só encadeia passos com nome
  util/            ValorUtil (dinheiro, fracao, somar, somarEmReais, zeroSeNulo), TextoUtil (textoOuNulo,
                   normalizar, ORDEM_ALFABETICA e PT_BR) e SaldoUtil (movimentar o saldo da conta e o do vale): helper que mais de
                   um service usa mora aqui, não copiado
src/main/resources/
  application.yaml config base + perfis dev, prod e test
  banner.txt       banner do start, com ${build.version} e ${build.data}
  log4j2.xml       console em dev, arquivo rotativo em /app/logs em prod
  db/migration/    V1.0__CreateTables.sql (o esquema inteiro) e V1.1__InsertDadosIniciais.sql (as 18
                   categorias e a linha de preferências dos avisos)
.run/              run configurations do IntelliJ (ignoradas pelo Git)
.github/workflows/ workflow.yml (build no PR) e release.yml (imagem, tag e Release no merge para main)
Dockerfile         build em dois estágios: gradle:jdk25 compila, eclipse-temurin:25-jre executa
docker-compose-postgres.yml   PostgreSQL 18 local na 5432 e Redis na 6379
docker-compose-prismaapi.yml  a imagem do Docker Hub na 9027, variáveis vindas do .env
src/test/java/br/com/prismaapi/
  config/          AbstractTest, AbstractControllerTest e TestDataBaseConfig (datasource dos testes)
  controller/      um pacote por recurso: <Recurso>ControllerTest, um teste por endpoint
  service/         um pacote por service: <Recurso>ServiceTest, um teste por método público
  repository/      um pacote por repositório, espelhando o main: <Recurso>RepositoryTest
src/test/resources/
  db/test/         V1.2__PopularBanco.sql, dados de exemplo aplicados só no perfil test
```

São 20 recursos sob `/v1`, com 69 endpoints no total: `agenda`, `avisos`, `cartoes`, `categorias`,
`compras-parceladas`, `contas`, `dashboard`, `faturas`, `investimentos`,
`lancamentos`, `limite-gastos`, `metas`, `orcamentos`, `previsao`, `recorrentes`, `relatorios`, `retrospectivas`, `simulacoes`, `sistema` e `telas`. O
esquema tem 17 tabelas, todas em `prisma`.

## Comandos

| Objetivo | Comando |
|---|---|
| Rodar em dev (porta 9017) | `./gradlew bootRun --args="--spring.profiles.active=dev"` |
| Rodar em prod (porta 9027) | `./gradlew bootRun --args="--spring.profiles.active=prod"` |
| Compilar | `./gradlew classes` |
| Testes + relatório JaCoCo | `./gradlew test` |
| Build sem testes | `./gradlew clean build -x test` |

Com a aplicação rodando em dev, o `spring-boot-devtools` está no classpath: `./gradlew classes`
recompila em poucos segundos, o contexto reinicia sozinho e migrações novas são aplicadas no
restart. É o caminho mais curto para validar uma mudança contra o PrismaWeb.

`tasks.test` é `finalizedBy(jacocoTestReport)`, então `./gradlew test` sempre gera o
relatório HTML em `build/reports/jacoco`.

## Perfis e ambiente

- `dev` — porta 9017, `format_sql` ligado, `org.hibernate.SQL` em DEBUG e binder em TRACE;
  CORS aceita qualquer porta de `http://localhost` e `http://127.0.0.1`
- `prod` — porta 9027, log em arquivo rotativo com retenção de 30 dias; CORS só na origem de
  `prismaapi.cors.origens-permitidas`
- `test` — só para `./gradlew test`. O datasource vem do `TestDataBaseConfig` (as mesmas variáveis
  `DATABASE_*`, com padrão `localhost:5432/prisma`), e o Flyway lê `classpath:db/migration` e
  `classpath:db/test`: a `V1.2__PopularBanco.sql` popula o banco com um ano de dados relativos à data em
  que roda. Aponte as variáveis para um banco próprio, nunca para o de dev, que não conhece a `V1.2`.
  **As versões de `db/migration` e `db/test` formam uma sequência só**: a `V1.0` e a `V1.1` são de
  produção e a `V1.2` é a carga de teste. Migração nova de produção leva o número seguinte ao último
  arquivo das duas pastas (a última é a `V1.6`, do aviso de assinatura), e a carga que depende dela vem num arquivo novo
  depois — renumerar a `V1.2` obrigaria a recriar todo banco que já a aplicou. O perfil `test` leva
  `spring.flyway.out-of-order: true`, porque num banco que o `dev` já levou adiante uma carga de teste
  fica pendente abaixo da última aplicada, e sem isso o Flyway recusa o banco.
- O perfil `dev` leva `spring.flyway.ignore-migration-patterns: "*:missing,*:future"`. O banco local
  de desenvolvimento costuma ser o mesmo em que os testes já rodaram, então ele tem a `V1.2` no
  histórico, e o `dev` não a enxerga no classpath: assim que houver uma migração de produção acima
  dela, ela vira uma migração faltando, e a aplicação não sobe sem o padrão. `prod` e `test` continuam
  com a validação estrita.
- **As migrations foram consolidadas no PRM-69** (dezembro de 2026). Eram quinze de produção, em que
  várias corrigiam a anterior, e seis cargas de teste; viraram a `V1.0` (o esquema final, com as
  colunas na mesma ordem em que os `ALTER` as tinham deixado) e a `V1.1`, e a carga virou uma só. O
  esquema que elas criam é idêntico, no `pg_dump --schema-only`, ao do banco de produção. O banco de
  produção não foi recriado: o histórico do Flyway dele foi trocado pelas duas linhas novas, e o banco
  antigo ficou como `prisma_old`. Banco local criado antes disso tem o histórico antigo, e o Flyway o
  recusa: recrie-o (`DROP SCHEMA prisma CASCADE`) e deixe as migrations montarem de novo.
  O `RedisConfig` não vale no perfil, e `spring.cache.type: none` desliga o cache, então os testes não
  dependem de um Redis rodando
- Variáveis obrigatórias em `dev` e `prod`: `DATABASE_IP`, `DATABASE_PORT`,
  `DATABASE_NAME`, `DATABASE_USER`, `DATABASE_PASSWORD`, `REDIS_IP` e `REDIS_PORT`. Sem elas a
  aplicação não sobe. `REDIS_PASSWORD` é opcional, porque o Redis dos compose sobe sem senha. As run
  configurations do IntelliJ já as definem apontando para o Postgres e o Redis locais.
- `prismaapi.cors.origens-permitidas` recebe padrões de origem separados por vírgula
  (`allowedOriginPatterns`). O padrão da config base é `http://localhost:5173`, a origem do Vite do
  PrismaWeb; o perfil dev a substitui pelas portas locais porque um segundo Vite ou o acesso por IP
  recebiam `403` no preflight. Em prod, sobrescreva a propriedade em vez de editar o YAML.

## Docker e CI

- `Dockerfile` — `gradle:jdk25` roda `gradle build -x test` e `eclipse-temurin:25-jre` executa o jar
  como `PrismaAPI.jar`. O estágio de build roda na plataforma do runner (`$BUILDPLATFORM`), porque o
  jar é o mesmo em amd64 e arm64 e compilar sob QEMU seria lento. O build-arg `VERSION` vira
  `-Pversao` no Gradle e o label `org.opencontainers.image.version`. O `COPY build/libs/*.jar` só casa com um arquivo porque a task `jar` está
  desabilitada no `build.gradle.kts`; se você reabilitá-la, o build da imagem passa a copiar dois jars.
- `docker-compose-postgres.yml` sobe um PostgreSQL 18 local (`prisma`/`postgres`) na 5432 — é o banco
  que os perfis dev e test assumem por padrão — e um Redis sem senha na 6379, o cache do dev.
  `docker-compose-prismaapi.yml` sobe a imagem publicada no perfil `prod`, na 9027, com `TZ=GMT-3`, as
  variáveis `DATABASE_*` vindas de um `.env` ao lado, `REDIS_IP=redis` (o nome do serviço do Redis no
  mesmo compose) e `./logs` montado em `/app/logs`, que é onde o `log4j2.xml` grava em prod. O Redis
  desse compose se chama `PrismaRedis` e não publica porta no host, para não disputar o nome `Redis`
  e a 6379 com o do `docker-compose-postgres.yml`.
- `.github/workflows/workflow.yml` roda em Pull Request para `main`: sobe um PostgreSQL 18 de serviço
  e executa `./gradlew build jacocoTestReport`. Como os testes de repositório precisam da `V1.2`, o
  banco do CI é criado do zero pelo Flyway a cada execução.
- `.github/workflows/release.yml` é o mesmo do PrismaWeb: roda quando um PR é mergeado em `main` (ou
  manualmente, por `workflow_dispatch`, escolhendo o incremento). Parte da última tag `vX.Y.Z` e sobe o
  patch — ou o minor/major, se o PR tiver o rótulo `release:minor`/`release:major` —, publica a imagem
  multi-arch no Docker Hub nessa versão e em `latest`, e cria a tag e a Release no GitHub. As notas
  da Release são a descrição do PR, seguidas do `docker pull` da versão e da lista que o
  `--generate-notes` monta com os títulos dos PRs; a descrição entra por variável de ambiente, nunca
  interpolada no script, e a execução manual sai sem ela. Push direto em `main`, sem PR, não gera release.
- A versão vem da tag, não do arquivo: o workflow passa a versão calculada como `-Pversao`, então o que
  `GET /v1/sistema/versao` devolve é a versão da Release. Sem `-Pversao` (o `bootRun` do dev, um build
  local), o `build.gradle.kts` usa a maior tag `vX.Y.Z` do repositório (a mesma lista da esteira, sem
  o `v`; o `git describe` pegaria a do branch atual, que pode ser antiga) e a data dela como `time` do `buildInfo`, para o dev mostrar a versão atual no PrismaWeb, pedido do
  usuário. Sem git nem tag (o estágio de build do Docker não tem `.git`), cai em `1.0.1` e na hora do
  build; o `1.0.1` também é a base da primeira release, quando ainda não há tag, e a esteira o lê do
  arquivo pela linha `version =`.

## Convenções

- Pacote raiz `br.com.prismaapi`; código em português nos identificadores de negócio
- `spring.jpa.open-in-view: false` — carregue o que a resposta precisa dentro da
  transação; não conte com lazy loading no controller
- Rotas em português, em kebab-case sem acento (`/v1/contas/origens`,
  `/v1/recorrentes`, `/v1/metas/{id}/precos`). Rota é contrato com o PrismaWeb: mudou
  aqui, muda no `src/api/rotasApi.ts` de lá no mesmo trabalho
- Métodos de controller e de `*Docs` levam o nome da ação, não do verbo HTTP: `listarCartoes`,
  `buscarFatura`, `salvarCartao`, `atualizarCartao`, `deletarCartao`
- **Tudo o que entra na API é `<Nome>RequestDTO` e tudo o que sai é `<Nome>ResponseDTO`**, inclusive os
  DTOs aninhados na resposta. O corpo de cadastro leva o nome do recurso (`ContaRequestDTO`, sem
  "Salvar"), o de edição com campos próprios leva `Atualizar` (`AtualizarMetaRequestDTO`) e o filtro de
  listagem leva `Filtro` (`FiltroLancamentoRequestDTO`). O mesmo DTO não serve de entrada e de saída:
  `PreferenciasAvisos` e `TelasOcultas` têm um de cada
- **A API não valida campo nem filtro: quem garante é o PrismaWeb** (decisão do usuário, PRM-71). Não há
  Bean Validation (`@Valid`, `@NotNull`, `@Size`; o starter saiu do `build.gradle.kts`), nem conferência
  de nulo, formato, tamanho, faixa ou período invertido no service. Campo obrigatório chega preenchido
  porque o formulário de lá não envia sem ele. Aqui ficam só as regras de negócio, que dependem do que
  está gravado ou da relação entre os dados (saldo do resgate, data futura concluída, categoria do lado
  errado, conta de destino igual à origem). Não reintroduza validação de campo: campo novo leva a regra em
  `utils/validacao.ts` e no formulário do PrismaWeb, no mesmo trabalho.
  **A rede de segurança é o banco**: os `NOT NULL` e `CHECK` continuam e recusam o dado torto com `409`
  ("Conflito de Dados!"); o que quebra antes de chegar a ele sai como `500`. Por isso coluna nova continua
  levando a sua restrição. O banco não cobre o ano acima de 2100, o limite de 500 caracteres das
  observações nem a terceira casa decimal, que ele arredonda
- **Controller não recebe lista de parâmetros soltos.** Dois ou mais query params viram um
  `RequestDTO`, anotado com `@ParameterObject` no `*Docs` (o Swagger continua mostrando um por um), e o
  service recebe o mesmo DTO. Id no caminho e um único query param (`tipo`, `mes`, `meses`) continuam
  soltos. A descrição e o `@DateTimeFormat` vão no componente do record, e o valor padrão, no construtor
  compacto dele. Valor em formato inválido chega como `MethodArgumentNotValidException` com
  `isBindingFailure`, e o handler responde o mesmo "Parâmetros Inválidos!" do `@RequestParam`
- Mapeamento entidade ↔ DTO com MapStruct, não manualmente. Um método de um argumento que devolve o
  próprio DTO vira "propriedade" para o MapStruct — não declare wither em record mapeado
- Arquitetura limpa: use a skill `java-mvc-clean-architecture` ao criar controllers,
  use cases, entidades ou repositórios
- **O `collection.json` cobre os 69 endpoints** e roda inteiro, na ordem, contra o `dev`: cada pedido
  confere o status e guarda os ids que os seguintes usam. Endpoint novo, rota que sai e campo obrigatório
  novo entram nele no mesmo trabalho
- **Corpo que não é JSON responde `415`**, pelo `HttpMediaTypeNotSupportedException` do handler
- **Resposta de erro não vaza detalhe interno.** `detail` é a frase para o toast. Nas falhas técnicas o `GlobalExceptionHandler` loga a exceção e
  responde uma frase fixa — nunca texto de exceção, SQL ou assinatura de método
- **Texto de corpo JSON chega sem espaço nas pontas.** O `JacksonConfig` troca o desserializador de
  `String` por um que aplica `strip()`: nenhuma regra de negócio precisa aparar o valor
- **Data de corpo JSON é estrita.** O `JacksonConfig` troca o desserializador de `LocalDate` por um
  `uuuu-MM-dd` com `ResolverStyle.STRICT`: `2026-02-30` responde `400`, em vez de ser gravada como
  `2026-02-28`. Query params já são estritos pelo `@DateTimeFormat` do Spring
- **Campo opcional do contrato é omitido quando nulo** (`@JsonInclude(NON_NULL)` no componente do
  record). Campo que o contrato declara como "presente e `null`" — `categoria` do lançamento e do
  item de fatura — usa `Include.ALWAYS`, mesmo com `NON_NULL` na classe

## Identidade da aplicação

O rename do template para PrismaAPI está concluído. Os nomes abaixo andam juntos —
mudar um sem os outros quebra rotas, migrations ou logs:

- `settings.gradle.kts`: `rootProject.name = "PrismaAPI"`
- `application.yaml`: `context-path: /PrismaAPI` (toda rota vive sob esse prefixo, ex.:
  Swagger UI em `http://localhost:9017/PrismaAPI/swagger-ui.html`),
  `spring.application.name: prismaapi`, Flyway `schemas` e `default-schema: prisma`
- Entidades JPA: `@Table(..., schema = "prisma")`, o mesmo schema do Flyway
- `log4j2.xml`: em `prod`, log rotativo em `/app/logs/PrismaAPI.log`
- `build.gradle.kts`: o JaCoCo exclui `**/PrismaAPIApplication.class`, `**/config/**`, `**/enums/**`,
  `**/model/**` e `**/exceptions/**` — o relatório mede controller, service e repository
- `Dockerfile` e `docker-compose-prismaapi.yml`: o jar copiado e o container se chamam `PrismaAPI`

## Estado atual

- Todos os endpoints que o PrismaWeb consome estão implementados, com o esquema em `V1.0` e o catálogo
  fixo de 18 categorias em `V1.1` (`token_cor` de 1 a 16, sem cor repetida dentro do mesmo tipo).
  "Benefícios" (receita) existe para vale e auxílio, que caíam em "Outras receitas";
  ela usa o token 4 porque, entre os livres nas receitas (13 a 16 já usados), é o mais distante delas
  sem ser o 6: menor distância OKLab de 0,203 no claro e 0,226 no escuro. O 6 é o vermelho, parente do
  `--negative`, e numa receita seria lido como perda.
- Só lançamento `PAGO` mexe em `contas.saldo` (e em `cartoes.saldo`, no vale), na mesma transação: `POST` aplica o efeito, `PUT` desfaz
  o antigo e aplica o novo, `DELETE` desfaz — cada passo só se o lançamento em questão é `PAGO`.
  `PENDENTE` e `AGENDADO` não mexem, qualquer que seja a data, e lançamento em cartão só mexe em conta
  quando a fatura dele é paga (abaixo). Como `PAGO` não aceita data futura, nenhum lançamento comum
  precisa de tarefa agendada; a única é a das recorrentes que lançam sozinhas (abaixo).
- **Toda gravação que mexe em dinheiro começa por `contaRepository.travarSaldos()`**, um
  `pg_advisory_xact_lock` que o PostgreSQL solta no fim da transação. O saldo é lido, somado em Java e
  gravado, então duas gravações no mesmo instante partiam do mesmo número e uma apagava a outra: 20
  despesas de R$ 10 em paralelo baixavam R$ 40. A trava precisa ser a primeira instrução do método,
  antes de qualquer leitura, porque entidade já carregada não é relida depois da espera. Ela é uma só
  para o sistema, e não por linha: travar conta por conta exigiria recarregar entidades e ordenar as
  contas para uma transferência não travar a outra, e num app de uso pessoal a fila não se nota. Valem
  lançamento, pagamento de parcela e de fatura, investimento, recorrente que lança, e a edição e a
  exclusão de conta, cartão e compra parcelada. Service novo que mude `contas.saldo`, `cartoes.saldo` ou
  a posição de um investimento chama a trava também.
- **Data de lançamento e primeiro mês de compra vão até 2100**, limite garantido pelo PrismaWeb (`DATA_MAXIMA`). Um mês
  depois de 9999 não cabe em `yyyy-MM`, e uma única compra assim derrubava `GET /faturas` com `500`.
- **Pagar parcela ou fatura debita a conta de pagamento do cartão** (`cartoes.id_conta`, que no crédito
  é opcional e no débito continua sendo a conta que ele movimenta). Sem ela o pagamento responde `409`
  (`CartaoSemContaDePagamentoException`). São dois caminhos, porque todo cálculo de saldo parte de que
  só lançamento mexe em conta:
  - **Parcela** (`FaturaService.pagarParcela`, usado pelo pagamento de parcela e pelo de fatura): gera
    uma despesa `PAGO` na conta, com o valor da parcela, a categoria da compra (`Outras despesas` quando
    ela não tem) e a descrição seguida de `(n/total)`, ligada à linha de `parcelas_pagas` por
    `lancamentos.id_parcela_paga`. É ela que entra em despesas, gráficos e orçamento, na data do
    pagamento. `LancamentoResponseDTO.parcela` identifica esse lançamento, e `PUT` e `DELETE` nele respondem
    `409`: desfazer é pelo pagamento, que apaga a despesa e devolve o saldo. A previsão tira esses
    lançamentos da média de despesa, porque as parcelas futuras já são projetadas à parte. Apagar a
    compra, ou reduzir as parcelas dela, só solta o vínculo (`ON DELETE SET NULL`): a despesa fica como
    lançamento comum, porque o dinheiro saiu. Marcas gravadas antes de existir esse vínculo não têm
    lançamento.
  - **Despesa lançada direto no cartão**: já conta como despesa na data da compra, então o pagamento da
    fatura não cria outra. Ela recebe `id_conta_pagamento_fatura` junto de `data_pagamento_fatura`, e o
    valor sai do saldo da conta. Como não há lançamento na conta, quem reconstrói saldo lê esse
    pagamento à parte: o `SaldoService`, por `agruparPagamentosDeFaturaDoTotalPorDia`.
    `LancamentoService.movimentarSaldos` desfaz e reaplica esse débito no `PUT` e no `DELETE` da despesa,
    e o `PUT` que tira a despesa do cartão limpa as duas colunas.
- Parcela de compra parcelada pode ser marcada como paga antes de vencer (`parcelas_pagas`, uma linha
  por compra e número, com `ON DELETE CASCADE`). `FaturaService.cronograma` trata como `PAGA` a
  parcela vencida ou marcada, e `pagamentoAntecipado` só é verdadeiro na marcada que ainda não
  venceu. A parcela marcada continua na fatura, mas entra em `valorPago` e sai de `valorRestante`,
  que é o que o limite comprometido e o aviso de fatura somam; `parcelasPorDataDePagamento` a leva
  para a data do pagamento, e é dali que saldo e previsão a leem. Fatura já fechada com
  `valorRestante` zero sai como `PAGA`. `PUT` que reduz o número de parcelas apaga as marcas além
  do novo total. Parcela já paga responde `409`; número fora da compra e pagamento inexistente, `404`.
- A fatura inteira tambem pode ser marcada como paga (`POST` e `DELETE /v1/faturas/{id}/pagamento`). O
  pagamento é dos itens que ela tem naquele momento, e não do ciclo: as parcelas em aberto ganham
  linha em `parcelas_pagas`, inclusive as já vencidas, e as despesas do ciclo recebem
  `lancamentos.data_pagamento_fatura`, coluna que só o `FaturaService` escreve — o `PUT` do
  lançamento a preserva. Compra que entra depois numa fatura aberta volta a contar no
  `valorRestante`. Desfazer limpa todas as marcas da fatura, também as de parcela feitas uma a uma.
  Fatura sem nada a pagar responde `409`; desfazer sem pagamento registrado, `404`.
- A linha do saldo (`SaldoService`, usada por dashboard e relatórios) reconstrói o passado só com os
  `PAGO` das contas e projeta o futuro com os agendados. Despesa em cartão de crédito (na data da
  compra) e parcela (na data de `parcelasPorDataDePagamento`) só entram na projeção, depois de hoje:
  a compra em si não mexe em `contas.saldo`, então descontá-las no passado devolvia ao saldo dos meses
  anteriores um valor que nunca saiu da conta. O que o pagamento debitou entra no passado pelos
  lançamentos gerados e pelo pagamento de fatura das despesas do cartão. São duas consultas JPQL:
  `agruparMovimentosDoTotalPorDia` soma por dia, num `CASE`, as quatro origens que caem na data do
  lançamento (receita e despesa das contas do total, despesa no crédito depois de hoje, transferência
  que sai e que entra no total — cada lançamento cabe em no máximo uma), e
  `agruparPagamentosDeFaturaDoTotalPorDia` lê o pagamento de fatura, que cai em outra data.
  **Despesa futura no crédito com a fatura já paga não entra na projeção** (`dataPagamentoFatura IS
  NULL` no `CASE`, e o mesmo filtro nos lançamentos em aberto e agendados da `PrevisaoService`): pagar
  uma fatura aberta debita da conta também a compra agendada para depois de hoje, e contá-la de novo na
  data dela baixava o saldo projetado duas vezes.
- **As faturas são montadas a partir de um mês** (`FaturaService.montarFaturas`, parâmetro `desde`). Só
  `GET /faturas` monta o histórico inteiro, porque devolve todas. Ela aceita o recorte opcional
  `dataInicial`/`dataFinal` (`yyyy-MM`, inclusivos, pelo `mes` da fatura), que o PrismaWeb manda em Cartões e Faturas para encolher a resposta. O recorte filtra depois
  da montagem, então situação e `totalAnterior` continuam calculados sobre o histórico inteiro. O
  detalhe e o pagamento montam o mês
  pedido e o anterior, por causa do `totalAnterior` (o total da fatura anterior existente), e voltam ao
  histórico completo só quando o mês anterior não tem fatura. O limite comprometido e os avisos usam
  `faturasRecentes` (dois meses para trás): fatura mais antiga já está vencida ou paga e não pesa em
  nenhum dos dois. O card do dashboard sai da mesma montagem (`FaturaMapper.toResumoDTO`), sem
  consulta por cartão. Pagar a fatura carrega "Outras despesas" uma vez só, e desfazer apaga os
  pagamentos de parcela e os lançamentos deles em lote.
- `VariacaoResponseDTO.entre` devolve sempre a `diferenca` em reais e omite o `percentual` (`NON_NULL`) quando
  a janela anterior é zero ou quando ele passaria de 999% — com R$ 2,74 de receita na janela anterior,
  o relatório de produção mostrava "+175257,3%", e com a base zero a variação saía "estável", como se
  nada tivesse mudado. Sem percentual, a tendência vem do sinal da diferença, e o PrismaWeb mostra a
  diferença em reais no lugar do número. Com os dois totais zerados, continua `ESTAVEL` com `0.0`.
- O resto do mês da previsão soma os lançamentos não pagos até o fim do mês, inclusive os vencidos.
- **Índice só onde a tabela cresce.** Contas, cartões, categorias, investimentos, metas, orçamentos,
  recorrentes e as tabelas de avisos e telas guardam dezenas de linhas, e nelas ler a tabela inteira
  é mais barato que passar por um índice; toda chave estrangeira já tem um índice que começa por ela,
  e `UNIQUE` e chave primária já criam o seu. Quem cresce é `lancamentos`, e ali o `buscarNaoPagosAte`
  dos avisos usava `lancamentos_data_idx`, lia o histórico inteiro até a data limite e descartava os
  pagos depois. Por isso existe `lancamentos_nao_pagos_data_idx`, parcial em `situacao <> 'PAGO'`: o
  índice tem só o que ainda não foi pago, e continua pequeno enquanto o histórico cresce. Ele depende
  de a consulta escrever o enum como literal no JPQL; passado como parâmetro, o planejador não
  consegue provar a condição do índice e volta ao de data.
- **Conta é só dinheiro do dia a dia** (`TipoConta`: `CORRENTE`, `SALARIO`, `OUTRA`). Reserva de
  emergência, poupança e previdência eram tipos de conta e passaram a ser investimento: a previdência
  existia nos dois cadastros e era contada duas vezes. Com isso saíram `FinalidadeConta`,
  `EvolucaoContaService` e as rotas `/v1/contas/reservas` e `/v1/contas/{id}/evolucao`, e o `CHECK` de
  `contas.tipo` só aceita os três tipos.
- **Ações são acompanhadas pela quantidade**. `investimentos` tem `codigo`, `quantidade` e
  `cotacao`, só preenchidos em `ACOES` (`investimentos_posicao_so_em_acoes_check`), e
  `movimentacoes_investimento` tem `quantidade`, `preco_unitario` e `taxas`. Não há tipo próprio:
  compra é `APORTE` com quantidade (valor = quantidade × preço + taxas), venda é `RESGATE` com quantidade
  (valor recebido = quantidade × preço − taxas) e cotação é `RENDIMENTO` com `preco_unitario` e
  `saldo_informado` = quantidade × cotação, gravado na hora. Na `serie`, o preço de uma compra ou venda
  vira a cotação e o saldo passa a ser quantidade × cotação; a venda tira do aportado o custo médio das
  vendidas (`aportadoDepoisDaVenda`), o mesmo "na mesma proporção" do resgate aplicado à quantidade.
  `quantidade` e `cotacao` de `investimentos` são resumo da série, como o aportado, e `precoMedio`
  (aportado ÷ quantidade) é calculado no `paraDTO`. As rotas são `POST /investimentos/acoes`,
  `/{id}/compras`, `/{id}/vendas` e `/{id}/cotacoes`; `POST /investimentos` recusa ação
  (`CadastroDeAcaoPorValorException`), aporte, resgate e saldo recusam ação com quantidade, e compra,
  venda e cotação recusam o resto (`MovimentacaoIncompativelComInvestimentoException`), todos `422`.
  A venda não passa da quantidade (`VendaMaiorQueQuantidadeException`) nem tem taxas acima do valor
  (`TaxasMaioresQueVendaException`), e ação não troca de classe no `PUT` (`TrocaDeClasseDeAcaoException`).
  A ação cadastrada por valor, antes de existir a quantidade, converte no `PUT`, que exige `codigo` e `quantidade`: o
  serviço grava um `RENDIMENTO` de hoje com a quantidade, o saldo atual e a cotação saldo ÷ quantidade,
  e o histórico por valor fica como estava. A transferência gerada diz "Compra — <código>" e
  "Venda — <código>", e o aviso de investimento desatualizado de uma ação diz "Confira a cotação de
  <código>". A carga de teste cria a ação Petrobras (PETR4) com quantidade.
- Investimento tem série em `movimentacoes_investimento` (`APORTE` soma valor, `RESGATE` tira valor,
  `RENDIMENTO` guarda o saldo informado). `aportado`, `valor_atual`, `data_inicio` e
  `data_ultima_movimentacao` de `investimentos` são o resumo dessa série, regravado a cada
  movimentação; o `PUT` não mexe em valores. **O resgate tira do aportado na mesma proporção do saldo**
  (`aportadoDepoisDoResgate`): resgatar metade deixa metade do aportado e a rentabilidade igual. Abater
  o valor inteiro do aportado inventaria rendimento. Ele não passa do saldo atual
  (`ResgateMaiorQueSaldoException`, `422`), e por isso o `CHECK` do aportado é `>= 0`.
- **Aporte e resgate podem mexer numa conta** (`movimentacoes_investimento.id_conta`, opcional, também
  na aplicação inicial do cadastro). Com ela, o `InvestimentoService` grava uma transferência `PAGO` ligada
  à movimentação por `lancamentos.id_movimentacao_investimento`, no mesmo arranjo da despesa do
  pagamento de parcela: no aporte ela sai da conta e não tem destino, no resgate ela entra na conta e
  não tem origem, e o saldo da conta muda na hora. Os `CHECK` de origem e de transferência aceitam o
  lado vazio só nesse caso. No `agruparMovimentosDoTotalPorDia`, a transferência que sai e a que entra
  no total ligam a conta de destino por `LEFT JOIN` e aceitam o lado vazio (`destino IS NULL`,
  `conta IS NULL`), que é o lado do investimento, e a previsão já conta como aporte a transferência que sai do
  total sem destino. `LancamentoResponseDTO.investimento` identifica esse lançamento, o nome do investimento vai
  em `nomeOrigem` ou `nomeContaDestino`, e `PUT` e `DELETE` nele respondem `409`. Excluir o investimento
  apaga essas transferências e devolve o saldo das contas antes de apagar as movimentações.
- `investimentos.reserva_emergencia` marca o investimento como parte da reserva de emergência, em qualquer
  classe: a reserva é finalidade, não produto. `CarteiraResponseDTO.reserva` soma os marcados.
- `DashboardResponseDTO.patrimonio` é o saldo do total no corte mais a carteira no mesmo mês
  (`InvestimentoService.evolucaoNosMeses`), com variação contra o corte anterior. `totalInvestido` e
  `variacaoInvestimentos` saem do mesmo ponto da carteira: o valor no corte e a rentabilidade dele contra
  o aportado até ali. Liam a carteira de hoje, e num mês passado o card de investimentos mostrava o valor
  atual enquanto o patrimônio, na mesma tela, usava o do mês.
- Investimento sem movimentação há mais tempo que o lembrete escolhido (30 dias por padrão) vira aviso
  (`INVESTIMENTO_DESATUALIZADO`, sempre `ATENCAO`, sem `valor`), lido de `data_ultima_movimentacao`: é o
  lembrete de conferir o saldo na instituição, e some quando um aporte ou um saldo é registrado. A
  `rota` leva o id (`/investimentos?investimento=<id>`), que o PrismaWeb usa para abrir o registro de
  saldo. Por isso toda escrita do `InvestimentoService` limpa também o cache `avisos`.
- Os avisos têm três fontes novas, todas derivadas: `ORCAMENTO_NO_LIMITE` lê a visão geral do mês do
  `OrcamentoService` (`ALERTA` vira `ATENCAO`, `ESTOURADO` vira `CRITICO`, e o id leva o mês, para a
  leitura não atravessar a virada); `SALDO_NEGATIVO_PREVISTO` é o primeiro mês da `PrevisaoService`
  (o resto do mês corrente incluído) com `saldoFinal` negativo, `CRITICO` no mês atual e no seguinte;
  `META_SEM_PRECO` vem de `MetaPrecoRepository.buscarAcompanhadasSemPrecoDesde`, com a rota
  `/planejamento/metas?meta=<id>`. A rota da fatura passou a ser `/faturas?fatura=<id>`, e a dos avisos de lançamento
  (`CONTA_VENCENDO`, `LANCAMENTO_AGENDADO` e `RECEITA_PREVISTA`) é `/lancamentos?editar=<id>`, que o
  PrismaWeb abre direto no formulário pelo `GET /lancamentos/{id}`: com só `/lancamentos`, o aviso de uma
  conta vencida há meses caía na lista inteira. Por lerem
  orçamento e metas, as escritas do `OrcamentoService` e do `MetaService` limpam também o cache `avisos`.
- **Preferências e leituras dos avisos**. `preferencias_avisos` tem uma linha só, criada pela
  migração, com a antecedência (3, 7, 15 ou 30 dias, usada por faturas, lançamentos e recorrentes), o
  percentual do limite do cartão (70, 80 ou 90) e os lembretes de investimento (15, 30 ou 60 dias) e de
  meta (7, 15 ou 30 dias); os `CHECK` guardam as opções, e o PrismaWeb só oferece elas. Os dois lembretes já aceitaram
  15, 30, 60 ou 90: o usuário achou 90 dias longo demais e quis a semana nas metas, e quem tinha um
  prazo que saiu foi levado ao maior que continua valendo (60 e 30). Os tipos desligados ficam em `tipos_aviso_desligados` (`@ElementCollection`) e
  não são nem calculados. `leituras_avisos` guarda, por id de aviso, a assinatura da situação lida —
  severidade, data e valor, sem a data nos avisos datados de hoje — e, no adiamento, `data_fim_adiamento`.
  O `AvisoService` devolve cada aviso com `estado` `NOVO`, `LIDO` ou `ADIADO`: a marca só vale enquanto
  a assinatura bate, então o aviso volta sozinho quando a situação muda, e o adiado volta no dia
  marcado. Ler um aviso que já não existe responde `404` (`AvisoNaoEncontradoException`); devolver aos
  novos um aviso sem marca não faz nada. "Ler todos" apaga as marcas de avisos que deixaram de existir,
  para a tabela não crescer sem limite. As preferências passam pelo cache `preferencias-avisos`, e
  gravá-las limpa também `avisos`.
- **O cálculo dos avisos e o estado deles são separados.** `DerivacaoAvisosService.derivar(hoje)` calcula
  os avisos e é ele que fica no cache `avisos`; o `AvisoService` só aplica as leituras de
  `leituras_avisos` (uma consulta) a cada `GET` e não tem cache próprio. Por isso ler, adiar e devolver
  aos novos não limpam cache nenhum: marcar como lido não recalcula os avisos, nem obriga o próximo
  `GET` a recalculá-los. Quem muda os dados dos avisos continua limpando `avisos`.
- **"Esta ocorrência da recorrente já foi lançada?" tem uma regra só** (`RecorrentesLancadas`, em
  `model/dto/recorrente`, com `Frequencia.mesmaOcorrencia`), usada pelo aviso de recorrente, pela previsão e
  pelo livre para gastar: conta o lançamento ligado à recorrente e, entre os lançamentos sem recorrente, a
  mesma descrição normalizada. Vale o mesmo mês, ou três dias de distância para semanal e quinzenal. Até a
  PRM-72 valia o mês inteiro para todas, e uma recorrente semanal sumia da previsão e dos avisos assim que a
  primeira semana era lançada. O lançador automático usa a mesma `mesmaOcorrencia` e confere também a origem.
- **`DashboardResponseDTO.livreParaGastar` diz quanto ainda dá para gastar até o fim do mês**
  (`LivreParaGastarService`), e só vem quando o período é exatamente o mês corrente. O dinheiro disponível é o
  saldo do total, mais
  receitas em aberto e recorrentes a receber, menos faturas que vencem de hoje até o fim do mês
  (`valorRestante`, sem as `VENCIDA`, que o app trata como pagas), recorrentes sem lançamento, despesas em
  aberto em conta (inclusive as atrasadas) e transferências para fora do total. Pagar uma fatura do mês não
  muda o valor. O gasto variável não entra, então o número não é o "resto do mês" da previsão. Recorrente no
  crédito só desconta se a fatura dela vence no mês, e cartão pago por conta fora do total fica de fora.
  `porDia` arredonda para baixo e é omitido quando não sobra nada; `proximasFaturas` é só informação.
- **O livre para gastar segue o limite de gastos, e não o saldo** (`LimiteGastoService`, `limites_gastos`,
  `GET` e `PUT /limite-gastos`, pedido do usuário: contar o saldo inteiro incentivava a gastar a reserva). São
  duas regras, cada uma com o seu interruptor e percentual: `RENDA` (até 80% da renda do mês) e `COSTUME` (10%
  menos que a média de gasto dos três meses fechados). Com as duas ligadas vale a menor, e as duas nascem
  ligadas, sem linha no banco (`padrao()`). `valor` é o limite menos `gastoFeito` e `gastoPrevisto`, mas nunca
  passa do dinheiro disponível (saldo mais receitas menos comprometido): quando esse é menor, ou quando não há
  limite, `regra` vem `SALDO`.
- **`GastosDoMesService` conta o gasto pela data da compra, e não pelo pagamento**: despesa lançada no crédito
  entra no dia dela, e a compra parcelada entra com uma parcela por mês a partir do mês de `data_compra`. A
  despesa gerada pelo pagamento de parcela fica de fora, para não contar duas vezes, e transferência (aporte)
  não é gasto. O costume inclui as parcelas, então a média é maior que a `despesaMedia` da previsão, que não as
  conta. Mês sem receita usa a média das receitas, e a média ignora os meses antes do primeiro com movimento,
  para quem começou agora não ganhar um limite pequeno demais.
- **O que a previsão e o livre para gastar leem igual mora no `MovimentosPrevistosService`**: o que pesa no
  total, os lançamentos em aberto do mês e as recorrentes que ainda vão cair. A previsão conta a partir de
  amanhã; o livre para gastar, a partir de hoje.
- **A categoria do lado do tipo é conferida num lugar só** (`CategoriaService.buscarDoTipo`), usado por
  lançamento, recorrente e compra parcelada, com as mesmas exceções e mensagens. Do mesmo jeito, **o cartão
  de crédito de uma compra é buscado num lugar só** (`CartaoService.buscarDeCredito`), pela compra parcelada
  e pela simulação, e **o gasto por categoria vira DTO num lugar só** (`CategoriaMapper.toGastoDTO`), pelo
  dashboard, relatórios, orçamento e retrospectiva.
- **Telas ocultas** (`GET` e `PUT /telas/ocultas`). `telas_ocultas` guarda uma linha por tela
  que o usuário tirou do menu em Configurações, com `tela` única e um `CHECK` das dezesseis opções do enum
  `Tela` — Dashboard e Configurações não entram, porque nunca ficam ocultos. O `PUT` substitui a lista
  inteira (repetidas contam uma vez) e o `GET` devolve na ordem do enum, que é a ordem do menu; o cache é
  `telas-ocultas`. É só preferência de navegação: o servidor não esconde nada por causa dela. Quem tira
  do sino o aviso que leva a uma tela oculta é o frontend, pela `rota` do aviso — o `AvisoService` e o
  cache `avisos` não dependem das telas ocultas.
- **Na previsão, tudo o que é do cartão de crédito sai do saldo no vencimento da fatura**
  (`FaturaService.vencimentoDaCompra`). Até a PRM-71, a despesa lançada direto no crédito não saía em
  lugar nenhum: ela nasce `PAGO`, não debita a conta e não é parcela, então uma compra fora do comum não
  aparecia na previsão até a fatura ser paga. O `PrevisaoCartaoService` monta `comprasCartao` com duas
  partes: as compras já feitas ou agendadas com a fatura em aberto (fatura `VENCIDA` fica de fora, porque
  o app a trata como paga) e o gasto variável esperado, dia a dia, pela média de cada cartão ativo. Somar só
  as faturas em aberto seria errado: a média do mês seguinte já conta as compras no cartão, e a previsão
  ficaria uma fatura inteira abaixo do real. Por isso `variavel` traz só o gasto das contas, e os dois somados
  nunca passam da média menos as recorrentes. A recorrente no crédito segue a mesma regra de data. O
  `SaldoService` (dashboard e relatórios) não mudou: depois de hoje, ele ainda desconta a compra na data dela.
- **O resto do mês soma as receitas recorrentes que ainda vão cair** e não têm lançamento no mês. Nos meses
  cheios a receita continua vindo só da média, para o salário não contar duas vezes.
- **`GET /v1/simulacoes/compra` simula uma compra sobre a previsão, sem gravar nada**
  (`SimulacaoCompraService`). À vista o valor sai hoje; no cartão, cada parcela sai no vencimento da fatura
  em que cai (`FaturaService.parcelasDaCompra`, a mesma conta do cadastro: simular e depois cadastrar dá o
  mesmo saldo, no centavo). `NAO_CABE` é mês negativo ou limite estourado, `APERTADO` é mês abaixo de
  `saldoMinimo`. `valorMaximo` é a maior compra que ainda seria `CABE`, e `cabeAPartirDe`, o primeiro dos seis
  meses seguintes em que ela caberia. Sem `valorAVista`, a conta é a de uma compra de valor zero, e o
  PrismaWeb a usa para mostrar quanto cabe antes de haver um preço. O horizonte da previsão foi a 36 meses para caber 24 parcelas mais
  essa espera. A resposta usa o cache `previsao`, então tudo que limpa a previsão limpa a simulação.
- **`GET /v1/agenda?mes=` devolve o saldo e os movimentos de cada dia do mês** (`AgendaService`, com os movimentos
  montados pelo `EventosAgendaService`). O saldo do dia é o do dia anterior mais a soma dos eventos dele, então a
  conta que a tela mostra sempre fecha, e o fim do mês corrente é o mesmo `saldoFinal` do resto do mês da previsão
  quando não há gasto variável. Até hoje valem os `PAGO` das contas do total e os pagamentos de fatura; de
  hoje em diante, os lançamentos em aberto, as recorrentes sem lançamento e as faturas no vencimento. O que está
  atrasado pesa hoje, com a data original em `dataOriginal`. Fatura `VENCIDA` fica de fora, como no resto do app.
  - **O cartão aparece uma vez só, na fatura**: compra no crédito, parcela e recorrente no crédito não viram evento
    próprio. A recorrente ainda sem lançamento soma no valor da fatura e vem à parte em `recorrentesPrevistas`.
    No passado, as despesas geradas pelas parcelas e as compras pagas juntas viram um evento por fatura e data; uma
    parcela paga sozinha aparece com o nome dela.
  - O gasto variável não tem dia certo: fica fora dos saldos e vem em `gastoVariavelMedio`. `menorSaldo.situacao` é
    `NEGATIVO` abaixo de zero, `APERTADO` abaixo desse gasto médio e `TRANQUILO` no resto, e no mês corrente o menor
    saldo só olha de hoje em diante.
  - A resposta usa o cache `previsao`, como a simulação: tudo que limpa um limpa o outro.
- **O aviso `DIA_NEGATIVO_PREVISTO` é o primeiro dia da agenda com saldo abaixo de zero**
  (`AgendaService.primeiroDiaNegativo`), até o fim do mês seguinte, ou só até o fim deste quando não há receita
  recorrente, porque sem o salário cadastrado todo mês futuro ficaria negativo. Com o saldo de hoje já negativo ele
  não aparece. A rota é `/planejamento/agenda?dia=<data>`.
- `PrevisaoService` projeta o resto do mês corrente e os meses cheios a partir das médias dos três meses
  fechados, contando recorrentes para trás e para frente de `proximoVencimento`
  (`Frequencia.ocorrenciaAnterior`).
- Regras de lançamento no `LancamentoService`: categoria do lado do lançamento, forma de pagamento
  compatível com a origem (cartão exige `CARTAO_CREDITO`, conta recusa), cartão de débito não é
  origem e `PAGO` não pode ter data futura. Compra parcelada recusa categoria de receita e primeira
  parcela antes do mês da compra.
- **`GET /v1/lancamentos` é paginado** (pedido do usuário para o PrismaWeb carregar 25 por vez): recebe
  `pagina` (a partir de 0, padrão 0), `tamanho` (1 a 100, padrão 25), `ordenacao` (`OrdenacaoLancamento`:
  `DATA`, `DESCRICAO`, `VALOR`; padrão `DATA`) e `direcao` (`DirecaoOrdenacao`, padrão `DESC`), além dos
  filtros, todos no `FiltroLancamentoRequestDTO`, que é também a chave do cache `lancamentos`. Devolve
  `PaginaLancamentosResponseDTO` (`itens`, `pagina`, `tamanho`, `quantidadeTotal`, `quantidadePaginas` e
  `resultado`, receitas menos despesas do filtro inteiro, sem transferências). A faixa do tamanho
  é garantida pelo PrismaWeb. Empates de descrição e valor seguem do
  mais recente para o mais antigo, e o `id` fecha a ordem, para uma página não repetir item da outra.
  É a única listagem paginada, com DTO próprio, e não um `Page<T>` genérico.
- **O resultado do filtro sai de um fragmento de repositório** (`LancamentoRepositoryCustom` e
  `LancamentoRepositoryImpl`; o sufixo `Impl` é o que o Spring Data procura): uma Criteria com
  `SUM(CASE ...)` sobre a mesma `LancamentoSpecification`, para somar no banco sem carregar linhas. O
  `findAll` paginado leva o mesmo `@EntityGraph` do antigo, contra N+1.
- **A busca de lançamentos casa também com a observação**, além de descrição, categoria e contas, sem
  acento (`unaccent`). Categoria, conta, cartão e conta de destino entram por subconsulta de ids
  (`id_categoria IN (...)`), sem `JOIN`, para o `unaccent` rodar uma vez por cadastro e não uma vez por
  lançamento, e para os filtros não duplicarem os `JOIN FETCH` do `@EntityGraph`. `GET /v1/lancamentos/{id}` (`buscarLancamento`, `LancamentoService.buscarPorId`)
  devolve um lançamento no formato da listagem, para o frontend abrir um que não está na página, numa
  consulta só (`buscarCompleto`). O `@EntityGraph` da listagem e o `buscarRecentes` do dashboard trazem
  também a `recorrente`, que o `LancamentoMapper` lê: sem ela, cada recorrente da página era uma consulta.
- **Recorrente é um cadastro só, de receita ou de despesa** (tabela `recorrentes`, rota
  `/v1/recorrentes`, `TipoRecorrente`). A tabela se chamava `despesas_recorrentes`, e `tipo` tem
  `DESPESA` como padrão porque as linhas de antes dele eram todas despesas. O usuário quis salário, vale e auxílio entrando sozinhos e escolheu um cadastro único em vez
  de dois iguais. A categoria precisa ser do lado do tipo (as mesmas exceções do lançamento) e a
  receita só entra em conta ou em cartão de vale (`OrigemDeReceitaInvalidaException`, `422`). O resumo
  devolve `custoMensal` e `custoAnual` só das despesas e `receitaMensal` das receitas;
  `vencendoEmBreve`, o aviso `RECORRENTE_VENCENDO` e a previsão olham só despesas — a previsão projeta a
  receita dos meses cheios pela média dos fechados, e somar as recorrentes contaria o salário duas vezes.
- **Raio-X das assinaturas** (PRM-74, item 4 do plano de evolução). Cada `RecorrenteResponseDTO` traz `custoAnual`
  (`Frequencia.porAno`, a mesma conversão mensal do custo do resumo, agora no enum), `assinatura` (despesa da categoria
  "Assinaturas", comparada pelo nome, porque as categorias são fixas e o app não as edita) e, quando há cobrança, o
  `historico` (`HistoricoRecorrenteService`): os lançamentos ligados a ela nos últimos 12 meses, numa consulta só para
  todas (`buscarCobrancasDasRecorrentes`, pelo índice `lancamentos_recorrente_idx`), mais os lançamentos sem recorrente
  com a mesma descrição normalizada e o mesmo tipo (`buscarCobrancasSemRecorrente`, a regra de `RecorrentesLancadas`),
  para quem lança a assinatura à mão também ter histórico; com primeiro, último, menor, maior,
  médio, total e a variação do primeiro ao último. Só nas assinaturas vem `mudanca`, a última troca de valor, sem a
  cobrança isolada que volta ao normal na seguinte (luz e água variariam todo mês, por isso o recorte por categoria,
  decisão do usuário). O `custoAnual` do resumo passou a ser a soma dos itens, para bater com os cartões (a conta antiga,
  mensal vezes doze, dava 2 centavos de diferença); `aumentos` e `aumentoAnual` somam as assinaturas ativas que subiram.
  O cache continua `recorrentes`, que `@LimparCachesDeLancamento` já limpa.
- **`ASSINATURA_MAIS_CARA`** é a assinatura ativa cuja `mudanca` foi um aumento nos últimos 30 dias (`ATENCAO`). O id
  leva a data da mudança, para um aumento novo voltar como aviso novo; o `valor` é quanto ela passou a custar a mais
  por ano, e a rota, `/planejamento/recorrentes?recorrente=<id>`. A `V1.6` acrescenta o tipo ao `CHECK` de
  `tipos_aviso_desligados`.
- **`RelatorioResponseDTO.investidoNoPeriodo` é o líquido das transferências que cruzam a fronteira do saldo total no
  período** (PRM-75, o "Mapa do dinheiro" do PrismaWeb): as que saem de uma conta ativa do total para fora dele (inclusive o
  aporte com conta, que não tem destino) menos as que voltam (o resgate com conta, que não tem origem), pela mesma regra de
  fronteira do `agruparMovimentosDoTotalPorDia` (`LancamentoRepository.somarInvestidoNoPeriodo`). Transferência entre contas
  do total não conta, e o aporte "fora do Prisma", sem conta, não gera lançamento. Como receitas e despesas do relatório, ele
  conta o período inteiro, em qualquer situação. Negativo quando foi mais resgatado que aportado; o PrismaWeb o leva para a
  esquerda do mapa como "Resgatado". O cache continua `relatorios`, que lançamento, conta e investimento já limpam.
- **`GET /v1/retrospectivas/{ano}` conta o ano em blocos, um por cena da Retrospectiva do PrismaWeb** (PRM-76,
  `RetrospectivaService`): números do ano (`resumirPeriodos`, com a comparação só quando o ano anterior tem lançamentos nos
  mesmos meses), cada mês com o que entrou e saiu e o saldo e o patrimônio no fim dele (`SaldoService.linhaDoSaldo` e
  `InvestimentoService.evolucaoNosMeses`), o melhor mês entre os fechados, as categorias de despesa, o dia mais caro com as
  despesas dele (`buscarDespesasDoDia`), as compras parceladas cuja última parcela caiu no ano e as metas marcadas como compradas
  nele (`findBySituacaoAndDataAtualizacaoBetween...`, pela data de atualização, que é quando a situação mudou), e o patrimônio
  do fim do ano anterior ao de hoje. No ano corrente a conta vai até hoje. Com menos de três meses de lançamentos os blocos vêm
  omitidos e só `mesesComLancamentos` diz por quê; ano que ainda não começou responde `400` (`RequisicaoInvalidaException`).
  O cache `retrospectivas` é limpo pelas anotações de lançamento, conta, cartão, fatura (inclui compra parcelada),
  investimento e meta.
- `RecorrenteService` devolve `proximoVencimento` avançado pela frequência até hoje
  (`Frequencia.ocorrenciaDesde`, a mesma conta da previsão, do aviso e do lançador); o banco guarda a
  data informada.
- **A recorrente mensal guarda o dia de referência** (`recorrentes.dia_vencimento`). A
  `Frequencia` avança e recua pelo mês e põe a data nesse dia, ou no último dia do mês quando ele é mais
  curto: a de 31 cai em 28/02 e volta a 31/03. Antes, somar um mês à data anterior fazia a recorrente
  do dia 31 ficar no 28 para sempre depois de fevereiro, e o lançador gravava a data já escorregada. O
  dia vem da data informada; numa edição, a data que é o próprio dia de referência ajustado ao mês
  (28/02 para quem é do dia 31) mantém o dia, e qualquer outra o troca. Semanal e quinzenal ignoram o
  dia. As recorrentes que já existiam receberam o dia do `proximo_vencimento`, então a que já tinha
  escorregado para o 28 precisa de uma edição com a data certa. O campo não sai no DTO: o
  contrato com o PrismaWeb não mudou.
- **Recorrente que lança sozinha** (`lancarAutomaticamente`). Ligada e ativa, ela vira uma receita ou
  despesa `PAGO` de verdade em cada data, na conta ou no cartão dela, com a categoria e o valor da
  recorrente e `lancamentos.id_recorrente` apontando para ela (`LancamentoResponseDTO.recorrente`, com `id` e
  `frequencia`, e `ItemFaturaResponseDTO.idRecorrente`). Quem lança é o `LancamentoRecorrenteService`: o
  `LancamentoRecorrenteAgendador` o chama às 00:01 e ao subir a aplicação (fora do perfil `test`, para a
  suíte não gravar fora da transação), e salvar ou editar a recorrente o chama na hora, para a data de
  hoje entrar sem esperar a madrugada. No cartão de crédito a despesa entra na fatura pelo mesmo caminho
  de qualquer compra no cartão, sem regra nova; no cartão de débito ela sai da conta dele; em conta, o
  saldo muda na hora; no vale, muda o saldo do vale. A recorrente pausada não lança, e ligar a opção
  exige categoria (no formulário do PrismaWeb e no `CHECK`
  `recorrentes_lancamento_automatico_categoria_check`), porque todo lançamento tem categoria. Depois de
  lançar, o banco guarda em `proximo_vencimento` a data seguinte à última lançada, e é isso que impede
  lançar duas vezes. Ao ligar ou retomar, a data é avançada até hoje antes de lançar: data que já passou
  não é lançada para trás. Também não lança quando já existe, na mesma origem, do mesmo tipo e na mesma
  ocorrência (mesmo mês, ou três dias para semanal e quinzenal), um lançamento ligado à recorrente ou
  com a mesma descrição — é o caso de quem lançava à mão e ligou a opção. O lançamento gerado se edita e
  se exclui como qualquer outro (um aumento de preço num mês só se corrige nele), e excluir a
  recorrente mantém os lançamentos (`ON DELETE SET NULL`). A recorrente que lança sozinha não gera o
  aviso, porque não há nada a lançar à mão, e o aviso e a previsão reconhecem o lançamento pelo vínculo
  antes de comparar a descrição. `OrigemResponseDTO.tipoCartao` existe para o formulário saber quando a origem é
  cartão de crédito ou vale.
- **`LancamentoRequestDTO.repeticao` transforma o lançamento no primeiro de uma série.** Com uma
  `Frequencia`, o `LancamentoService` grava o lançamento e chama `RecorrenteService.repetir`, que cria a
  recorrente ativa e automática com os dados dele, a próxima data a partir da do lançamento (avançada
  até hoje) e liga os dois. Vale ao criar e ao editar um lançamento solto; num lançamento que já tem
  recorrente o campo é ignorado, e numa transferência é recusado (`400`).
- **Lançamento em cartão de vale move o saldo do vale.** Receita `PAGO` soma e despesa `PAGO` tira de
  `cartoes.saldo`, ao criar, editar e excluir, do mesmo jeito que a conta. Receita aceita vale como
  origem, e não cartão de crédito. Lançamentos de vale gravados antes disso não foram recalculados: o
  saldo digitado no cadastro do cartão continua valendo como ponto de partida.
- `faturaAtual` do dashboard vem `null` quando nenhum cartão teve movimento no mês.
- **No mês corrente, fatura do mês paga cede o card à seguinte.** `faturaEmDestaque` monta as faturas
  que fecham no mês; se o recorte é o mês de hoje e todas estão `PAGA` (ou não há nenhuma), devolve as
  do mês seguinte. Fatura aberta quitada ("Paga até agora") não cede, porque ainda recebe compras, e
  mês passado nunca avança. `FaturaResponseDTO.mes` diz de qual fatura se trata, para o card trocar o rótulo.
- `GET /v1/sistema/versao` lê o `BuildProperties` gerado pelo `buildInfo()` do `build.gradle.kts`, que
  grava `build.time` já truncado em segundos e um `build.data` extra, a mesma data em
  `dd/MM/uuuu - HH:mm:ss`. O `banner.txt` mostra essas duas linhas no start porque o
  `spring.config.import` carrega o `build-info.properties` no Environment antes do banner — é a única
  forma de o banner enxergar valores do build. O import é `optional:`, então a falta do arquivo não
  derruba a configuração; quem derruba é o `SistemaService`, que injeta `BuildProperties`, e esse bean
  só existe quando o `build-info.properties` está no classpath. Rodar a aplicação fora do Gradle, sem
  esse arquivo, impede o contexto de subir e deixa os `${build.*}` do banner sem resolver.
- O banner sai pelo `System.out`, que no Windows usa a página de código do console e corrompe os
  acentos — as linhas de log escapam disso porque o Log4j2 grava UTF-8 direto. Por isso o `bootRun`
  leva `-Dstdout.encoding=UTF-8` e `-Dstderr.encoding=UTF-8` nos `jvmArgs`, e o `ENTRYPOINT` do
  `Dockerfile` leva os mesmos dois. Texto com acento é para funcionar; não troque a palavra.
- Toda leitura de `GET` dos services passa pelo cache do Redis (`@Cacheable`), com um cache por recurso
  (`contas`, `faturas`, `dashboard`…) e TTL de 15 minutos; só a versão do sistema fica de fora. A chave,
  montada no `RedisConfig`, leva a data de hoje, a geração, o método e os parâmetros, porque quase todo cálculo
  depende de `LocalDate.now()` e a virada do dia não pode servir o resultado de ontem. Cada escrita
  limpa com `@CacheEvict(allEntries = true)` todos os caches que leem a tabela alterada — lançamento
  mexe em saldo, fatura, previsão, avisos, orçamento, dashboard e relatório, então leva todos eles. As
  listas repetidas são anotações compostas em `config/cache` (`@LimparCachesDeLancamento`,
  `...DeFatura`, `...DeCartao`, `...DeConta`, `...DeInvestimento`, `...DeMeta`, `...DeOrcamento`), e a
  lista é escrita uma vez só; a de uso único fica direto no método. O lançador automático usa
  `@LimparCachesDeLancamento(condition = "#result > 0")` e só limpa quando lançou algo. Um `GET` novo ou
  uma leitura nova de outra tabela exige revisar essas anotações. A exceção ao `@Cacheable` é a
  listagem de avisos, descrita acima.
- **As respostas saem comprimidas** (`server.compression.enabled`) para quem pede `gzip`: o dashboard de
  12 meses cai de 19 KB para 3,4 KB.
- O cache nunca derruba a API. Com o Redis fora, o `errorHandler` do `RedisConfig` registra a falha e a
  leitura vai ao banco; o Lettuce recusa comandos enquanto está desconectado e desiste em 2 segundos, em
  vez dos 60 do padrão. Uma limpeza que falha não pode deixar dado velho para quando o Redis voltar: a
  chave leva também uma geração, iniciada no instante em que a aplicação sobe e incrementada a cada
  falha de limpeza, e a chave velha nunca mais é lida. Por isso as gravações no cache são imediatas
  (`immediateWrites`): no modo assíncrono padrão, a falha da limpeza some sem chegar ao handler.
- O valor vai para o Redis em JSON, sem `Serializable`. O `TypeResolverBuilder` montado no `RedisConfig` grava o tipo em tudo que não
  é primitivo, inclusive records e as listas finais de `.toList()`, e registra qualquer `List` como
  `ArrayList`, porque a view de `.reversed()` não tem como ser reconstruída. Campo de DTO precisa voltar
  do JSON como saiu: um `LocalDate` com `@JsonFormat(pattern = "yyyy-MM")` quebra a leitura do cache,
  e o tipo certo é `YearMonth`.
- Os testes cobrem controllers, services e repositórios: um teste por endpoint, por método público de
  service e por método próprio de repositório, rodando sobre o banco populado pela carga de teste. Eles
  pegaram a falta da extensão `unaccent`, usada pelas buscas de lançamentos e metas e criada no topo da
  `V1.0`.