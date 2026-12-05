# Roteiro de testes: RecompensaService

Testes unitários (JUnit 5 + Mockito, sem Spring e sem banco). Dados em `RecompensaProvider`.

## listar()

- [x] `@Test` Converte as recompensas com o produto e repassa o filtro `ativo`
- [x] `@Test` Devolve lista vazia quando não há recompensas

## buscar()

- [x] `@Test` Devolve a recompensa pelo ID
- [x] `@Test` Lança `RecompensaNaoEncontradaException` (`RECOMPENSA_NAO_ENCONTRADA`) quando o ID não existe

## cadastrar()

- [x] `@Test` Cadastra com o produto e o custo informados
- [x] `@Test` Lança `ProdutoNaoEncontradoException` sem salvar quando o produto não existe
- [x] `@Test` Lança `RecompensaProdutoExistenteException` (`RECOMPENSA_JA_CADASTRADA`) sem salvar quando o produto já tem recompensa

## atualizar()

- [x] `@Test` Atualiza produto e custo sem mexer no status
- [x] `@Test` Lança `RecompensaNaoEncontradaException` quando o ID não existe
- [x] `@Test` Lança `ProdutoNaoEncontradoException` quando o novo produto não existe
- [x] `@Test` Lança `RecompensaProdutoExistenteException` quando outra recompensa já usa o produto

## alterarAtivo()

- [x] `@ParameterizedTest` (`RecompensaProvider#valoresAtivo`) Grava o status informado
- [x] `@Test` Lança `RecompensaNaoEncontradaException` quando o ID não existe

## Troca de pontos em PedidoService.criar()

Os casos de resgate ficam em `PedidoServiceTest` (classe `criarComRecompensas`), com as fábricas de `PedidoProvider`:

- [x] Pedido só de recompensa: total 0, `PAGO` mesmo em `DINHEIRO`, pontos gastos debitados
- [x] Pedido misto: só os itens pagos entram no total e nos pontos; o mesmo produto vai pago e como recompensa
- [x] Gastar exatamente o saldo, descontando pontos já gastos
- [x] `PontosInsuficientesException` sem salvar
- [x] `RecompensaSemClienteException`, cliente inexistente, recompensa inexistente, inativa, com produto indisponível, repetida e pedido vazio
