package com.caeca.estoque.dto.categoria;

import java.io.Serializable;
public class CategoriaSaidaDto implements Serializable {

    private static final long serialVersionUID = 1L;


    private Long id;
    private String nome;

    public CategoriaSaidaDto(Long id, String nome) {
        this.id = id;
        this.nome = nome;
    }

    public CategoriaSaidaDto() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }
}
