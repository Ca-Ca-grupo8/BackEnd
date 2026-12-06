package com.caeca.estoque.service.revendedora;

import com.caeca.estoque.database.model.endereco.Endereco;
import com.caeca.estoque.database.model.notificacaoEnvio.TipoReferencia;
import com.caeca.estoque.database.model.revendedora.Revendedora;
import com.caeca.estoque.database.model.statusMaleta.StatusMaletaEnum;
import com.caeca.estoque.database.repository.movimentacao.MovimentacaoRepository;
import com.caeca.estoque.database.repository.revendedora.RevendedoraRepository;
import com.caeca.estoque.dto.revendedora.FiltroRankingRevendedoraDto;
import com.caeca.estoque.exception.BadRequestException;
import com.caeca.estoque.dto.revendedora.RevendedoraMapper;
import com.caeca.estoque.dto.revendedora.RevendedoraPatchDto;
import com.caeca.estoque.dto.revendedora.RevendedoraRankingDto;
import com.caeca.estoque.dto.revendedora.RevendedoraRequestDto;
import com.caeca.estoque.dto.revendedora.RevendedoraResponseDto;
import com.caeca.estoque.exception.ConflictException;
import com.caeca.estoque.exception.NotFoundException;
import com.caeca.estoque.service.NotificacaoBrevo.NotificacaoBrevoService;
import com.caeca.estoque.service.endereco.EnderecoService;
import com.caeca.estoque.service.notificacaoEnvio.NotificacaoEnvioService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import com.caeca.estoque.config.CacheNames;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class RevendedoraService {

    private final RevendedoraRepository revendedoraRepository;
    private final EnderecoService enderecoService;
    private final NotificacaoBrevoService notificacaoBrevoService;
    private final NotificacaoEnvioService notificacaoEnvioService;
    private final MovimentacaoRepository movimentacaoRepository;

    public RevendedoraService(RevendedoraRepository revendedoraRepository, EnderecoService enderecoService, NotificacaoBrevoService notificacaoBrevoService, NotificacaoEnvioService notificacaoEnvioService, MovimentacaoRepository movimentacaoRepository) {
        this.revendedoraRepository = revendedoraRepository;
        this.enderecoService = enderecoService;
        this.notificacaoBrevoService = notificacaoBrevoService;
        this.notificacaoEnvioService = notificacaoEnvioService;
        this.movimentacaoRepository = movimentacaoRepository;
    }

    public List<Revendedora> listar() {
        return revendedoraRepository.findAll();
    }

    public Revendedora buscarPorId(Long id) {
        return revendedoraRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Revendedora com ID " + id + " não encontrada"));
    }

    @CacheEvict(cacheNames = {CacheNames.REVENDEDORAS_LISTAGEM, CacheNames.REVENDEDORA_POR_ID}, allEntries = true)
    public Revendedora cadastrar(RevendedoraRequestDto request){
        validarDadosDuplicados(request, null);

        Endereco endereco = enderecoService.buscarPorId(request.getEnderecoId());

        Revendedora response =revendedoraRepository.save(RevendedoraMapper.toEntity(request, endereco));

        if (notificacaoEnvioService.registrarEnvio(
                TipoReferencia.REVENDEDORA,
                response.getId(),
                NotificacaoBrevoService.TEMPLATE_CONTATO_REVENDEDORA_CRIADA,
                false)) {
            try {
                notificacaoBrevoService.criarContatoRevendedora(response);
            } catch (RuntimeException e) {
                log.error("Falha ao publicar criacao de contato da revendedora {}. O cadastro foi mantido.", response.getId(), e);
            }
        }

        return response;
    }

    @CacheEvict(cacheNames = {CacheNames.REVENDEDORAS_LISTAGEM, CacheNames.REVENDEDORA_POR_ID}, allEntries = true)
    public Revendedora atualizarPorCompleto(RevendedoraRequestDto request, Long id){
        if(!revendedoraRepository.existsById(id)){
            throw new NotFoundException("Revendedora com ID " + id + " não encontrada");
        }

        validarDadosDuplicados(request, id);

        Endereco endereco = enderecoService.buscarPorId(request.getEnderecoId());
        String emailAnterior = revendedoraRepository.findById(id).map(Revendedora::getEmail).orElse(null);

        Revendedora entity = RevendedoraMapper.toEntity(request, endereco);
        entity.setId(id);
        Revendedora salva = revendedoraRepository.save(entity);
        sincronizarContatoAtualizado(salva, emailAnterior);
        return salva;
    }

    @CacheEvict(cacheNames = {CacheNames.REVENDEDORAS_LISTAGEM, CacheNames.REVENDEDORA_POR_ID}, allEntries = true)
    public Revendedora atualizarParcialmente(Long id, RevendedoraPatchDto dto){
        Revendedora entity = revendedoraRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Revendedora com ID " + id + " não encontrada"));
        String emailAnterior = entity.getEmail();

        if (dto.getNome() != null) {
            entity.setNome(dto.getNome());
        }
        if (dto.getEmail() != null) {
            validarEmailDuplicado(dto.getEmail(), id);
            entity.setEmail(dto.getEmail());
        }
        if (dto.getTelefone() != null) {
            validarTelefoneDuplicado(dto.getTelefone(), id);
            entity.setTelefone(dto.getTelefone());
        }
        if (dto.getAtivo() != null) {
            entity.setAtivo(dto.getAtivo());
        }
        if (dto.getEnderecoId() != null) {
            validarEnderecoDuplicado(dto.getEnderecoId(), id);
            entity.setEndereco(enderecoService.buscarPorId(dto.getEnderecoId()));
        }
        if (dto.getDataNascimento() != null) {
            entity.setDataNascimento(dto.getDataNascimento());
        }

        Revendedora salva = revendedoraRepository.save(entity);
        sincronizarContatoAtualizado(salva, emailAnterior);
        return salva;
    }

    private void sincronizarContatoAtualizado(Revendedora revendedora, String emailAnterior) {
        try {
            notificacaoBrevoService.atualizarContatoRevendedora(revendedora, emailAnterior);
        } catch (RuntimeException e) {
            log.error("Falha ao atualizar contato da revendedora {}. A atualizacao foi mantida.", revendedora.getId(), e);
        }
    }

    private void validarDadosDuplicados(RevendedoraRequestDto request, Long id) {
        validarEmailDuplicado(request.getEmail(), id);

        validarTelefoneDuplicado(request.getTelefone(), id);

        validarEnderecoDuplicado(request.getEnderecoId(), id);
    }

    private void validarEmailDuplicado(String email, Long id) {
        boolean existe = (id != null)
                ? revendedoraRepository.existsByEmailAndIdNot(email, id)
                : revendedoraRepository.existsByEmail(email);

        if (existe) {
            throw new ConflictException("Email " + email + " já cadastrado");
        }
    }

    private void validarTelefoneDuplicado(String telefone, Long id) {
        boolean existe = (id != null)
                ? revendedoraRepository.existsByTelefoneAndIdNot(telefone, id)
                : revendedoraRepository.existsByTelefone(telefone);

        if (existe) {
            throw new ConflictException("Telefone " + telefone + " já cadastrado");
        }
    }

    private void validarEnderecoDuplicado(Long enderecoId, Long id) {
        boolean existe = (id != null)
                ? revendedoraRepository.existsByEnderecoIdAndIdNot(enderecoId, id)
                : revendedoraRepository.existsByEnderecoId(enderecoId);

        if (existe) {
            throw new ConflictException("Este endereço já está em uso por outra revendedora");
        }
    }

    @Cacheable(cacheNames = CacheNames.REVENDEDORAS_LISTAGEM, key = "#root.args[0]")
    public Page<RevendedoraResponseDto> listarTodas(Pageable pageable) {
        return revendedoraRepository.findAll(pageable)
                .map(RevendedoraMapper::toResponse);
    }

    @Cacheable(cacheNames = CacheNames.REVENDEDORA_POR_ID, key = "#id")
    public RevendedoraResponseDto buscarRespostaPorId(Long id) {
        return RevendedoraMapper.toResponse(buscarPorId(id));
    }

    public Page<RevendedoraResponseDto> listarComMaletaAberta(Pageable pageable) {
        return revendedoraRepository.findComMaletaAberta(
                        List.of(StatusMaletaEnum.FINALIZADA, StatusMaletaEnum.ERRO), pageable)
                .map(RevendedoraMapper::toResponse);
    }

    public Page<RevendedoraRankingDto> rankingRevendedoras(FiltroRankingRevendedoraDto filtro, Pageable pageable) {
        return movimentacaoRepository.buscarRankingRevendedoras(
                inicioDoPeriodo(filtro.dataInicio()),
                fimDoPeriodo(filtro.dataFim()),
                filtro.ativo(),
                normalizarNome(filtro.nome()),
                filtro.categoriaId(),
                interpretarOrdem(filtro.ordem()),
                pageable);
    }

    public Page<RevendedoraResponseDto> rankingRevendedorasDetalhado(FiltroRankingRevendedoraDto filtro, Pageable pageable) {
        return movimentacaoRepository.buscarRankingRevendedorasDetalhado(
                        inicioDoPeriodo(filtro.dataInicio()),
                        fimDoPeriodo(filtro.dataFim()),
                        filtro.ativo(),
                        normalizarNome(filtro.nome()),
                        filtro.categoriaId(),
                        interpretarModo(filtro.ordem()),
                        pageable)
                .map(RevendedoraMapper::toResponse);
    }

    private String normalizarNome(String nome) {
        return (nome == null || nome.isBlank()) ? null : nome.trim();
    }

    private String interpretarModo(String ordem) {
        if (ordem == null || ordem.isBlank() || "nome".equalsIgnoreCase(ordem)) {
            return "NOME";
        }
        if ("desc".equalsIgnoreCase(ordem)) {
            return "DESC";
        }
        if ("asc".equalsIgnoreCase(ordem)) {
            return "ASC";
        }
        throw new BadRequestException("Parâmetro 'ordem' inválido: use 'nome', 'asc' ou 'desc'");
    }

    private boolean interpretarOrdem(String ordem) {
        if (ordem == null || ordem.isBlank() || "desc".equalsIgnoreCase(ordem)) {
            return true;
        }
        if ("asc".equalsIgnoreCase(ordem)) {
            return false;
        }
        throw new BadRequestException("Parâmetro 'ordem' inválido: use 'asc' ou 'desc'");
    }

    private LocalDateTime inicioDoPeriodo(LocalDate dataInicio) {
        return dataInicio != null ? dataInicio.atStartOfDay() : LocalDateTime.of(1970, 1, 1, 0, 0);
    }

    private LocalDateTime fimDoPeriodo(LocalDate dataFim) {
        return dataFim != null ? dataFim.atTime(LocalTime.MAX) : LocalDateTime.now().plusDays(1);
    }
}
