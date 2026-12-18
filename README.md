# Planilha Financeira (JavaFX + Maven)

Uma única planilha editável, como um Excel automatizado: você digita direto nas
células e o saldo é recalculado junto.

## Colunas

| Coluna | Edição | Regra |
|---|---|---|
| Data | sim (DatePicker) | digitação mascarada `dd/mm/aaaa`; aceita sem barras (ex.: `01012026`), `d/M/yy` e `dd/MM` (ano atual); data inexistente não confirma |
| Descrição | sim | texto livre |
| Valor | sim | digitação em centavos: só os números, os dois últimos dígitos são os centavos (`12345` → `R$ 123,45`; Backspace desloca de volta); `+` = entrada (verde), sem sinal ou `-` = saída (vermelho); inválido não confirma |

Atalhos de edição (como planilha): digitar com a célula selecionada já abre a
edição com aquele caractere; `Tab` confirma e avança (Data → Descrição → Valor,
virando a linha), `Enter` confirma e desce, `Shift+Tab` volta, `Esc` cancela.
Sair do Valor da última linha pela direita ou para baixo cria uma linha nova
já aberta na Data — o botão `+ Nova linha` também abre a edição da Data.
Valor/data inválidos ficam sinalizados em vermelho e nunca viram zero/hoje
em silêncio.

A primeira linha criada automaticamente é `Saldo inicial`. Use o botão
`+ Nova linha` para incluir lançamentos e o botão `Excluir` na coluna Ações da
própria linha (ou a tecla `Delete` com a linha selecionada) para remover
lançamentos, sempre com confirmação. Entradas, saídas e saldo final aparecem
no rodapé.

Toda alteração salva automaticamente em `~/.financeiro-javafx/planilha.db` (SQLite).
Na startup, o Flyway aplica as migrations pendentes (`db/migration/V1__...`)
antes de qualquer acesso ao banco. Migration já aplicada nunca é editada: mudança de
schema sempre vira um novo arquivo versionado.

## Estrutura e desacoplamento

```
src/main/java/com/exemplo/financeiro/
├── MainApp.java                              # composition root: monta as camadas
├── controller/PlanilhaController.java        # só viewModel, sem serviço nem modelo
├── viewmodel/PlanilhaViewModel.java          # linhas e totais observáveis da tela
├── viewmodel/vo/LancamentoVO.java            # record: properties JavaFX de uma linha
├── viewmodel/vo/TotaisVO.java                # record: totais observáveis e formatados
├── service/PlanilhaService.java              # stateless, só repository; sem JavaFX nem IO
├── service/Totais.java                       # entradas, saídas e saldo calculados
├── repository/LancamentoRepository.java      # porta de persistência
├── repository/SqliteLancamentoRepository.java # SQLite via JDBC, caminho injetado
├── repository/MigracaoBanco.java             # roda o Flyway na startup, antes do repository
├── model/Lancamento.java                     # lançamento puro, sem JavaFX
├── cell/                                     # células da tabela (DataCell, DescricaoCell, ValorCell, AcaoCell, NavegacaoTabela)
└── formaters/                                # FormatadorData, FormatadorMoeda, ConversorValor, ConversorData
src/main/resources/
├── db/migration/V1__cria_lancamento.sql      # schema único (Flyway)
└── com/exemplo/financeiro/
    ├── planilha-view.fxml
    └── estilo.css
```

Fluxo de dependências:

```
MainApp (startup) -> MigracaoBanco (Flyway) -> SqliteLancamentoRepository
PlanilhaController -> PlanilhaViewModel -> PlanilhaService -> LancamentoRepository -> SqliteLancamentoRepository
```

`MainApp` cria o diretório do banco, roda `MigracaoBanco` (Flyway) e só então
monta repository, service e ViewModel e injeta o controller com
`FXMLLoader.setControllerFactory`: o FXML declara `fx:controller`, mas quem
devolve a instância é a fábrica, que passa `PlanilhaViewModel` via construtor.
O service não guarda lista: `PlanilhaController` chama `viewModel.carregar()`
no `initialize()`, e o ViewModel carrega dinamicamente do repository via service.

## Executar

Requer JDK 21 e Maven.

```bash
cd financeiro-javafx
mvn javafx:run
```

Para compilar sem abrir a janela:

```bash
mvn compile
```

Para gerar o jar executável (com `target/libs/`), que é a entrada do
jDeploy:

```bash
mvn package
java -jar target/financeiro-javafx-1.0.0.jar
```

## Distribuição com jDeploy

O app é distribuído como instaladores nativos para Windows, macOS e Linux
com o [jDeploy](https://www.jdeploy.com). A configuração fica no
`package.json` da raiz (seção `jdeploy`), o ícone em `icon.png` (512x512) e
a sincronização de versão entre `pom.xml` e `package.json` é feita pelo
`jdeploy-maven-plugin` durante o `mvn package`. Os campos `name` e
`description` do `pom.xml` também alimentam título e descrição do pacote, e
a propriedade `java.version` define a versão do Java entregue ao usuário —
por isso ela deve continuar igual a `maven.compiler.release` (21).

Pré-requisitos para publicar: JDK 21, Maven, Node.js/npm, jDeploy CLI
(`npm install -g jdeploy`), um repositório Git público e uma conta npm.
Antes do primeiro publish é preciso preencher `author`, `license` e
`repository` no `package.json` e conferir se o nome `financeiro-javafx`
está disponível no npm.

Comandos locais:

```bash
mvn package
jdeploy package   # gera bundles/instaladores em jdeploy/bundles e jdeploy/installers
jdeploy publish   # publica no npm (requer npm login)
```

A publicação contínua roda pelo GitHub Actions
(`.github/workflows/jdeploy.yml`): push de tag `v*` publica a release no
GitHub e o pacote no npm; push em branch `*-snapshot` publica um snapshot
no GitHub. É preciso cadastrar o secret `NPM_TOKEN` (token npm com
permissão de publish) no repositório. Cada release deve subir a versão no
`pom.xml` e no `package.json` e criar a tag correspondente, por exemplo
`v1.0.0`.

Depois de publicar, os usuários baixam o instalador pela página do projeto
no jDeploy e recebem atualizações automáticas na próxima abertura do app.
Os dados continuam em `~/.financeiro-javafx/planilha.db`, fora do diretório
de instalação.
