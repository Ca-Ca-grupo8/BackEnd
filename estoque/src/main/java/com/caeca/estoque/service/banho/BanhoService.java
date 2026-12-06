package com.caeca.estoque.service.banho;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import com.caeca.estoque.config.CacheNames;

import com.caeca.estoque.database.model.banho.Banho;
import com.caeca.estoque.database.repository.banho.BanhoRepository;
import com.caeca.estoque.dto.banho.BanhoMapper;
import com.caeca.estoque.dto.banho.BanhoRequestDto;
import com.caeca.estoque.exception.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BanhoService {

    private final BanhoRepository banhoRepository;

    public BanhoService(BanhoRepository banhoRepository) {
        this.banhoRepository = banhoRepository;
    }

    @Cacheable(cacheNames = CacheNames.BANHOS, key = "'todos'")
    public List<Banho> listar() {
        return banhoRepository.findAll();
    }

    @Cacheable(cacheNames = CacheNames.BANHOS, key = "#id")
    public Banho buscarPorId(Integer id) throws NotFoundException {
        return banhoRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Banho não encontrado com id: " + id));
    }

    @CacheEvict(cacheNames = CacheNames.BANHOS, allEntries = true)
    public Banho cadastrar(BanhoRequestDto request) {
        if (banhoRepository.existsByNomeIgnoreCase(request.getNome())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Já existe um banho com o nome: " + request.getNome()
            );
        }
        return banhoRepository.save(BanhoMapper.toEntity(request));
    }
}
