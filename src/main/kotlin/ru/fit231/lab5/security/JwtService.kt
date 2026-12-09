package ru.fit231.lab5.security

import org.springframework.beans.factory.annotation.Value
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.*
import org.springframework.stereotype.Service
import ru.fit231.lab5.domain.User
import java.time.Duration
import java.time.Instant
import javax.crypto.spec.SecretKeySpec

@Service
class JwtService(
    @Value("\${jwt.secret}") secret: String,
    @Value("\${jwt.expiration-ms}") private val expirationMs: Long
) {
    private val issuer = "food-delivery"
    private val algorithm = MacAlgorithm.HS256
    private val key = SecretKeySpec(secret.toByteArray().also {
        require(it.size >= 32) { "JWT_SECRET must be at least 32 bytes" }
    }, "HmacSHA256")
    private val encoder = NimbusJwtEncoder.withSecretKey(key).algorithm(algorithm).build()
    private val decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(algorithm).build().apply {
        setJwtValidator(DelegatingOAuth2TokenValidator(JwtTimestampValidator(Duration.ZERO), JwtIssuerValidator(issuer)))
    }

    init {
        require(expirationMs > 0) { "JWT_EXPIRATION must be positive" }
    }

    fun issue(user: User): String {
        val now = Instant.now()
        val claims = JwtClaimsSet.builder().issuer(issuer).subject(user.id.toString())
            .issuedAt(now).expiresAt(now.plusMillis(expirationMs))
            .claim("email", user.email).claim("role", user.role.name).build()
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(algorithm).build(), claims)).tokenValue
    }

    fun validate(token: String): Jwt {
        val jwt = decoder.decode(token)
        if (jwt.expiresAt == null) throw BadJwtException("Missing expiration")
        return jwt
    }
}
