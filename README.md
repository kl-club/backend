# KL Club Backend

API REST do KL Club, projeto do 3º semestre de ADS. Atende três frontends: o cadastro de clientes, o totem de pedidos e o dashboard administrativo.

O sistema cobre clientes (usuários), funcionários, categorias, produtos, combos, recompensas e pedidos com programa de pontos. Os pedidos incluem a criação pelo totem e, no painel administrativo, a gestão do dia, o histórico e o dashboard.

## Tecnologias

- Java 21
- Spring Boot 4.1.1 (Web MVC, Data JPA, JDBC e Validation)
- MySQL 8
- Maven (com Maven Wrapper)
- springdoc-openapi 3.1.0 (Swagger)

## Como rodar

### Com Docker (recomendado)

O `docker-compose.yml` da raiz deste repositório sobe o MySQL (já com dados de exemplo), esta API, o `frontend-dashboard`, o `frontend-pedidos` e o `frontend-cadastro-clientes` com um comando, sem instalar Java, Maven, Node nem MySQL. Precisa só do Git e do Docker Desktop.

O compose constrói os fronts a partir de `../frontend-dashboard`, `../frontend-pedidos` e `../frontend-cadastro-clientes`. Clone os quatro repositórios lado a lado, com esses nomes exatos de pasta:

```bash
mkdir kl-club && cd kl-club
git clone https://github.com/kl-club/backend.git
git clone https://github.com/kl-club/frontend-dashboard.git
git clone https://github.com/kl-club/frontend-pedidos.git
git clone https://github.com/kl-club/frontend-cadastro-clientes.git
```

```
kl-club/
├── backend/              # este repositório (docker-compose.yml)
├── frontend-cadastro-clientes/
├── frontend-dashboard/
└── frontend-pedidos/
```

```bash
cd backend
docker compose up -d --build   # a primeira vez leva alguns minutos (compila a API e os fronts)
docker compose logs -f backend # acompanha a API até ela subir
```

Para entrar no dashboard, use um funcionário do seed, por exemplo `juliana.ribeiro@klclub.com.br` com a senha `Senha@123`.

| Serviço | Endereço no host |
|---|---|
| API | `http://localhost:8080` (Swagger em `/swagger-ui.html`) |
| Dashboard | `http://localhost:5173` |
| Totem | `http://localhost:5174/totem` |
| Cadastro de clientes | `http://localhost:5175/cadastro` |
| MySQL | `localhost:3307` (usuário `newuser`, senha `1234`) |

- O MySQL cria o banco com o `db/script.sql` e o `db/inserts_kl_club.sql`.
- O MySQL roda num container próprio (`mysql:8.4`) e expõe a porta 3307, para não conflitar com um MySQL local na 3306. Os dados ficam no volume `kl-club_mysql-data`.
- Os dois scripts rodam só na primeira subida, com o volume vazio, e os pedidos do seed ganham a data desse dia. Para recriar o banco com o seed, rode `docker compose down -v` e suba de novo (isso apaga os dados; para só atualizar o schema, veja a migração abaixo).
- A API só sobe depois que o MySQL termina os scripts (healthcheck). Ela recebe o banco pelas variáveis `DB_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD`, sem mudar o `application.properties`.
- Os fronts são servidos pelo nginx nas portas 5173, 5174 e 5175, então o CORS atual já os libera.
- As portas 3307, 8080, 5173, 5174 e 5175 precisam estar livres. Um `npm run dev` de um front aberto na mesma porta faz o navegador abrir o dev server em vez do container.
- Depois de um `git pull`, rode `docker compose up -d --build` de novo. `docker compose down` para tudo e mantém o banco; `docker compose down -v` apaga o banco, que volta ao seed na próxima subida.

#### Atualizando um volume criado antes da troca de pontos

Quem subiu o compose antes de dezembro/2026 tem um banco sem a tabela `recompensa`: a API reinicia sem parar, com `Schema-validation: missing column` no log. Para atualizar **sem perder os dados**, rode na raiz deste repositório (os comandos funcionam no PowerShell e no bash):

