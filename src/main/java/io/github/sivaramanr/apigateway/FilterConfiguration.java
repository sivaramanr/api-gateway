package io.github.sivaramanr.apigateway;

import com.ecwid.consul.v1.ConsulClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoders;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

@Slf4j
@Configuration
public class FilterConfiguration {

    private static final String ROLE_ = "ROLE_";

    @Autowired
    private ResourceProperties resourceProperties;

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        ConsulClient a;
        http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .authorizeExchange(this::allowedPaths)
            .authorizeExchange(this::customize)
            .oauth2ResourceServer(oAuth2ResourceServerSpec -> {
                oAuth2ResourceServerSpec.jwt(jwtSpec -> jwtSpec
                    .jwtAuthenticationConverter(grantedAuthoritiesExtractor())
                );
            });
        return http.build();
    }

    private void allowedPaths(ServerHttpSecurity.AuthorizeExchangeSpec authorizeExchangeSpec) {
        authorizeExchangeSpec.pathMatchers("/actuator/**").permitAll();
    }

    private void customize(ServerHttpSecurity.AuthorizeExchangeSpec authorizeExchangeSpec) {
        for (ResourceProperties.Resource resource : resourceProperties.getResources()) {
            String pathPattern = "/" + resource.getId() + "/**";
            String[] roleArray = resource.getRoles().stream()
                    .map(role -> ROLE_ + role)
                    .toArray(String[]::new);
            authorizeExchangeSpec.pathMatchers(HttpMethod.valueOf(resource.getMethod()), pathPattern)
                    .hasAnyAuthority(roleArray);
        }

    }

    private Converter<Jwt, Mono<AbstractAuthenticationToken>> grantedAuthoritiesExtractor() {
        return jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>();

            Object resourceAccessObj = jwt.getClaim("resource_access");
            if (resourceAccessObj instanceof Map<?, ?> resourceAccess) {
                for (Map.Entry<?,?> entry : resourceAccess.entrySet()) {
                    String client = entry.getKey().toString();
                    Object clientRolesObj = ((Map<?,?>)entry.getValue()).get("roles");
                    if (clientRolesObj instanceof Collection) {
                        for (Object r : (Collection<?>) clientRolesObj) {
                            String role = r.toString();
                            authorities.add(new SimpleGrantedAuthority(ROLE_ + client + "_" + role));
                        }
                    }
                }
            }
            return Mono.just(new JwtAuthenticationToken(jwt, authorities));
        };
    }

    @Bean
    protected ReactiveJwtDecoder reactiveJwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-issuer-uri}") String jwkIssuerUri) {
        return ReactiveJwtDecoders.fromIssuerLocation(jwkIssuerUri);
    }

}
