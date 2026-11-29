package br.edu.evoluia.gateway.seguranca;

import br.edu.evoluia.gateway.seguranca.SegurancaProperties.UsuarioDemo;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** Emite o JWT da sessao. Erro de login nunca diz se foi o usuario ou a senha que estava errado. */
@RestController
@RequestMapping("/api/auth")
public class AutenticacaoController {

    private final SegurancaProperties propriedades;
    private final PasswordEncoder senhas;
    private final JwtEncoder jwt;

    public AutenticacaoController(SegurancaProperties propriedades, PasswordEncoder senhas, JwtEncoder jwt) {
        this.propriedades = propriedades;
        this.senhas = senhas;
        this.jwt = jwt;
    }

    public record Credenciais(String login, String senha) {
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Credenciais credenciais) {
        UsuarioDemo usuario = propriedades.usuarios().stream()
                .filter(u -> u.login().equalsIgnoreCase(credenciais.login() == null ? "" : credenciais.login().strip()))
                .findFirst().orElse(null);
        if (usuario == null || credenciais.senha() == null || !senhas.matches(credenciais.senha(), usuario.senhaHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("mensagem", "Usuario ou senha invalidos"));
        }
        Instant agora = Instant.now();
        Instant expira = agora.plus(propriedades.validadeToken());
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer("evoluia-gateway").subject(usuario.login()).issuedAt(agora).expiresAt(expira)
                .claim("papel", usuario.papel()).claim("nome", usuario.nome());
        if (usuario.colaboradorId() != null) {
            claims.claim("colaboradorId", usuario.colaboradorId());
        }
        String token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build()))
                .getTokenValue();

        Map<String, Object> resposta = new HashMap<>();
        resposta.put("token", token);
        resposta.put("login", usuario.login());
        resposta.put("nome", usuario.nome());
        resposta.put("papel", usuario.papel());
        resposta.put("colaboradorId", usuario.colaboradorId());
        resposta.put("expiraEm", expira.toString());
        return ResponseEntity.ok(resposta);
    }
}
