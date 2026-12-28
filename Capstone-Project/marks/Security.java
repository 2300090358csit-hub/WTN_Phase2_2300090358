package lab.marks;

import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.http.HttpMethod;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
class Security {
    @Bean
    JwtDecoder decoder() {
        var key = new SecretKeySpec(Base64.getDecoder().decode(System.getenv("JWT_KEY")), "HmacSHA256");
        var decoder = NimbusJwtDecoder.withSecretKey(key).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer("campus"));
        return decoder;
    }

    @Bean
    SecurityFilterChain rules(HttpSecurity http) throws Exception {
        return http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.GET, "/courses", "/courses/*", "/students/courses")
                    .hasAnyAuthority("SCOPE_ADMIN","SCOPE_FACULTY","SCOPE_STUDENT")
                .requestMatchers(HttpMethod.GET, "/marks/mine").hasAuthority("SCOPE_STUDENT")
                .requestMatchers(HttpMethod.POST, "/students").hasAuthority("SCOPE_ADMIN")
                .anyRequest().hasAnyAuthority("SCOPE_ADMIN","SCOPE_FACULTY"))
            .oauth2ResourceServer(o -> o.jwt(j -> {})).build();
    }

    @Bean
    feign.RequestInterceptor forwardToken() {
        return request -> {
            var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken jwt)
                request.header("Authorization", "Bearer " + jwt.getToken().getTokenValue());
        };
    }
}