```bash
docker compose up -d mysql
docker compose cp db/migracoes/2026-12-troca-de-pontos.sql mysql:/tmp/migracao.sql
docker compose exec mysql sh -c "mysql -unewuser -p1234 --default-character-set=utf8mb4 kl_club < /tmp/migracao.sql"
docker compose up -d --build
```

A migração pode ser rodada mais de uma vez e não cria recompensas (cadastre-as em `POST /recompensas`).

#### Atualizando um banco criado antes dos combos

O sintoma é o mesmo (`Schema-validation: missing table [combo]`). Se o banco também não tem a troca de pontos, rode antes os comandos acima.

```bash
docker compose up -d mysql
docker compose cp db/migracoes/2026-12-combos.sql mysql:/tmp/combos.sql
docker compose exec mysql sh -c "mysql -unewuser -p1234 --default-character-set=utf8mb4 kl_club < /tmp/combos.sql"
docker compose up -d --build
```

Não cria combos de exemplo. Para um MySQL fora do Docker, rode o mesmo arquivo com o cliente `mysql`. Se os dados não importam, `docker compose down -v` e subir de novo também resolve.

O `service/Dockerfile` gera a imagem da API em dois estágios: o Maven (`maven:3.9-eclipse-temurin-21`) compila o jar sem rodar os testes, e o runtime usa só o JRE (`eclipse-temurin:21-jre`), com `TZ=America/Sao_Paulo`.

Para rodar só a imagem da API, contra um MySQL fora do Docker:

```bash
cd service
docker build -t kl-club-backend .
docker run --rm -p 8080:8080 -e DB_URL="jdbc:mysql://host.docker.internal:3306/kl_club?useSSL=false&serverTimezone=America/Sao_Paulo&allowPublicKeyRetrieval=true" kl-club-backend
```

### Sem Docker

#### Pré-requisitos

- JDK 21
- MySQL em `localhost:3306`

#### Banco de dados

A aplicação usa `spring.jpa.hibernate.ddl-auto=validate`, ou seja, não cria as tabelas sozinha e não sobe se elas não existirem ou divergirem das entidades.

1. Crie o banco `kl_club` com o script de criação (`db/script.sql`) e, se quiser dados de exemplo, rode depois o `db/inserts_kl_club.sql`.
2. Crie um usuário no MySQL com as credenciais definidas em `service/src/main/resources/application.properties`.

O `script.sql` começa com `DROP DATABASE`: rodá-lo de novo apaga todos os dados. O `inserts_kl_club.sql` traz um recorte do cardápio da KD Lanches para demonstração (12 categorias do cardápio e 21 produtos, 3 deles indisponíveis, mais a categoria `Combos` com 2 combos de exemplo), 3 recompensas de exemplo (Suco de Laranja por 10 pontos, Bauru por 20 e Açaí na Tigela Médio por 30) e cria pedidos com a data de hoje e de ontem, para o dashboard e a gestão não ficarem vazios. Nos dados de exemplo, todos os funcionários usam a senha `Senha@123`.

Para usar outro endereço de banco, defina a variável de ambiente `DB_URL`.

#### Aplicação

Os comandos do Maven rodam na pasta `service/`:

```bash
cd service
./mvnw spring-boot:run
```

No Windows, use `mvnw.cmd spring-boot:run`.

A API sobe em `http://localhost:8080`, e o Swagger fica em `http://localhost:8080/swagger-ui.html`. Todas as rotas estão documentadas no Swagger, com as regras, os parâmetros, cada resposta possível (sucesso e erros, com o `codigo`) e exemplos iguais às respostas reais. Os DTOs mostram descrição e exemplo de cada campo.

O CORS (`Config/CorsConfig.java`) libera chamadas do navegador vindas de `http://localhost` em qualquer porta, para os frontends rodarem com o Vite (o dashboard na 5173, o totem na 5174 e o cadastro de clientes na 5175).

#### Outros comandos

