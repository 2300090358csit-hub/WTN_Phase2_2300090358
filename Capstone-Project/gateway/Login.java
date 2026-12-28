package lab.gateway;

import java.time.Instant;
import java.util.*;
import javax.crypto.spec.SecretKeySpec;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Configuration
class GatewaySecurity {
    @Bean
    SecretKeySpec key() {
        byte[] bytes = Base64.getDecoder().decode(System.getenv("JWT_KEY"));
        if (bytes.length < 32) throw new IllegalArgumentException("Provide at least 32 random bytes");
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    ReactiveJwtDecoder decoder(SecretKeySpec key) {
        var decoder = NimbusReactiveJwtDecoder.withSecretKey(key).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer("campus"));
        return decoder;
    }

    @Bean
    SecurityWebFilterChain chain(ServerHttpSecurity http) {
        return http.csrf(c -> c.disable())
            .authorizeExchange(a -> a.pathMatchers(HttpMethod.POST,"/api/login").permitAll()
                .anyExchange().authenticated())
            .oauth2ResourceServer(o -> o.jwt(j -> {})).build();
    }
}

@RestController
public class Login {
    private final JwtEncoder encoder;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    private final Map<String,String> hashes = new HashMap<>();

    public Login(SecretKeySpec key) {
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        for (String role : List.of("ADMIN","FACULTY","STUDENT")) {
            String password = System.getenv(role + "_PASSWORD");
            if (password == null || password.length() < 12)
                throw new IllegalArgumentException("Set a lab password of at least 12 characters for " + role);
            hashes.put(role, passwords.encode(password));
        }
    }

    record Credentials(String username, String password) {}

    @PostMapping("/api/login")
    public ResponseEntity<Map<String,String>> login(@RequestBody Credentials input) {
        String role = Objects.toString(input.username(),"").toUpperCase(Locale.ROOT);
        if (!hashes.containsKey(role) || input.password()==null ||
            !passwords.matches(input.password(), hashes.get(role)))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer("campus").subject(role).claim("scope",role)
            .issuedAt(now).expiresAt(now.plusSeconds(900));
        if (role.equals("STUDENT")) claims.claim("sid","1");
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header,claims.build())).getTokenValue();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("token",token,"role",role));
    }
}
