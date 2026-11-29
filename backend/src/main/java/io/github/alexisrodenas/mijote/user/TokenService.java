package io.github.alexisrodenas.mijote.user;

import io.github.alexisrodenas.mijote.config.MijoteProperties;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Issues the signed tokens that the API accepts as proof of identity. */
@Service
public class TokenService {

    static final String ISSUER = "mijote";

    private final JwtEncoder encoder;
    private final MijoteProperties properties;

    public TokenService(JwtEncoder encoder, MijoteProperties properties) {
        this.encoder = encoder;
        this.properties = properties;
    }

    public String issue(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .issuedAt(now)
                .expiresAt(now.plus(properties.jwt().ttl()))
                .subject(user.getId().toString())
                .claim("name", user.getDisplayName())
                .claim("role", user.getRole().name())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /** Id of the user a validated token belongs to. */
    public static long userId(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}
