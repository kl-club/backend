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
import kl.club.service.Model.DTO.ErroResponseDTO;
import kl.club.service.Model.DTO.RecompensaAtivoRequestDTO;
import kl.club.service.Model.DTO.RecompensaRequestDTO;
import kl.club.service.Model.DTO.RecompensaResponseDTO;
import kl.club.service.Service.RecompensaService;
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

@Tag(
        name = "Recompensas",
        description = "Recompensas que o cliente troca por pontos do programa de fidelidade. "
                + "A troca em si acontece em POST /pedidos."
)
@RestController
@RequestMapping("/recompensas")
public class RecompensaController {

    private final RecompensaService recompensaService;

    public RecompensaController(RecompensaService recompensaService) {
        this.recompensaService = recompensaService;
    }

    @Operation(
            summary = "Listar recompensas",
            description = """
                    Retorna as recompensas com os dados atuais do produto, dos menores aos maiores custos em pontos.

                    Filtro opcional:
                    - ativo: true devolve só as recompensas que o cliente pode trocar (é o que o totem usa);
                      false, só as desativadas. Sem o filtro, todas.

                    A resposta traz também recompensas cujo produto está indisponível: o pedido recusa a troca.
                    Se não houver recompensas, retorna uma lista vazia.
                    """
    )
    @Parameter(name = "ativo", in = ParameterIn.QUERY, description = "Filtra pelo status da recompensa", example = "true")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Recompensas listadas com sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = RecompensaResponseDTO.class))
                    )
            )
    })
    @GetMapping
    public ResponseEntity<List<RecompensaResponseDTO>> listarRecompensas(@RequestParam(required = false) Boolean ativo) {
        return ResponseEntity.status(200).body(recompensaService.listar(ativo));
    }

    @Operation(
            summary = "Buscar recompensa",
            description = "Retorna a recompensa com os dados atuais do produto."
    )
    @Parameter(name = "id", in = ParameterIn.PATH, description = "ID da recompensa", example = "2", required = true)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Recompensa encontrada",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = RecompensaResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Recompensa não encontrada",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.RECOMPENSA_NAO_ENCONTRADA)
                    )
            )
    })
    @GetMapping("/{id}")
    public ResponseEntity<RecompensaResponseDTO> buscarRecompensa(@PathVariable Integer id) {
        return ResponseEntity.status(200).body(recompensaService.buscar(id));
    }

    @Operation(
            summary = "Cadastrar recompensa",
            description = """
                    Cadastra um produto como recompensa, com o custo em pontos para levar 1 unidade.

                    Regras:
                    - O produto precisa existir. Cada produto tem no máximo uma recompensa.
                    - Pontos necessários de 1 a 100000.
                    - A recompensa nasce ativa.
                    - O produto não precisa estar disponível agora: a troca é recusada enquanto ele estiver indisponível.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Recompensa cadastrada com sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = RecompensaResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados de cadastro inválidos",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.RECOMPENSA_DADOS_INVALIDOS)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Produto não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.RECOMPENSA_PRODUTO_NAO_ENCONTRADO)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "O produto já tem recompensa",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.RECOMPENSA_JA_CADASTRADA)
                    )
            )
    })
    @PostMapping
    public ResponseEntity<RecompensaResponseDTO> cadastrarRecompensa(@RequestBody @Valid RecompensaRequestDTO requestDTO) {
        return ResponseEntity.status(201).body(recompensaService.cadastrar(requestDTO));
    }

    @Operation(
            summary = "Atualizar recompensa",
            description = """
                    Atualiza o produto e o custo em pontos de uma recompensa existente, com as mesmas regras do cadastro.

                    O status não é alterado (use PATCH /recompensas/{id}/ativo).
                    Pedidos já feitos mantêm os pontos gastos na época.
                    """
    )
    @Parameter(name = "id", in = ParameterIn.PATH, description = "ID da recompensa", example = "2", required = true)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Recompensa atualizada com sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = RecompensaResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados de atualização inválidos",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.RECOMPENSA_DADOS_INVALIDOS)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Recompensa ou produto não encontrados",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = {
                                    @ExampleObject(name = "Recompensa não encontrada", value = SwaggerExemplos.RECOMPENSA_NAO_ENCONTRADA),
                                    @ExampleObject(name = "Produto não encontrado", value = SwaggerExemplos.RECOMPENSA_PRODUTO_NAO_ENCONTRADO)
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "O produto já tem outra recompensa",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.RECOMPENSA_JA_CADASTRADA)
                    )
            )
    })
    @PutMapping("/{id}")
    public ResponseEntity<RecompensaResponseDTO> atualizarRecompensa(@PathVariable Integer id,
                                                                     @RequestBody @Valid RecompensaRequestDTO requestDTO) {
        return ResponseEntity.status(200).body(recompensaService.atualizar(id, requestDTO));
    }

    @Operation(
            summary = "Ativar ou desativar recompensa",
            description = """
                    Altera o status da recompensa. Não há exclusão: pedidos já feitos referenciam a recompensa.

                    Recompensa desativada some da troca (POST /pedidos recusa com RECOMPENSA_INDISPONIVEL),
                    mas continua na listagem sem filtro.
                    """
    )
    @Parameter(name = "id", in = ParameterIn.PATH, description = "ID da recompensa", example = "2", required = true)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Status alterado com sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = RecompensaResponseDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Campo ativo ausente",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.RECOMPENSA_DADOS_INVALIDOS)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Recompensa não encontrada",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ErroResponseDTO.class),
                            examples = @ExampleObject(value = SwaggerExemplos.RECOMPENSA_NAO_ENCONTRADA)
                    )
            )
    })
    @PatchMapping("/{id}/ativo")
    public ResponseEntity<RecompensaResponseDTO> alterarAtivo(@PathVariable Integer id,
                                                              @RequestBody @Valid RecompensaAtivoRequestDTO requestDTO) {
        return ResponseEntity.status(200).body(recompensaService.alterarAtivo(id, requestDTO));
    }
}
