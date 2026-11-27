package com.caeca.estoque.dto.revendedora;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record FiltroRankingRevendedoraDto(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dataInicio,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dataFim,
        Boolean ativo,
        String nome,
        String ordem,
        Long categoriaId
) {

    public FiltroRankingRevendedoraDto(LocalDate dataInicio, LocalDate dataFim, Boolean ativo, String nome, String ordem) {
        this(dataInicio, dataFim, ativo, nome, ordem, null);
    }
}
