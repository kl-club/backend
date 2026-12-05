# Roteiro de testes: ComboService

Testes unitários (JUnit 5 + Mockito, sem Spring e sem banco). Dados em `ComboProvider`.

## listar() e buscar()

- [x] `@Test` Repassa os filtros e marca indisponível o combo com produto indisponível
- [x] `@Test` `ComboNaoEncontradoException` quando o ID não existe

## cadastrar()

- [x] `@Test` Cadastra com produtos e quantidades, aceitando produto indisponível
- [x] `@Test` Aceita 2 unidades de um único produto
- [x] `@ParameterizedTest` (`composicoesInvalidas`) `COMBO_INVALIDO` para produto repetido ou menos de 2 unidades
- [x] `@Test` Categoria inexistente, nome em uso e produto inexistente

## atualizar() e alterarAtivo()

- [x] `@Test` Mantém a linha do produto que continua, remove a que saiu e cria a nova
- [x] `@Test` Nome usado por outro combo
- [x] `@Test` Desativar deixa o combo indisponível

## Combos em PedidoService.criar() (`PedidoServiceTest`, classe `criarComCombos`)

- [x] Total e pontos usam o preço e os pontos do combo, com a cópia da composição
- [x] Sem cliente, o combo não gera pontos
- [x] Combo inativo, com produto indisponível, inexistente e repetido

## Ranking (`DashboardServiceTest`)

- [x] Mistura produtos e combos por quantidade e nome, limitado a 5