```bash
./mvnw clean test-compile   # compila o código e os testes, sem precisar de banco
./mvnw test                 # exige MySQL ativo com as tabelas criadas
./mvnw test "-Dtest=*ServiceTest*"   # só os testes unitários das services, sem banco
./mvnw verify               # testes + cobertura (exige MySQL); falha se a meta não for atingida
```

O `verify` gera dois relatórios de cobertura:

- `target/site/cobertura/index.html`: resumo em português. Mostra primeiro se a meta foi atingida (branches das services, propriedade `cobertura.minimo` do `pom.xml`, hoje 50%), depois os números da camada Service, cada service com os métodos e as linhas ainda sem teste, a tabela de todas as camadas e um glossário. É gerado por `ferramentas/RelatorioCobertura.java` a partir do `jacoco.xml`, antes do `jacoco:check`, então também sai quando a meta falha. Com `-DskipTests` ele não é gerado.
- `target/site/jacoco/index.html`: o relatório padrão do JaCoCo, com o código linha a linha. Os números de linha do resumo levam até ele.

## Rotas

### Usuários (clientes)

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/usuarios` | Cadastra um cliente. CPF válido e telefone com 11 dígitos, ambos únicos |
| `GET` | `/usuarios/verificar` | Informa se o CPF e/ou o telefone já estão em uso. Recebe `cpf`, `telefone` ou os dois; o não informado vem `null` |
| `POST` | `/usuarios/login` | Identifica o cliente pelo CPF e devolve os dados dele, sem senha nem token |
| `GET` | `/usuarios` | Lista os clientes com os pedidos de cada um |
| `GET` | `/usuarios/{id}` | Busca um cliente com os pedidos |
| `PATCH` | `/usuarios/{id}` | Atualiza o nome e/ou o telefone |
| `GET` | `/usuarios/{id}/pontos` | Saldo de pontos do cliente |
| `GET` | `/usuarios/{id}/pedidos` | Pedidos do cliente, mais recentes primeiro |
| `GET` | `/usuarios/{id}/pedidos/{pedidoId}` | Um pedido do cliente |
| `GET` | `/usuarios/{id}/resumo` | Quantidade de pedidos, total gasto, pontos e último pedido |

### Funcionários

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/funcionarios` | Lista os funcionários |
| `POST` | `/funcionarios` | Cadastra um funcionário, que nasce ativo |
| `PUT` | `/funcionarios/{id}` | Edita nome, email e nível |
| `DELETE` | `/funcionarios/{id}` | Desativa um funcionário, sem apagar o registro (responde `204`) |
| `PATCH` | `/funcionarios/{id}/senha` | Troca a senha, exigindo a senha atual (responde `204`) |
| `POST` | `/funcionarios/login` | Valida email e senha. Funcionário desativado não entra |

### Categorias

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/categorias` | Lista as categorias, ativas e inativas |
| `POST` | `/categorias` | Cadastra uma categoria, que nasce ativa |
| `PUT` | `/categorias/{id}` | Atualiza o nome de uma categoria |
| `PATCH` | `/categorias/{id}/ativo` | Ativa ou desativa uma categoria |

### Produtos

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/produtos` | Lista os produtos, com os filtros opcionais `categoria` e `disponibilidade` |
| `GET` | `/produtos/{id}` | Busca um produto |
| `POST` | `/produtos` | Cadastra um produto, que nasce disponível |
| `PUT` | `/produtos/{id}` | Atualiza os dados de um produto, exceto a disponibilidade |
| `PATCH` | `/produtos/{id}/disponibilidade` | Altera a disponibilidade de um produto |

