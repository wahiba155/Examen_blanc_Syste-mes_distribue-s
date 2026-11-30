package ma.enset.auth;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.*;
import java.util.Base64;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class AuthConfig {
    @Bean RSAKey signingKey(@Value("${JWT_KEY_DIR:.local/keys}") String directory) throws Exception {
        Path dir=Path.of(directory); Files.createDirectories(dir);
        Path privateFile=dir.resolve("private.pem"), publicFile=dir.resolve("public.pem");
        if (!Files.exists(privateFile)) {
            var generator=KeyPairGenerator.getInstance("RSA"); generator.initialize(2048);
            var pair=generator.generateKeyPair();
            Files.writeString(privateFile,pem("PRIVATE KEY",pair.getPrivate().getEncoded()),StandardOpenOption.CREATE_NEW);
            Files.writeString(publicFile,pem("PUBLIC KEY",pair.getPublic().getEncoded()),StandardOpenOption.CREATE_NEW);
        }
        var factory=KeyFactory.getInstance("RSA");
        var privateKey=(RSAPrivateKey)factory.generatePrivate(new PKCS8EncodedKeySpec(der(privateFile)));
        var publicKey=(RSAPublicKey)factory.generatePublic(new X509EncodedKeySpec(der(publicFile)));
        return new RSAKey.Builder(publicKey).privateKey(privateKey).keyID("orders-key").build();
    }
    private String pem(String type,byte[] bytes) { return "-----BEGIN "+type+"-----\n"+Base64.getMimeEncoder(64,new byte[]{'\n'}).encodeToString(bytes)+"\n-----END "+type+"-----\n"; }
    private byte[] der(Path file) throws Exception { return Base64.getDecoder().decode(Files.readString(file,StandardCharsets.UTF_8).replaceAll("-----[^-]+-----","").replaceAll("\\s", "")); }
    @Bean JwtEncoder encoder(RSAKey key) { return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key))); }
    @Bean BCryptPasswordEncoder passwords() { return new BCryptPasswordEncoder(); }
    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.csrf(c -> c.disable()).sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a.requestMatchers("/api/auth/token","/.well-known/jwks.json","/actuator/health").permitAll().anyRequest().denyAll()).build();
    }
}
