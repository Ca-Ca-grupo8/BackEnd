package com.caeca.estoque.service.revendedora;

import com.caeca.estoque.database.model.endereco.Endereco;
import com.caeca.estoque.database.model.revendedora.Revendedora;
import com.caeca.estoque.database.model.statusMaleta.StatusMaletaEnum;
import com.caeca.estoque.database.repository.revendedora.RevendedoraRepository;
import com.caeca.estoque.dto.revendedora.FiltroRankingRevendedoraDto;
import com.caeca.estoque.dto.revendedora.RevendedoraPatchDto;
import com.caeca.estoque.dto.revendedora.RevendedoraRequestDto;
import com.caeca.estoque.dto.revendedora.RevendedoraResponseDto;
import com.caeca.estoque.service.endereco.EnderecoService;
import com.caeca.estoque.service.NotificacaoBrevo.NotificacaoBrevoService;
import com.caeca.estoque.exception.BadRequestException;
import com.caeca.estoque.exception.ConflictException;
import com.caeca.estoque.exception.NotFoundException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class RevendedoraServiceTest {

    @Mock
    private RevendedoraRepository revendedoraRepository;

    @Mock
    private EnderecoService enderecoService;

    @Mock
    private NotificacaoBrevoService notificacaoBrevoService;

    @Mock
    private com.caeca.estoque.service.notificacaoEnvio.NotificacaoEnvioService notificacaoEnvioService;

    @Mock
    private com.caeca.estoque.database.repository.movimentacao.MovimentacaoRepository movimentacaoRepository;

    @InjectMocks
    private RevendedoraService revendedoraService;

    @Test
    @DisplayName("Ranking: sem filtros usa período aberto, ordem desc e repassa o Pageable")
    void deveUsarPeriodoAbertoNoRankingSemFiltros() {
        Pageable pageable = PageRequest.of(0, 10);
        Mockito.when(movimentacaoRepository.buscarRankingRevendedoras(
                        Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.anyBoolean(), Mockito.any()))
                .thenReturn(new PageImpl<>(List.of()));

        revendedoraService.rankingRevendedoras(
                new FiltroRankingRevendedoraDto(null, null, null, null, null), pageable);

        ArgumentCaptor<java.time.LocalDateTime> inicio = ArgumentCaptor.forClass(java.time.LocalDateTime.class);
        ArgumentCaptor<java.time.LocalDateTime> fim = ArgumentCaptor.forClass(java.time.LocalDateTime.class);
        Mockito.verify(movimentacaoRepository).buscarRankingRevendedoras(
                inicio.capture(), fim.capture(), Mockito.isNull(), Mockito.isNull(), Mockito.isNull(), Mockito.eq(true), Mockito.eq(pageable));

        Assertions.assertEquals(java.time.LocalDateTime.of(1970, 1, 1, 0, 0), inicio.getValue());
        Assertions.assertTrue(fim.getValue().isAfter(java.time.LocalDateTime.now()));
        Assertions.assertTrue(fim.getValue().isBefore(java.time.LocalDateTime.now().plusDays(2)));
    }

    @Test
    @DisplayName("Ranking: categoria é repassada ao repositório")
    void devePassarCategoriaAoRepositorio() {
        Mockito.when(movimentacaoRepository.buscarRankingRevendedoras(
                        Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.anyBoolean(), Mockito.any()))
                .thenReturn(new PageImpl<>(List.of()));

        revendedoraService.rankingRevendedoras(
                new FiltroRankingRevendedoraDto(null, null, null, null, "desc", 7L), PageRequest.of(0, 10));

        Mockito.verify(movimentacaoRepository).buscarRankingRevendedoras(
                Mockito.any(), Mockito.any(), Mockito.isNull(), Mockito.isNull(), Mockito.eq(7L), Mockito.eq(true), Mockito.any());
    }

    @Test
    @DisplayName("Ranking: datas viram início e fim do dia e ordem asc é interpretada como ascendente")
    void deveConverterDatasEmInicioEFimDoDia() {
        Mockito.when(movimentacaoRepository.buscarRankingRevendedoras(
                        Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.anyBoolean(), Mockito.any()))
                .thenReturn(new PageImpl<>(List.of()));

        revendedoraService.rankingRevendedoras(
                new FiltroRankingRevendedoraDto(
                        LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null, null, "asc"),
                PageRequest.of(0, 5));

        ArgumentCaptor<java.time.LocalDateTime> inicio = ArgumentCaptor.forClass(java.time.LocalDateTime.class);
        ArgumentCaptor<java.time.LocalDateTime> fim = ArgumentCaptor.forClass(java.time.LocalDateTime.class);
        Mockito.verify(movimentacaoRepository).buscarRankingRevendedoras(
                inicio.capture(), fim.capture(), Mockito.isNull(), Mockito.isNull(), Mockito.isNull(), Mockito.eq(false), Mockito.any());

        Assertions.assertEquals(java.time.LocalDateTime.of(2026, 1, 1, 0, 0), inicio.getValue());
        Assertions.assertEquals(java.time.LocalDateTime.of(2026, 1, 31, 23, 59, 59, 999999999), fim.getValue());
    }

    @Test
    @DisplayName("Ranking: nome é normalizado, ativo é repassado e ordem inválida gera BadRequest")
    void deveNormalizarNomeEPassarFiltrosDeSituacao() {
        Mockito.when(movimentacaoRepository.buscarRankingRevendedoras(
                        Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.anyBoolean(), Mockito.any()))
                .thenReturn(new PageImpl<>(List.of()));

        revendedoraService.rankingRevendedoras(
                new FiltroRankingRevendedoraDto(null, null, true, "  ana  ", "desc"), PageRequest.of(0, 10));
        revendedoraService.rankingRevendedoras(
                new FiltroRankingRevendedoraDto(null, null, false, "   ", null), PageRequest.of(0, 10));

        Mockito.verify(movimentacaoRepository).buscarRankingRevendedoras(
                Mockito.any(), Mockito.any(), Mockito.eq(true), Mockito.eq("ana"), Mockito.any(), Mockito.eq(true), Mockito.any());
        Mockito.verify(movimentacaoRepository).buscarRankingRevendedoras(
                Mockito.any(), Mockito.any(), Mockito.eq(false), Mockito.isNull(), Mockito.any(), Mockito.eq(true), Mockito.any());

        Assertions.assertThrows(BadRequestException.class, () ->
                revendedoraService.rankingRevendedoras(
                        new FiltroRankingRevendedoraDto(null, null, null, null, "crescente"), PageRequest.of(0, 10)));
    }

    @Test
    @DisplayName("Deve listar todas as revendedoras")
    void deveListarTodasAsRevendedoras() {

        Revendedora revendedora = new Revendedora();
        revendedora.setId(1L);
        revendedora.setNome("Maria");

        Mockito.when(revendedoraRepository.findAll())
                .thenReturn(List.of(revendedora));

        List<Revendedora> resultado =
                revendedoraService.listar();

        Assertions.assertEquals(1, resultado.size());
    }

    @Test
    @DisplayName("Deve buscar revendedora por id")
    void deveBuscarRevendedoraPorId() {

        Revendedora revendedora = new Revendedora();
        revendedora.setId(1L);
        revendedora.setNome("Joana");

        Mockito.when(revendedoraRepository.findById(1L))
                .thenReturn(Optional.of(revendedora));

        Revendedora resultado =
                revendedoraService.buscarPorId(1L);

        Assertions.assertEquals(1L, resultado.getId());
        Assertions.assertEquals("Joana", resultado.getNome());
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar revendedora inexistente")
    void deveLancarExcecaoAoBuscarRevendedoraInexistente() {

        Mockito.when(revendedoraRepository.findById(1L))
                .thenReturn(Optional.empty());

        Assertions.assertThrows(
                NotFoundException.class,
                () -> revendedoraService.buscarPorId(1L)
        );
    }

    @Test
    @DisplayName("Deve cadastrar revendedora")
    void deveCadastrarRevendedora() {

        RevendedoraRequestDto dto = new RevendedoraRequestDto();
        dto.setNome("Ana");
        dto.setEmail("ana@email.com");
        dto.setTelefone("11999999999");
        dto.setEnderecoId(1L);

        Endereco endereco = new Endereco();
        endereco.setId(1L);

        Revendedora revendedora = new Revendedora();
        revendedora.setId(1L);
        revendedora.setNome("Ana");

        Mockito.when(revendedoraRepository.existsByEmail(dto.getEmail()))
                .thenReturn(false);

        Mockito.when(revendedoraRepository.existsByTelefone(dto.getTelefone()))
                .thenReturn(false);

        Mockito.when(revendedoraRepository.existsByEnderecoId(dto.getEnderecoId()))
                .thenReturn(false);

        Mockito.when(enderecoService.buscarPorId(1L))
                .thenReturn(endereco);

        Mockito.when(revendedoraRepository.save(Mockito.any(Revendedora.class)))
                .thenReturn(revendedora);

        Revendedora resultado =
                revendedoraService.cadastrar(dto);

        Assertions.assertEquals("Ana", resultado.getNome());
    }

    private Revendedora prepararCadastroAna() {
        RevendedoraRequestDto dto = new RevendedoraRequestDto();
        dto.setNome("Ana");
        dto.setEmail("ana@email.com");
        dto.setTelefone("11999999999");
        dto.setEnderecoId(1L);

        Endereco endereco = new Endereco();
        endereco.setId(1L);

        Revendedora revendedora = new Revendedora();
        revendedora.setId(1L);
        revendedora.setNome("Ana");
        revendedora.setEmail("ana@email.com");

        Mockito.when(revendedoraRepository.existsByEmail(dto.getEmail())).thenReturn(false);
        Mockito.when(revendedoraRepository.existsByTelefone(dto.getTelefone())).thenReturn(false);
        Mockito.when(revendedoraRepository.existsByEnderecoId(dto.getEnderecoId())).thenReturn(false);
        Mockito.when(enderecoService.buscarPorId(1L)).thenReturn(endereco);
        Mockito.when(revendedoraRepository.save(Mockito.any(Revendedora.class))).thenReturn(revendedora);

        return revendedora;
    }

    private void registrarSomenteCriacaoDeContatoPendente() {
        Mockito.when(notificacaoEnvioService.registrarEnvio(Mockito.any(), Mockito.anyLong(), Mockito.anyLong(), Mockito.anyBoolean()))
                .thenAnswer(inv -> NotificacaoBrevoService.TEMPLATE_CONTATO_REVENDEDORA_CRIADA == inv.<Long>getArgument(2));
    }

    private RevendedoraRequestDto dtoAna() {
        RevendedoraRequestDto dto = new RevendedoraRequestDto();
        dto.setNome("Ana");
        dto.setEmail("ana@email.com");
        dto.setTelefone("11999999999");
        dto.setEnderecoId(1L);
        return dto;
    }

    @Test
    @DisplayName("Deve criar o contato da revendedora na lista do Brevo ao cadastrar")
    void deveCriarContatoAoCadastrar() {
        Revendedora revendedora = prepararCadastroAna();
        registrarSomenteCriacaoDeContatoPendente();

        revendedoraService.cadastrar(dtoAna());

        Mockito.verify(notificacaoBrevoService).criarContatoRevendedora(revendedora);
    }

    @Test
    @DisplayName("Nao deve criar o contato de novo quando o registro de criacao ja existe")
    void naoDeveCriarContatoQuandoJaRegistrado() {
        prepararCadastroAna();
        Mockito.when(notificacaoEnvioService.registrarEnvio(Mockito.any(), Mockito.anyLong(), Mockito.anyLong(), Mockito.anyBoolean()))
                .thenReturn(false);

        revendedoraService.cadastrar(dtoAna());

        Mockito.verify(notificacaoBrevoService, Mockito.never()).criarContatoRevendedora(Mockito.any());
    }

    @Test
    @DisplayName("Falha ao publicar o contato nao deve desfazer o cadastro da revendedora")
    void falhaNoContatoNaoQuebraCadastro() {
        Revendedora revendedora = prepararCadastroAna();
        registrarSomenteCriacaoDeContatoPendente();
        Mockito.doThrow(new RuntimeException("RabbitMQ indisponivel"))
                .when(notificacaoBrevoService).criarContatoRevendedora(Mockito.any());

        Revendedora resultado = revendedoraService.cadastrar(dtoAna());

        Assertions.assertEquals(revendedora.getId(), resultado.getId());
    }

    @Test
    @DisplayName("Deve lançar exceção ao cadastrar email duplicado")
    void deveLancarExcecaoAoCadastrarEmailDuplicado() {

        RevendedoraRequestDto dto = new RevendedoraRequestDto();
        dto.setEmail("teste@email.com");
        dto.setTelefone("11999999999");
        dto.setEnderecoId(1L);

        Mockito.when(revendedoraRepository.existsByEmail(dto.getEmail()))
                .thenReturn(true);

        Assertions.assertThrows(
                ConflictException.class,
                () -> revendedoraService.cadastrar(dto)
        );
    }

    @Test
    @DisplayName("Deve atualizar revendedora")
    void deveAtualizarRevendedora() {

        RevendedoraRequestDto dto = new RevendedoraRequestDto();
        dto.setNome("Carlos");
        dto.setEmail("carlos@email.com");
        dto.setTelefone("11888888888");
        dto.setEnderecoId(1L);

        Endereco endereco = new Endereco();
        endereco.setId(1L);

        Revendedora revendedora = new Revendedora();
        revendedora.setId(1L);
        revendedora.setNome("Carlos");

        Mockito.when(revendedoraRepository.existsById(1L))
                .thenReturn(true);

        Mockito.when(revendedoraRepository.existsByEmailAndIdNot(dto.getEmail(), 1L))
                .thenReturn(false);

        Mockito.when(revendedoraRepository.existsByTelefoneAndIdNot(dto.getTelefone(), 1L))
                .thenReturn(false);

        Mockito.when(revendedoraRepository.existsByEnderecoIdAndIdNot(dto.getEnderecoId(), 1L))
                .thenReturn(false);

        Mockito.when(enderecoService.buscarPorId(1L))
                .thenReturn(endereco);

        Mockito.when(revendedoraRepository.save(Mockito.any(Revendedora.class)))
                .thenReturn(revendedora);

        Revendedora resultado =
                revendedoraService.atualizarPorCompleto(dto, 1L);

        Assertions.assertEquals("Carlos", resultado.getNome());
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar revendedora inexistente")
    void deveLancarExcecaoAoAtualizarRevendedoraInexistente() {

        RevendedoraRequestDto dto = new RevendedoraRequestDto();

        Mockito.when(revendedoraRepository.existsById(1L))
                .thenReturn(false);

        Assertions.assertThrows(
                NotFoundException.class,
                () -> revendedoraService.atualizarPorCompleto(dto, 1L)
        );
    }

    @Test
    @DisplayName("Deve atualizar parcialmente revendedora")
    void deveAtualizarParcialmenteRevendedora() {

        Revendedora revendedora = new Revendedora();
        revendedora.setId(1L);
        revendedora.setNome("Antigo");

        RevendedoraPatchDto dto = new RevendedoraPatchDto();
        dto.setNome("Novo Nome");

        Mockito.when(revendedoraRepository.findById(1L))
                .thenReturn(Optional.of(revendedora));

        Mockito.when(revendedoraRepository.save(revendedora))
                .thenReturn(revendedora);

        Revendedora resultado =
                revendedoraService.atualizarParcialmente(1L, dto);

        Assertions.assertEquals("Novo Nome", resultado.getNome());
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar parcialmente revendedora inexistente")
    void deveLancarExcecaoAoAtualizarParcialmenteRevendedoraInexistente() {

        RevendedoraPatchDto dto = new RevendedoraPatchDto();

        Mockito.when(revendedoraRepository.findById(1L))
                .thenReturn(Optional.empty());

        Assertions.assertThrows(
                NotFoundException.class,
                () -> revendedoraService.atualizarParcialmente(1L, dto)
        );
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar email duplicado")
    void deveLancarExcecaoAoAtualizarEmailDuplicado() {

        Revendedora revendedora = new Revendedora();
        revendedora.setId(1L);

        RevendedoraPatchDto dto = new RevendedoraPatchDto();
        dto.setEmail("duplicado@email.com");

        Mockito.when(revendedoraRepository.findById(1L))
                .thenReturn(Optional.of(revendedora));

        Mockito.when(revendedoraRepository.existsByEmailAndIdNot(dto.getEmail(), 1L))
                .thenReturn(true);

        Assertions.assertThrows(
                ConflictException.class,
                () -> revendedoraService.atualizarParcialmente(1L, dto)
        );
    }

    @Test
    @DisplayName("Deve lançar exceção ao cadastrar telefone duplicado")
    void deveLancarExcecaoAoCadastrarTelefoneDuplicado() {

        RevendedoraRequestDto dto = new RevendedoraRequestDto();
        dto.setEmail("teste@email.com");
        dto.setTelefone("11999999999");
        dto.setEnderecoId(1L);

        Mockito.when(revendedoraRepository.existsByEmail(dto.getEmail()))
                .thenReturn(false);

        Mockito.when(revendedoraRepository.existsByTelefone(dto.getTelefone()))
                .thenReturn(true);

        Assertions.assertThrows(
                ConflictException.class,
                () -> revendedoraService.cadastrar(dto)
        );
    }

    @Test
    @DisplayName("Deve lançar exceção ao cadastrar endereço duplicado")
    void deveLancarExcecaoAoCadastrarEnderecoDuplicado() {

        RevendedoraRequestDto dto = new RevendedoraRequestDto();
        dto.setEmail("teste@email.com");
        dto.setTelefone("11999999999");
        dto.setEnderecoId(1L);

        Mockito.when(revendedoraRepository.existsByEmail(dto.getEmail()))
                .thenReturn(false);

        Mockito.when(revendedoraRepository.existsByTelefone(dto.getTelefone()))
                .thenReturn(false);

        Mockito.when(revendedoraRepository.existsByEnderecoId(dto.getEnderecoId()))
                .thenReturn(true);

        Assertions.assertThrows(
                ConflictException.class,
                () -> revendedoraService.cadastrar(dto)
        );
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar telefone duplicado")
    void deveLancarExcecaoAoAtualizarTelefoneDuplicado() {

        Revendedora atual = new Revendedora();
        atual.setId(1L);

        RevendedoraPatchDto dto = new RevendedoraPatchDto();
        dto.setTelefone("11999999999");

        Mockito.when(revendedoraRepository.findById(1L))
                .thenReturn(Optional.of(atual));

        Mockito.when(revendedoraRepository.existsByTelefoneAndIdNot(dto.getTelefone(), 1L))
                .thenReturn(true);

        Assertions.assertThrows(
                ConflictException.class,
                () -> revendedoraService.atualizarParcialmente(1L, dto)
        );
    }

    @Test
    @DisplayName("Deve lançar exceção ao atualizar endereço duplicado")
    void deveLancarExcecaoAoAtualizarEnderecoDuplicado() {

        Revendedora atual = new Revendedora();
        atual.setId(1L);

        RevendedoraPatchDto dto = new RevendedoraPatchDto();
        dto.setEnderecoId(10L);

        Mockito.when(revendedoraRepository.findById(1L))
                .thenReturn(Optional.of(atual));

        Mockito.when(revendedoraRepository.existsByEnderecoIdAndIdNot(10L, 1L))
                .thenReturn(true);

        Assertions.assertThrows(
                ConflictException.class,
                () -> revendedoraService.atualizarParcialmente(1L, dto)
        );
    }

    @Test
    @DisplayName("Deve cadastrar revendedora com data de nascimento")
    void deveCadastrarRevendedoraComDataDeNascimento() {

        RevendedoraRequestDto dto = new RevendedoraRequestDto();
        dto.setNome("Ana");
        dto.setEmail("ana@email.com");
        dto.setTelefone("11999999999");
        dto.setEnderecoId(1L);
        dto.setDataNascimento(LocalDate.of(1990, 9, 15));

        Endereco endereco = new Endereco();
        endereco.setId(1L);

        Mockito.when(revendedoraRepository.existsByEmail(dto.getEmail()))
                .thenReturn(false);

        Mockito.when(revendedoraRepository.existsByTelefone(dto.getTelefone()))
                .thenReturn(false);

        Mockito.when(revendedoraRepository.existsByEnderecoId(dto.getEnderecoId()))
                .thenReturn(false);

        Mockito.when(enderecoService.buscarPorId(1L))
                .thenReturn(endereco);

        Mockito.when(revendedoraRepository.save(Mockito.any(Revendedora.class)))
                .thenAnswer(invocacao -> {
                    Revendedora salva = invocacao.getArgument(0);
                    salva.setId(1L);
                    return salva;
                });

        revendedoraService.cadastrar(dto);

        ArgumentCaptor<Revendedora> captor = ArgumentCaptor.forClass(Revendedora.class);
        Mockito.verify(revendedoraRepository).save(captor.capture());

        Assertions.assertEquals(LocalDate.of(1990, 9, 15), captor.getValue().getDataNascimento());
    }

    @Test
    @DisplayName("Deve atualizar data de nascimento no patch")
    void deveAtualizarDataDeNascimentoNoPatch() {

        Revendedora atual = new Revendedora();
        atual.setId(1L);
        atual.setDataNascimento(LocalDate.of(1990, 9, 15));

        RevendedoraPatchDto dto = new RevendedoraPatchDto();
        dto.setDataNascimento(LocalDate.of(1991, 10, 20));

        Mockito.when(revendedoraRepository.findById(1L))
                .thenReturn(Optional.of(atual));

        Mockito.when(revendedoraRepository.save(atual))
                .thenReturn(atual);

        Revendedora resultado =
                revendedoraService.atualizarParcialmente(1L, dto);

        Assertions.assertEquals(LocalDate.of(1991, 10, 20), resultado.getDataNascimento());
    }

    @Test
    @DisplayName("Deve manter data de nascimento quando o patch não informar o campo")
    void deveManterDataDeNascimentoQuandoOPatchNaoInformarOCampo() {

        Revendedora atual = new Revendedora();
        atual.setId(1L);
        atual.setDataNascimento(LocalDate.of(1990, 9, 15));

        RevendedoraPatchDto dto = new RevendedoraPatchDto();
        dto.setNome("Novo Nome");

        Mockito.when(revendedoraRepository.findById(1L))
                .thenReturn(Optional.of(atual));

        Mockito.when(revendedoraRepository.save(atual))
                .thenReturn(atual);

        Revendedora resultado =
                revendedoraService.atualizarParcialmente(1L, dto);

        Assertions.assertEquals(LocalDate.of(1990, 9, 15), resultado.getDataNascimento());
    }

    @Test
    @DisplayName("Deve listar apenas revendedoras com maleta não fechada")
    void deveListarRevendedorasComMaletaAberta() {

        Revendedora revendedora = new Revendedora();
        revendedora.setId(1L);
        revendedora.setNome("Maria");
        revendedora.setEndereco(new Endereco());

        Pageable pageable = PageRequest.of(0, 10);

        Mockito.when(revendedoraRepository.findComMaletaAberta(
                        List.of(StatusMaletaEnum.FINALIZADA, StatusMaletaEnum.ERRO), pageable))
                .thenReturn(new PageImpl<>(List.of(revendedora), pageable, 1));

        Page<RevendedoraResponseDto> resultado =
                revendedoraService.listarComMaletaAberta(pageable);

        Assertions.assertEquals(1, resultado.getTotalElements());
        Assertions.assertEquals("Maria", resultado.getContent().get(0).getNome());
    }
}
