package com.caeca.estoque.strategy.movimentacao;

import com.caeca.estoque.database.model.arquivo.Arquivo;
import com.caeca.estoque.database.model.fornecedores.Fornecedor;
import com.caeca.estoque.database.model.joia.Joia;
import com.caeca.estoque.database.model.movimentacao.Movimentacao;
import com.caeca.estoque.database.model.motivoMovimentacao.MotivoMovimentacao;
import com.caeca.estoque.database.model.tipoMovimentacao.TipoMovimentacaoEnum;
import com.caeca.estoque.database.repository.fornecedor.FornecedorRepository;
import com.caeca.estoque.database.repository.joia.JoiaRepository;
import com.caeca.estoque.dto.joia.JoiaAtualizacaoDto;
import com.caeca.estoque.dto.joia.JoiaEntradaDto;
import com.caeca.estoque.dto.joia.JoiaSaidaDto;
import com.caeca.estoque.dto.movimentacao.MovimentacaoContextDto;
import com.caeca.estoque.dto.movimentacao.MovimentacaoMapper;
import com.caeca.estoque.dto.movimentacao.MovimentacaoRequestDto;
import com.caeca.estoque.exception.BadRequestException;
import com.caeca.estoque.exception.ConflictException;
import com.caeca.estoque.exception.NotFoundException;
import com.caeca.estoque.service.joia.JoiaService;
import com.caeca.estoque.strategy.arquivo.ArquivoStrategy;
import org.springframework.stereotype.Component;

@Component
public class EntradaStrategy implements MovimentacaoStrategy {
    private final JoiaService joiaService;
    private final FornecedorRepository fornecedorRepository;
    private final ArquivoStrategy arquivoStrategy;

    public EntradaStrategy(JoiaService joiaService, FornecedorRepository fornecedorRepository, ArquivoStrategy arquivoStrategy) {
        this.joiaService = joiaService;
        this.fornecedorRepository = fornecedorRepository;
        this.arquivoStrategy = arquivoStrategy;
    }

    @Override
    public boolean suporta(MotivoMovimentacao motivoMovimentacao) {
        return motivoMovimentacao.getTipoMovimentacao().getNome().equals(TipoMovimentacaoEnum.ENTRADA);
    }

    @Override
    public Movimentacao realizarMovimentacao(MovimentacaoContextDto dto) {
        Joia joia;
        MovimentacaoRequestDto dados = dto.dadosOriginais();

        if(dados.getIdJoia() == null) {
            JoiaEntradaDto joiaEntradaDto = dados.getDadosNovaJoia();
            Integer quantidadeOriginal = null;
            if (joiaEntradaDto != null) {
                quantidadeOriginal = joiaEntradaDto.getQuantidade();
                joiaEntradaDto.setQuantidade(0);
            }
            JoiaSaidaDto joiaSaidaDTO = joiaService.criarJoia(joiaEntradaDto);
            joia = joiaService.obterEntityJoiaPorId(joiaSaidaDTO.getId());
            if (quantidadeOriginal != null && joiaEntradaDto != null) {
                joiaEntradaDto.setQuantidade(quantidadeOriginal);
            }
        } else {
            joia = joiaService.obterEntityJoiaPorId(dados.getIdJoia());
        }

        // O conflito só vale quando está sendo enviada uma imagem nova. Entrada de joia existente
        // (reposição de estoque) não envia arquivo e deve funcionar mesmo que a joia já tenha foto.
        boolean enviouImagem = dto.arquivo() != null && !dto.arquivo().isEmpty();

        if(enviouImagem && joia.getArquivo() != null) {
            throw new ConflictException("Esta jóia já possui uma imagem cadastrada. Remova a antiga antes de adicionar uma nova.");
        }

        if(dados.getPrecoBanho() == null || dados.getPrecoCompraRevendedor() == null || dados.getMultiplicador() == null) {
            throw new BadRequestException("Preço de banho, preço de compra e multiplicador são obrigatórios para entrada de jóia.");
        }

        Double custoOriginal = dados.getPrecoBanho() + dados.getPrecoCompraRevendedor();
        Double precoJoia = custoOriginal * dados.getMultiplicador();

        JoiaAtualizacaoDto joiaAtualizacaoDTO = new JoiaAtualizacaoDto();
        joiaAtualizacaoDTO.setPrecoFinal(precoJoia);
        joiaService.atualizarJoiaPorId(joia.getId(), joiaAtualizacaoDTO);

        Fornecedor fornecedor = fornecedorRepository.findById(dto.dadosOriginais().getIdFornecedor())
                .orElseThrow(() -> new NotFoundException("Fornecedor não encontrado."));

        Movimentacao movimentacao = MovimentacaoMapper.toEntity(dto.dadosOriginais());
        movimentacao.setJoia(joia);
        movimentacao.setMotivoMovimentacao(dto.tipo());
        movimentacao.setFornecedor(fornecedor);
        movimentacao.setUsuario(dto.usuario());
        movimentacao.setPrecoOriginal(dto.dadosOriginais().getPrecoCompraRevendedor());
        movimentacao.setPrecoBanho(dto.dadosOriginais().getPrecoBanho());
        movimentacao.setMultiplicador(dto.dadosOriginais().getMultiplicador());

        if(enviouImagem) {
            Arquivo arquivoEntity = arquivoStrategy.adicionar(dto.arquivo());
            arquivoEntity.setJoia(joia);
            joia.setArquivo(arquivoEntity);
        }

        return movimentacao;
    }

    @Override
    public void atualizarEstoque(Movimentacao movimentacao) {
        joiaService.adicionarEstoque(movimentacao.getJoia().getId(), movimentacao.getQuantidade());
    }
}
