package org.example.grupo_7_praticaatdd;

import org.example.grupo_7_praticaatdd.service.CursoService;
import org.example.grupo_7_praticaatdd.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {"evoluia.dados-demonstracao=true", "spring.datasource.url=jdbc:h2:mem:dadosdemonstracao"})
@DirtiesContext
class DadosDemonstracaoTest {

    @Autowired
    UsuarioService usuarios;

    @Autowired
    CursoService cursos;

    @Test
    void carregaColaboradoresECatalogoAlinhadoAosDocumentos() {
        assertThat(usuarios.listar()).extracting("nome").contains("Ana Souza", "Bruno Lima");
        assertThat(cursos.listar()).extracting("titulo")
                .contains("Mensageria com RabbitMQ", "RAG e Agentes de IA com Spring AI")
                .hasSize(14);
    }
}
