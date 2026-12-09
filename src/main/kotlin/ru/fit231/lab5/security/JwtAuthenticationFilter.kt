package ru.fit231.lab5.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.JwtException
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.web.filter.OncePerRequestFilter
import ru.fit231.lab5.domain.UserRepositoryPort

class JwtAuthenticationFilter(
    private val tokens: JwtService,
    private val users: UserRepositoryPort,
    private val unauthorized: AuthenticationEntryPoint
) : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain
    ) {
        val header = request.getHeader(HttpHeaders.AUTHORIZATION)
        if (header != null && header.startsWith("Bearer ", ignoreCase = true)) {
            val user = try {
                val token = header.substring(7).trim()
                if (token.isEmpty()) throw BadCredentialsException("Invalid token")
                val jwt = tokens.validate(token)
                val id = jwt.subject?.toLongOrNull() ?: throw BadCredentialsException("Invalid token")
                users.findById(id)?.takeIf {
                    it.isActive && it.email == jwt.getClaimAsString("email") && it.role.name == jwt.getClaimAsString("role")
                } ?: throw BadCredentialsException("Invalid token")
            } catch (_: JwtException) {
                unauthorized.commence(request, response, BadCredentialsException("Invalid token"))
                return
            } catch (exception: BadCredentialsException) {
                unauthorized.commence(request, response, exception)
                return
            }
            val authentication = UsernamePasswordAuthenticationToken.authenticated(
                user, null, listOf(SimpleGrantedAuthority("ROLE_${user.role.name}"))
            )
            SecurityContextHolder.setContext(SecurityContextHolder.createEmptyContext().apply {
                this.authentication = authentication
            })
        }
        chain.doFilter(request, response)
    }
}
