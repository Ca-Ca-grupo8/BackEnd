package com.caeca.estoque.controller.revendedora;

import com.caeca.estoque.database.model.revendedora.Revendedora;
import com.caeca.estoque.dto.revendedora.FiltroRankingRevendedoraDto;
import com.caeca.estoque.dto.revendedora.RevendedoraMapper;
import com.caeca.estoque.dto.revendedora.RevendedoraRankingDto;
import com.caeca.estoque.dto.revendedora.RevendedoraPatchDto;
import com.caeca.estoque.dto.revendedora.RevendedoraRequestDto;
import com.caeca.estoque.dto.revendedora.RevendedoraResponseDto;
import com.caeca.estoque.exception.NotFoundException;
import com.caeca.estoque.service.revendedora.RevendedoraService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/revendedoras")
@SecurityRequirement(name = "Bearer")
@Tag(name = "Revendedoras", description = "Gerenciamento de revendedoras do sistema")
class RevendedoraController {
    private final RevendedoraService revendedoraService;

    public RevendedoraController(RevendedoraService revendedoraService) {
        this.revendedoraService = revendedoraService;
    }

    @GetMapping
    public ResponseEntity<Page<RevendedoraResponseDto>> listar(
            @PageableDefault(size = 10, sort = "id") Pageable pageable
    ) {
        Page<RevendedoraResponseDto> response = revendedoraService.listarTodas(pageable);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/maleta-aberta")
    public ResponseEntity<Page<RevendedoraResponseDto>> listarComMaletaAberta(
            @PageableDefault(size = 10, sort = "id") Pageable pageable
    ) {
        return ResponseEntity.ok(revendedoraService.listarComMaletaAberta(pageable));
    }

    @GetMapping("/mais-vendas")
    public ResponseEntity<Page<RevendedoraRankingDto>> rankingMaisVendas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String ordem,
            @RequestParam(required = false) Long categoriaId,
            @PageableDefault(size = 10) Pageable pageable
    ) {
        FiltroRankingRevendedoraDto filtro = new FiltroRankingRevendedoraDto(
                dataInicio, dataFim, ativo, nome, ordem, categoriaId);
        return ResponseEntity.ok(revendedoraService.rankingRevendedoras(filtro, pageable));
    }

    @GetMapping("/listagemComFiltros")
    public ResponseEntity<Page<RevendedoraResponseDto>> rankingMaisVendasDetalhado(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String ordem,
            @RequestParam(required = false) Long categoriaId,
            @PageableDefault(size = 10) Pageable pageable
    ) {
        FiltroRankingRevendedoraDto filtro = new FiltroRankingRevendedoraDto(
                dataInicio, dataFim, ativo, nome, ordem, categoriaId);
        return ResponseEntity.ok(revendedoraService.rankingRevendedorasDetalhado(filtro, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RevendedoraResponseDto> buscarPorId(@PathVariable Long id){
        return ResponseEntity.ok(RevendedoraMapper.toResponse(revendedoraService.buscarPorId(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<RevendedoraResponseDto> cadastrar(@Valid @RequestBody RevendedoraRequestDto request){
        Revendedora revendedora = revendedoraService.cadastrar(request);

        return ResponseEntity.created(null).body(RevendedoraMapper.toResponse(revendedora));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<RevendedoraResponseDto> atualizarPorCompleto(
            @Valid @RequestBody RevendedoraRequestDto request,
            @PathVariable Long id){
        return ResponseEntity.ok(RevendedoraMapper.toResponse(revendedoraService.atualizarPorCompleto(request, id)));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<RevendedoraResponseDto> atualizarParcialmente(
            @RequestBody @Valid RevendedoraPatchDto dto,
            @PathVariable Long id
    ){
        return ResponseEntity.ok(RevendedoraMapper.toResponse(revendedoraService.atualizarParcialmente(id, dto)));
    }
}
