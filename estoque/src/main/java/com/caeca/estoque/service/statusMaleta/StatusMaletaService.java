package com.caeca.estoque.service.statusMaleta;

import org.springframework.cache.annotation.Cacheable;
import com.caeca.estoque.config.CacheNames;

import com.caeca.estoque.database.model.statusMaleta.StatusMaleta;
import com.caeca.estoque.database.model.statusMaleta.StatusMaletaEnum;
import com.caeca.estoque.database.repository.statusMaleta.StatusMaletaRepository;
import com.caeca.estoque.exception.NotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StatusMaletaService {

    private final StatusMaletaRepository statusMaletaRepository;

    public StatusMaletaService(StatusMaletaRepository statusMaletaRepository) {
        this.statusMaletaRepository = statusMaletaRepository;
    }

    @Cacheable(cacheNames = CacheNames.STATUS_MALETAS, key = "'todos'")
    public List<StatusMaleta> listarTodos() {
        return statusMaletaRepository.findAll();
    }

    @Cacheable(cacheNames = CacheNames.STATUS_MALETAS, key = "'id:' + #id")
    public StatusMaleta buscarPorId(Long id) {
        return statusMaletaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Status de maleta não encontrado com o id: " + id));
    }

    @Cacheable(cacheNames = CacheNames.STATUS_MALETAS, key = "'nome:' + #nome")
    public StatusMaleta buscarPorNome(StatusMaletaEnum nome) {
        return statusMaletaRepository.findByNome(nome)
                .orElseThrow(() -> new NotFoundException("Status de maleta não encontrado com o nome: " + nome));
    }
}
