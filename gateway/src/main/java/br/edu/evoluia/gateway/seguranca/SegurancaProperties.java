package br.edu.evoluia.gateway.seguranca;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

/**
 * Configuracao da autenticacao no gateway. Os usuarios sao de DEMONSTRACAO (senhas guardadas so como
 * hash BCrypt). Em producao viriam de um provedor de identidade (Keycloak, Entra ID...) via OIDC.
 */
@ConfigurationProperties(prefix = "seguranca")
public record SegurancaProperties(String jwtSegredo, Duration validadeToken, List<UsuarioDemo> usuarios) {

    public record UsuarioDemo(String login, String senhaHash, String nome, String papel, Long colaboradorId) {
    }
}
