package com.caeca.estoque.strategy.arquivo;

import com.caeca.estoque.database.model.arquivo.Arquivo;
import com.caeca.estoque.database.model.banho.Banho;
import com.caeca.estoque.database.model.categoria.Categoria;
import com.caeca.estoque.database.model.joia.Joia;
import com.caeca.estoque.database.model.material.Material;
import com.caeca.estoque.database.repository.arquivo.ArquivoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import software.amazon.awssdk.services.s3.S3Client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Roda a troca de imagem contra o banco (H2 em modo MySQL) para garantir que a restrição
 * de unicidade da relação 1:1 Joia/Arquivo não quebra ao substituir a foto. O S3 é simulado.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties =
        "spring.datasource.url=jdbc:h2:mem:arquivo-troca-test;DB_CLOSE_DELAY=-1;MODE=MySQL")
@Import(ArquivoS3Strategy.class)
class ArquivoS3StrategyIntegracaoTest {

    @Autowired
    private ArquivoS3Strategy strategy;

    @Autowired
    private ArquivoRepository arquivoRepository;

    @Autowired
    private TestEntityManager em;

    @MockitoBean
    private S3Client s3Client;

    private Joia joia(boolean comImagem) {
        Categoria categoria = new Categoria();
        categoria.setNome("Anel");
        em.persist(categoria);
        Material material = new Material();
        material.setNome("Latão");
        em.persist(material);
        Banho banho = new Banho();
        banho.setNome("Ouro 18K");
        em.persist(banho);

        Joia joia = new Joia();
        joia.setNome("Anel Coração");
        joia.setQuantidade(5);
        joia.setQuantidadeMinima(1);
        joia.setAtivo(true);
        joia.setPreco(100.0);
        joia.setCategoria(categoria);
        joia.setMaterial(material);
        joia.setBanho(banho);
        em.persist(joia);

        if (!comImagem) {
            em.flush();
            em.clear();
            return joia;
        }

        Arquivo antigo = new Arquivo();
        antigo.setNomeOriginal("antiga.png");
        antigo.setS3Key("arquivos/antiga.png");
        antigo.setUrl("https://bucket.s3.us-east-1.amazonaws.com/arquivos/antiga.png");
        antigo.setMimeType("image/png");
        antigo.setTamanho(10L);
        antigo.setJoia(joia);
        joia.setArquivo(antigo);
        em.persist(antigo);
        em.flush();
        em.clear();
        return joia;
    }

    @Test
    @DisplayName("Trocar a imagem de uma joia deixa exatamente uma imagem, a nova")
    void trocarImagemMantemUmaUnicaImagem() {
        Joia joia = joia(true);
        MockMultipartFile nova = new MockMultipartFile("arquivo", "nova.png", "image/png", new byte[]{1, 2, 3});

        Arquivo salvo = strategy.atualizarPorJoiaId(joia.getId(), nova);
        em.flush();
        em.clear();

        assertEquals(1, arquivoRepository.count());
        Arquivo noBanco = arquivoRepository.findByJoiaId(joia.getId()).orElseThrow();
        assertEquals("nova.png", noBanco.getNomeOriginal());
        assertNotEquals("antiga.png", noBanco.getNomeOriginal());
        assertEquals(salvo.getId(), noBanco.getId());
    }

    @Test
    @DisplayName("Cadastra a imagem de uma joia que ainda não tinha nenhuma")
    void cadastraImagemQuandoJoiaNaoTinha() {
        Joia joia = joia(false);
        MockMultipartFile nova = new MockMultipartFile("arquivo", "primeira.png", "image/png", new byte[]{1, 2});

        strategy.atualizarPorJoiaId(joia.getId(), nova);
        em.flush();
        em.clear();

        assertEquals(1, arquivoRepository.count());
        assertEquals("primeira.png", arquivoRepository.findByJoiaId(joia.getId()).orElseThrow().getNomeOriginal());
    }

    @Test
    @DisplayName("Trocar a imagem duas vezes seguidas continua com uma única imagem")
    void trocarDuasVezesMantemUmaImagem() {
        Joia joia = joia(true);

        strategy.atualizarPorJoiaId(joia.getId(), new MockMultipartFile("arquivo", "b.png", "image/png", new byte[]{1}));
        em.flush();
        strategy.atualizarPorJoiaId(joia.getId(), new MockMultipartFile("arquivo", "c.png", "image/png", new byte[]{2}));
        em.flush();
        em.clear();

        assertEquals(1, arquivoRepository.count());
        assertEquals("c.png", arquivoRepository.findByJoiaId(joia.getId()).orElseThrow().getNomeOriginal());
    }

    @Test
    @DisplayName("A chave do S3 muda a cada troca, então a URL nova não vem do cache do navegador")
    void chaveDoS3MudaACadaTroca() {
        Joia joia = joia(true);
        String chaveAntiga = arquivoRepository.findByJoiaId(joia.getId()).orElseThrow().getS3Key();

        strategy.atualizarPorJoiaId(joia.getId(), new MockMultipartFile("arquivo", "n.png", "image/png", new byte[]{1}));
        em.flush();
        em.clear();

        assertNotEquals(chaveAntiga, arquivoRepository.findByJoiaId(joia.getId()).orElseThrow().getS3Key());
    }
}
