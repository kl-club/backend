package kl.club.service.Controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kl.club.service.Config.SwaggerExemplos;
import kl.club.service.Model.DTO.ComboAtivoRequestDTO;
import kl.club.service.Model.DTO.ComboRequestDTO;
import kl.club.service.Model.DTO.ComboResponseDTO;
import kl.club.service.Model.DTO.ErroResponseDTO;
import kl.club.service.Service.ComboService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Combos", description = "Pacotes de produtos com preço e pontos próprios. A venda acontece em POST /pedidos.")
@RestController
@RequestMapping("/combos")
public class ComboController {

    private final ComboService comboService;

    public ComboController(ComboService comboService) {
        this.comboService = comboService;
    }

    @Operation(
            summary = "Listar combos",
            description = """
                    Retorna os combos por ordem de nome, com a categoria e os dados atuais dos produtos.

                    Filtros opcionais:
                    - categoria: ID da categoria.
                    - ativo: true ou false.

                    "disponivel" é true só se o combo está ativo e todos os produtos estão disponíveis.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Combos listados com sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = ComboResponseDTO.class))
                    )
            )
    })
    @Parameter(name = "categoria", in = ParameterIn.QUERY, description = "ID da categoria", example = "13")
    @Parameter(name = "ativo", in = ParameterIn.QUERY, description = "Filtra pelo status do combo", example = "true")
    @GetMapping
    public ResponseEntity<List<ComboResponseDTO>> listarCombos(@RequestParam(required = false) Integer categoria,
                                                               @RequestParam(required = false) Boolean ativo) {
        return ResponseEntity.status(200).body(comboService.listar(categoria, ativo));
    }

    @Operation(
            summary = "Buscar combo",
            description = """
                    Retorna o combo com a categoria e os produtos.
                    """
    )
    @Parameter(name = "id", in = ParameterIn.PATH, description = "ID do combo", example = "1", required = true)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Combo encontrado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ComboResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Combo não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.COMBO_NAO_ENCONTRADO)
                    )
            )
    })
    @GetMapping("/{id}")
    public ResponseEntity<ComboResponseDTO> buscarCombo(@PathVariable Integer id) {
        return ResponseEntity.status(200).body(comboService.buscar(id));
    }

    @Operation(
            summary = "Cadastrar combo",
            description = """
                    Cadastra um combo, que nasce ativo.

                    Regras:
                    - Nome único entre os combos, até 100 caracteres.
                    - Categoria obrigatória e existente.
                    - Preço maior que zero e pontos zero ou mais, definidos pelo admin (sem comparação com a soma dos produtos).
                    - Até 50 produtos, cada um uma única vez com quantidade de 1 a 99, somando pelo menos 2 unidades.
                    - Produto indisponível é aceito: o combo fica indisponível até ele voltar.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Combo cadastrado com sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ComboResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados ou composição inválidos",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = {
                                    @ExampleObject(name = "Dados inválidos", value = SwaggerExemplos.COMBO_DADOS_INVALIDOS),
                                    @ExampleObject(name = "Composição inválida", value = SwaggerExemplos.COMBO_COMPOSICAO_INVALIDA)
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Produto ou categoria não encontrados",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = {
                                    @ExampleObject(name = "Produto não encontrado", value = SwaggerExemplos.COMBO_PRODUTO_NAO_ENCONTRADO),
                                    @ExampleObject(name = "Categoria não encontrada", value = SwaggerExemplos.COMBO_CATEGORIA_NAO_ENCONTRADA)
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Nome de combo já cadastrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.COMBO_NOME_EXISTENTE)
                    )
            )
    })
    @PostMapping
    public ResponseEntity<ComboResponseDTO> cadastrarCombo(@RequestBody @Valid ComboRequestDTO requestDTO) {
        return ResponseEntity.status(201).body(comboService.cadastrar(requestDTO));
    }

    @Operation(
            summary = "Atualizar combo",
            description = """
                    Atualiza todos os dados e a composição, com as mesmas regras do cadastro.

                    O status não é alterado (use PATCH /combos/{id}/ativo).
                    Pedidos já feitos mantêm o nome, o preço, os pontos e os produtos da compra.
                    """
    )
    @Parameter(name = "id", in = ParameterIn.PATH, description = "ID do combo", example = "1", required = true)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Combo atualizado com sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ComboResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados ou composição inválidos",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = {
                                    @ExampleObject(name = "Dados inválidos", value = SwaggerExemplos.COMBO_DADOS_INVALIDOS),
                                    @ExampleObject(name = "Composição inválida", value = SwaggerExemplos.COMBO_COMPOSICAO_INVALIDA)
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Combo, produto ou categoria não encontrados",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = {
                                    @ExampleObject(name = "Combo não encontrado", value = SwaggerExemplos.COMBO_NAO_ENCONTRADO),
                                    @ExampleObject(name = "Produto não encontrado", value = SwaggerExemplos.COMBO_PRODUTO_NAO_ENCONTRADO),
                                    @ExampleObject(name = "Categoria não encontrada", value = SwaggerExemplos.COMBO_CATEGORIA_NAO_ENCONTRADA)
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Nome de combo já cadastrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.COMBO_NOME_EXISTENTE)
                    )
            )
    })
    @PutMapping("/{id}")
    public ResponseEntity<ComboResponseDTO> atualizarCombo(@PathVariable Integer id,
                                                           @RequestBody @Valid ComboRequestDTO requestDTO) {
        return ResponseEntity.status(200).body(comboService.atualizar(id, requestDTO));
    }

    @Operation(
            summary = "Ativar ou desativar combo",
            description = """
                    Altera o status do combo. Não há exclusão: pedidos já feitos referenciam o combo.

                    Combo desativado continua na listagem sem filtro, e o POST /pedidos o recusa com COMBO_INDISPONIVEL.
                    """
    )
    @Parameter(name = "id", in = ParameterIn.PATH, description = "ID do combo", example = "1", required = true)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Status alterado com sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ComboResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Campo ativo ausente",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.COMBO_DADOS_INVALIDOS)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Combo não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.COMBO_NAO_ENCONTRADO)
                    )
            )
    })
    @PatchMapping("/{id}/ativo")
    public ResponseEntity<ComboResponseDTO> alterarAtivo(@PathVariable Integer id,
                                                         @RequestBody @Valid ComboAtivoRequestDTO requestDTO) {
        return ResponseEntity.status(200).body(comboService.alterarAtivo(id, requestDTO));
    }
}