### Pedidos

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/pedidos` | Cria um pedido. Recebe os itens (`idProduto` e `quantidade`), os combos (`idCombo` e `quantidade`, opcional), as recompensas trocadas por pontos (`idRecompensa` e `quantidade`, opcional) e os dados do pedido; preço, total, pontos, pontos gastos, status e data são calculados pela API |
| `GET` | `/pedidos/{id}` | Busca um pedido, com cliente, itens e combos |
| `GET` | `/pedidos/gestao/novos` | Pedidos de hoje em `PENDENTE` ou `PAGO`, mais antigos primeiro |
| `GET` | `/pedidos/gestao/em-preparo` | Pedidos de hoje em `EM_PREPARO`, mais antigos primeiro |
| `GET` | `/pedidos/gestao/prontos` | Pedidos de hoje em `PRONTO_PARA_RETIRADA`, mais antigos primeiro |
| `GET` | `/pedidos/gestao/concluidos` | Pedidos de hoje em `CONCLUIDO`, mais recentes primeiro (pela hora do pedido) |
| `PATCH` | `/pedidos/{id}/avancar` | Move o pedido para o próximo status |
| `PATCH` | `/pedidos/{id}/cancelar` | Cancela um pedido `PENDENTE` ou `PAGO` |
| `GET` | `/pedidos/historico` | Histórico paginado, com filtros opcionais por código, nome do cliente, datas e modalidade, e ordenação por valor |
| `GET` | `/pedidos/dashboard/kpis` | Faturamento, pedidos, ticket médio e clientes atendidos do período, com o valor do período anterior e a variação (`faturamentoAnterior`, `variacaoPedidos`, `variacaoFaturamento`, `variacaoTicketMedio`) |
| `GET` | `/pedidos/dashboard/tabela` | Pedidos do período, paginados, inclusive os cancelados |
| `GET` | `/pedidos/dashboard/pagamentos` | Valor e percentual de cada forma de pagamento no período |
| `GET` | `/pedidos/dashboard/produtos-mais-vendidos` | Os 5 mais vendidos no período, entre produtos e combos (`tipo`: `PRODUTO` ou `COMBO`; no combo, `idProduto` vem `null` e `idCombo` preenchido) |


### Combos

Pacote de produtos com preço e pontos próprios, definidos pelo admin.

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/combos` | Lista por nome, com categoria e produtos. Filtros opcionais `categoria` e `ativo` |
| `GET` | `/combos/{id}` | Busca um combo |
| `POST` | `/combos` | Cadastra: `nome`, `idCategoria`, `preco`, `pontuacao`, `descricao` e `imagem` (opcionais) e `produtos` (`idProduto` e `quantidade`). Nasce ativo |
| `PUT` | `/combos/{id}` | Atualiza os dados e a composição, sem alterar o status |
| `PATCH` | `/combos/{id}/ativo` | Ativa ou desativa (não há exclusão) |

- Nome único entre os combos. Preço maior que zero e pontos zero ou mais, sem comparação com a soma dos produtos.
- Até 50 produtos, cada um uma vez, com quantidade de 1 a 99, somando pelo menos 2 unidades.
- `disponivel` é `true` só com o combo ativo e todos os produtos disponíveis. O `POST /pedidos` recusa o combo indisponível. A categoria inativa não bloqueia a venda.
- O cadastro de combos fica na tela "Combos" do `frontend-dashboard`.
- No pedido, o combo vai em `combos` e volta como linha própria (não vira item), com a cópia do nome, do preço, dos pontos e dos produtos da compra. Todas as rotas que devolvem pedidos trazem `combos`. O combo não é trocado por pontos.

