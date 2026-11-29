package org.example.grupo_7_praticaatdd.config;

import org.example.grupo_7_praticaatdd.service.CursoService;
import org.example.grupo_7_praticaatdd.service.UsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * AF: carrega colaboradores e o catalogo oficial de cursos na primeira subida. Os titulos sao os
 * mesmos citados nos documentos institucionais do ia-service, entao o RAG consegue ligar o trecho
 * recuperado ao curso real do catalogo. So roda com evoluia.dados-demonstracao=true (compose).
 */
@Configuration
@ConditionalOnProperty(name = "evoluia.dados-demonstracao", havingValue = "true")
public class DadosDemonstracaoConfig {

    private static final Logger log = LoggerFactory.getLogger(DadosDemonstracaoConfig.class);

    static final List<String> COLABORADORES = List.of("Ana Souza", "Bruno Lima", "Carla Mendes", "Diego Rocha");

    static final List<String> CATALOGO = List.of(
            "Fundamentos de Java e Orientação a Objetos",
            "Git e Versionamento para Equipes",
            "HTTP e APIs REST na Prática",
            "Banco de Dados Relacional e SQL",
            "Spring Boot do Zero à API",
            "Testes Automatizados com JUnit e TDD",
            "Docker e Docker Compose",
            "Mensageria com RabbitMQ",
            "Segurança de Aplicações e LGPD",
            "Arquitetura Hexagonal e Clean Architecture",
            "Microsserviços e API Gateway",
            "Machine Learning Aplicado com Python",
            "RAG e Agentes de IA com Spring AI",
            "Observabilidade com Prometheus e Grafana");

    @Bean
    ApplicationRunner carregarDadosDeDemonstracao(UsuarioService usuarios, CursoService cursos) {
        return argumentos -> {
            if (usuarios.listar().isEmpty()) {
                COLABORADORES.forEach(usuarios::criar);
                log.info("Dados de demonstracao: {} colaboradores criados", COLABORADORES.size());
            }
            if (cursos.listar().isEmpty()) {
                CATALOGO.forEach(cursos::criar);
                log.info("Dados de demonstracao: {} cursos criados", CATALOGO.size());
            }
        };
    }
}
