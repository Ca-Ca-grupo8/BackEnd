package com.caeca.estoque.database.model.tipoMovimentacao;

import java.io.Serializable;
import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Getter
public class TipoMovimentacao implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    private TipoMovimentacaoEnum nome;

    public TipoMovimentacao(Long id, TipoMovimentacaoEnum nome) {
        this.id = id;
        this.nome = nome;
    }

    public TipoMovimentacao() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TipoMovimentacaoEnum getNome() {
        return nome;
    }

    public void setNome(TipoMovimentacaoEnum nome) {
        this.nome = nome;
    }
}
