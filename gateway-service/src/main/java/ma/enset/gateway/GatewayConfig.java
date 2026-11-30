package ma.enset.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.*;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;

@Configuration
public class GatewayConfig {
    @Bean RouteLocator routes(RouteLocatorBuilder b) {
        return b.routes()
            .route("auth",r -> r.path("/api/auth/token").uri("lb://auth-service"))
            .route("customers-read",r -> r.path("/api/customers","/api/customers/**").and().method(HttpMethod.GET).uri("lb://customer-query"))
            .route("customers-write",r -> r.path("/api/customers","/api/customers/**").uri("lb://customer-command"))
            .route("inventory-read",r -> r.path("/api/categories","/api/categories/**","/api/products","/api/products/**").and().method(HttpMethod.GET).uri("lb://inventory-query"))
            .route("inventory-write",r -> r.path("/api/categories","/api/categories/**","/api/products","/api/products/**").uri("lb://inventory-command"))
            .route("orders-read",r -> r.path("/api/orders","/api/orders/**").and().method(HttpMethod.GET).uri("lb://order-query"))
            .route("orders-write",r -> r.path("/api/orders","/api/orders/**").uri("lb://order-command"))
            .route("analytics",r -> r.path("/api/analytics/**").uri("lb://analytics-service")).build();
    }
    @Bean SecurityWebFilterChain security(ServerHttpSecurity http) {
        return http.csrf(c -> c.disable()).securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
            .authorizeExchange(a -> a.pathMatchers(HttpMethod.POST,"/api/auth/token").permitAll().pathMatchers("/actuator/health").permitAll().anyExchange().authenticated())
            .oauth2ResourceServer(o -> o.jwt(j -> {})).build();
    }
    @Bean ReactiveJwtDecoder decoder(@Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String uri) {
        var decoder=NimbusReactiveJwtDecoder.withJwkSetUri(uri).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer("distributed-order-system"));
        return decoder;
    }
}
