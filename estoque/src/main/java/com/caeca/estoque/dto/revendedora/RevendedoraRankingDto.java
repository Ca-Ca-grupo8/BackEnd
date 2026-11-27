package com.caeca.estoque.dto.revendedora;

public record RevendedoraRankingDto(
        Long idRevendedora,
        String nome,
        Long totalSaidas,
        Long totalReentradas,
        Long vendasLiquidas
) {
}
