package ma.enset.auth;

import java.time.Instant;
import java.util.Map;
import com.nimbusds.jose.jwk.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuthController {
    private final JwtEncoder encoder;
    private final RSAKey key;
    private final BCryptPasswordEncoder passwords;
    private final String username,hash;
    public AuthController(JwtEncoder encoder,RSAKey key,BCryptPasswordEncoder passwords,@Value("${DEMO_USERNAME:admin}") String username,@Value("${DEMO_PASSWORD_HASH}") String hash) {
        this.encoder=encoder; this.key=key; this.passwords=passwords; this.username=username; this.hash=hash;
    }
    public record Login(@NotBlank String username,@NotBlank String password) { }
    @PostMapping("/api/auth/token")
    public ResponseEntity<?> login(@Valid @RequestBody Login login) {
        boolean passwordMatches=passwords.matches(login.password(),hash);
        if (!username.equals(login.username()) || !passwordMatches) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message","Identifiants incorrects"));
        var now=Instant.now();
        var claims=JwtClaimsSet.builder().issuer("distributed-order-system").subject(username).issuedAt(now).expiresAt(now.plusSeconds(3600)).build();
        var header=JwsHeader.with(SignatureAlgorithm.RS256).keyId(key.getKeyID()).build();
        String token=encoder.encode(JwtEncoderParameters.from(header,claims)).getTokenValue();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("access_token",token,"token_type","Bearer","expires_in",3600));
    }
    @GetMapping("/.well-known/jwks.json") public Map<String,Object> jwks() { return new JWKSet(key.toPublicJWK()).toJSONObject(); }
}
