package br.edu.evoluia.orientacao.adapter.in.web;

import br.edu.evoluia.orientacao.application.seguranca.Identidade;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/** Converte os cabecalhos propagados pelo gateway (JWT validado) na Identidade do caso de uso. */
@Configuration
public class IdentidadeConfig implements WebMvcConfigurer {

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parametro) {
                return parametro.getParameterType() == Identidade.class;
            }

            @Override
            public Object resolveArgument(MethodParameter parametro, ModelAndViewContainer mav, NativeWebRequest requisicao,
                                          WebDataBinderFactory binder) {
                String login = requisicao.getHeader("X-Usuario-Login");
                String papel = requisicao.getHeader("X-Usuario-Papel");
                if (login == null || login.isBlank() || papel == null || papel.isBlank()) {
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identidade ausente: acesse pelo gateway");
                }
                try {
                    String colaborador = requisicao.getHeader("X-Colaborador-Id");
                    Long colaboradorId = colaborador == null || colaborador.isBlank() ? null : Long.valueOf(colaborador);
                    return new Identidade(login, Identidade.Papel.valueOf(papel), colaboradorId);
                } catch (IllegalArgumentException e) {
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identidade invalida");
                }
            }
        });
    }
}
