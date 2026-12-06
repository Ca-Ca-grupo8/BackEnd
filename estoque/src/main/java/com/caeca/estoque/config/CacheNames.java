package com.caeca.estoque.config;

/**
 * Nomes dos caches Redis das tabelas de domínio (dados que quase não mudam).
 * Os TTLs de cada um ficam em {@link CacheConfig}.
 */
public final class CacheNames {

    public static final String CATEGORIAS = "categorias";
    public static final String BANHOS = "banhos";
    public static final String MATERIAIS = "materiais";
    public static final String MOTIVOS_MOVIMENTACAO = "motivos-movimentacao";
    public static final String TIPOS_MOVIMENTACAO = "tipos-movimentacao";
    public static final String STATUS_MALETAS = "status-maletas";

    private CacheNames() {
    }
}
