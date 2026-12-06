package com.caeca.estoque.service.tipoMovimentacao;

import org.springframework.cache.annotation.Cacheable;
import com.caeca.estoque.config.CacheNames;

import com.caeca.estoque.database.model.tipoMovimentacao.TipoMovimentacao;
import com.caeca.estoque.database.repository.tipoMovimentacao.TipoMovimentacaoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TipoMovimentacaoService {

    private final TipoMovimentacaoRepository repository;

    public TipoMovimentacaoService(TipoMovimentacaoRepository repository) {
        this.repository = repository;
    }

    @Cacheable(cacheNames = CacheNames.TIPOS_MOVIMENTACAO, key = "'todos'")
    public List<TipoMovimentacao> listarTodos() {
        return repository.findAll();
    }

}