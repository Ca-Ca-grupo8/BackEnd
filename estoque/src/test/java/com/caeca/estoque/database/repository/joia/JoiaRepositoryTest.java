package com.caeca.estoque.database.repository.joia;

import com.caeca.estoque.database.model.banho.Banho;
import com.caeca.estoque.database.model.categoria.Categoria;
import com.caeca.estoque.database.model.joia.Joia;
import com.caeca.estoque.database.model.material.Material;
import com.caeca.estoque.dto.joia.JoiaStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties =
        "spring.datasource.url=jdbc:h2:mem:joia-repository-test;DB_CLOSE_DELAY=-1;MODE=MySQL")
class JoiaRepositoryTest {

    @Autowired
    private JoiaRepository joiaRepository;

    @Autowired
    private TestEntityManager em;

    @BeforeEach
    void criarJoiasEmCadaStatus() {
        Categoria categoria = new Categoria();
        categoria.setNome("Anel");
        em.persist(categoria);

        Material material = new Material();
        material.setNome("Latão");
        em.persist(material);

        Banho banho = new Banho();
        banho.setNome("Ouro 18K");
        em.persist(banho);

        // quantidade, quantidadeMinima, ativo
        persistir("Joia OK", 10, 3, true, categoria, material, banho);
        persistir("Joia Alerta", 3, 3, true, categoria, material, banho);
        persistir("Joia Em falta", 0, 3, true, categoria, material, banho);
        persistir("Joia Inativa", 8, 3, false, categoria, material, banho);
        em.flush();
    }

    private void persistir(String nome, int quantidade, int minima, boolean ativo,
                           Categoria categoria, Material material, Banho banho) {
        Joia joia = new Joia();
        joia.setNome(nome);
        joia.setQuantidade(quantidade);
        joia.setQuantidadeMinima(minima);
        joia.setAtivo(ativo);
        joia.setPreco(100.0);
        joia.setCategoria(categoria);
        joia.setMaterial(material);
        joia.setBanho(banho);
        em.persist(joia);
    }

    private List<String> nomes(JoiaStatus status) {
        return joiaRepository
                .listarTodosFiltrado(null, null, null, null, status != null ? status.name() : null, null, null, PageRequest.of(0, 20))
                .map(Joia::getNome)
                .getContent();
    }

    @Test
    @DisplayName("Sem filtro de status deve listar todas as joias")
    void semFiltroDeveListarTodas() {
        assertEquals(4, nomes(null).size());
    }

    @Test
    @DisplayName("Deve filtrar joias com status ALERTA")
    void deveFiltrarPorAlerta() {
        assertEquals(List.of("Joia Alerta"), nomes(JoiaStatus.ALERTA));
    }

    @Test
    @DisplayName("Deve filtrar joias com status OK")
    void deveFiltrarPorOk() {
        assertEquals(List.of("Joia OK"), nomes(JoiaStatus.OK));
    }

    @Test
    @DisplayName("Deve filtrar joias com status CRITICO (em falta)")
    void deveFiltrarPorCritico() {
        assertEquals(List.of("Joia Em falta"), nomes(JoiaStatus.CRITICO));
    }

    @Test
    @DisplayName("Deve filtrar joias com status INATIVO")
    void deveFiltrarPorInativo() {
        assertEquals(List.of("Joia Inativa"), nomes(JoiaStatus.INATIVO));
    }
}