### Recompensas (troca de pontos)

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/recompensas` | Lista as recompensas, dos menores aos maiores custos, com os dados atuais do produto. Filtro opcional `ativo` (o totem usa `ativo=true`) |
| `GET` | `/recompensas/{id}` | Busca uma recompensa |
| `POST` | `/recompensas` | Cadastra um produto como recompensa (`idProduto` e `pontosNecessarios`). Nasce ativa; cada produto tem no máximo uma |
| `PUT` | `/recompensas/{id}` | Atualiza o produto e o custo em pontos, sem alterar o status |
| `PATCH` | `/recompensas/{id}/ativo` | Ativa ou desativa a recompensa |

A troca em si acontece em `POST /pedidos`: o cliente informa as recompensas no campo `recompensas` do pedido.

## Regras principais

- **Pedido sem cadastro:** o cliente é opcional. Pedido sem cliente não gera pontos.
- **Status do pedido:** `PENDENTE` ou `PAGO` → `EM_PREPARO` → `PRONTO_PARA_RETIRADA` → `CONCLUIDO`. Só pedidos `PENDENTE` ou `PAGO` podem ser cancelados.
- **Status inicial:** pedidos em `DINHEIRO` nascem `PENDENTE` (pagamento no balcão); os demais nascem `PAGO`.
- **Pontos ganhos:** cada produto tem uma pontuação. Os pontos de um pedido contam no saldo do cliente a partir de `PAGO` e deixam de contar se ele for cancelado.
- **Troca de pontos:** o saldo do cliente é pontos ganhos menos pontos gastos (`GET /usuarios/{id}/pontos` e `/resumo`). Os pontos gastos ficam no pedido (`pontosGastos`) e contam desde `PENDENTE` (o pedido em dinheiro já reserva os pontos); só o cancelamento os devolve.
- **Recompensas no pedido:** vão em `recompensas` no `POST /pedidos`, entram como itens com `recompensa: true`, preço 0 e sem gerar pontos. Exigem cliente (`idUsuario`), recompensa ativa com o produto disponível e saldo suficiente. A conferência do saldo trava a linha do cliente, então dois pedidos simultâneos não gastam o mesmo saldo duas vezes. O pedido precisa ter ao menos um item, um combo ou uma recompensa, e o mesmo produto pode entrar pago e como recompensa.
- **Pedido de valor 0:** o pedido só com recompensas nasce sempre `PAGO`, mesmo em `DINHEIRO`.
- **Valores do pedido:** cada item guarda o preço e a pontuação do produto no momento da compra. Mudanças posteriores no produto não alteram pedidos antigos. Os itens não podem ser alterados depois da criação.
- **Dia do pedido:** as listas do dia e o dashboard usam o horário de São Paulo.
- **Dashboard:** `periodo` = `HOJE`, `ONTEM`, `SEMANA` (da segunda até hoje), `MES` e `ANO` (do início até hoje), no horário de São Paulo. A comparação é com ontem inteiro (HOJE), anteontem (ONTEM) ou os mesmos dias do período anterior (SEMANA, MES, ANO; o anterior nunca passa do fim do seu mês ou ano). Os campos de comparação vêm `null` quando o período anterior não teve pedidos. Pedidos `CANCELADO` ficam fora dos números, mas aparecem na tabela.
- **Paginação:** `pagina` começa em 1 (padrão 1) e `tamanho` vai de 1 a 50 (padrão 10). A resposta vem em `{ conteudo, pagina, tamanho, total, totalPaginas }`.

## Erros

As respostas de erro usam o formato `ProblemDetail`, com a propriedade `codigo` para identificar o caso sem depender do texto. Erros de validação trazem os campos em `erros`:

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Dados inválidos",
  "instance": "/funcionarios",
  "codigo": "DADOS_INVALIDOS",
  "erros": { "email": "O email é inválido" }
}
```

| HTTP | `codigo` | Quando |
|---|---|---|
| 400 | `DADOS_INVALIDOS` | Corpo inválido, malformado ou com valor de enum desconhecido |
| 400 | `PARAMETRO_INVALIDO` | Parâmetro da URL ausente, com tipo errado ou fora das regras (período, paginação, datas, ordenação) |
| 400 | `PRODUTO_REPETIDO` | O mesmo produto aparece mais de uma vez nos itens do pedido |
| 400 | `RECOMPENSA_EXIGE_CLIENTE` | Pedido com recompensas sem `idUsuario` |
| 400 | `PARAMETRO_INVALIDO` | Também: pedido sem itens, combos nem recompensas, ou a mesma recompensa repetida |
| 400 | `COMBO_INVALIDO` | Combo com produto repetido ou menos de 2 unidades, ou o mesmo combo duas vezes no pedido |
| 401 | `CREDENCIAIS_INVALIDAS` | Email ou senha inválidos, ou funcionário desativado |
| 401 | `SENHA_ATUAL_INVALIDA` | Senha atual errada na troca de senha |
| 404 | `USUARIO_NAO_ENCONTRADO`, `FUNCIONARIO_NAO_ENCONTRADO`, `CATEGORIA_NAO_ENCONTRADA`, `PRODUTO_NAO_ENCONTRADO`, `PEDIDO_NAO_ENCONTRADO`, `RECOMPENSA_NAO_ENCONTRADA`, `COMBO_NAO_ENCONTRADO` | Registro inexistente |
| 404 | `ROTA_NAO_ENCONTRADA` | Rota inexistente |
| 405 | `METODO_NAO_PERMITIDO` | Método HTTP não aceito pela rota |
| 409 | `USUARIO_CPF_EXISTENTE`, `USUARIO_TELEFONE_EXISTENTE`, `FUNCIONARIO_EMAIL_EXISTENTE`, `CATEGORIA_NOME_EXISTENTE`, `PRODUTO_NOME_EXISTENTE`, `RECOMPENSA_JA_CADASTRADA`, `COMBO_NOME_EXISTENTE` | Valor que precisa ser único já está em uso |
| 409 | `PRODUTO_INDISPONIVEL` | Pedido com produto indisponível |
| 409 | `RECOMPENSA_INDISPONIVEL` | Recompensa inativa ou com o produto indisponível |
| 409 | `COMBO_INDISPONIVEL` | Combo inativo ou com algum produto indisponível |
| 409 | `PONTOS_INSUFICIENTES` | O saldo do cliente não cobre as recompensas do pedido |
| 409 | `TRANSICAO_INVALIDA` | Avançar ou cancelar um pedido em status que não permite |
| 409 | `DADO_JA_CADASTRADO` | Violação de integridade no banco |

Dois erros de `/usuarios` ainda saem sem `codigo` (ver [Limitações atuais](#limitações-atuais)).

## Estrutura

O código fica em `service/src/main/java/kl/club/service/`:

| Pacote | Responsabilidade |
|---|---|
| `Controller` | Rotas REST |
| `Service` | Regras de negócio |
| `Repository` | Acesso ao banco com Spring Data JPA |
| `Exception` | Exceções de negócio (`NegocioException` e subclasses) e `GlobalExceptionHandler` |
| `Model.DTO` | Contratos de entrada e saída da API |
| `Model.Entity` | Entidades JPA |
| `Model.enums` | Enums de domínio |
| `Model.Mapper` | Conversão entre DTO e entidade |
| `Config` | Configuração do Swagger e do CORS, e os exemplos de erro do Swagger (`SwaggerExemplos`) |

## Limitações atuais

- As rotas não têm autenticação. O login de clientes e funcionários só confere os dados e não gera token.
- O CORS só libera origens `http://localhost`. Um ambiente publicado precisa incluir a própria origem em `CorsConfig`.
- As senhas de funcionários são gravadas em texto puro. Não use dados reais.
- Não há integração de pagamentos: o status inicial do pedido depende só da forma de pagamento, e o cancelamento não estorna o pagamento (só devolve os pontos gastos ao saldo).
- Não há resgate fora do pedido: a troca de pontos só acontece dentro de `POST /pedidos`, e não existe extrato de pontos (o saldo vem da soma dos pedidos).
- O dashboard não tem meta de faturamento, e o pedido não registra a origem (totem ou balcão).
- Dois erros de `/usuarios` não passam pelo tratamento padrão e saem sem `codigo`: "Informe pelo menos um campo para atualização" e "Pedido não encontrado para este usuário".
- As oito services têm testes unitários (JUnit 5 + Mockito, sem banco): Pedido, Dashboard, Usuario, Produto, Categoria, Funcionario, Recompensa e Combo. O `contextLoads` exige MySQL. Cobertura medida pelo JaCoCo em `Service/*`: 99,8% das linhas e 98,4% dos branches; no projeto todo, 83,9% das linhas (controllers e `GlobalExceptionHandler` ainda sem teste). Medido em 09/12/2026 com `mvnw test "-Dtest=*ServiceTest*" jacoco:report`.
