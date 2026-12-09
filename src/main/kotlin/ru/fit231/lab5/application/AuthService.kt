package ru.fit231.lab5.application

import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import ru.fit231.lab5.domain.Account
import ru.fit231.lab5.domain.AccountRepositoryPort
import ru.fit231.lab5.domain.Role
import ru.fit231.lab5.domain.User
import ru.fit231.lab5.security.JwtService

data class SessionToken(val token: String, val email: String, val role: Role)

@Service
class AuthService(
    private val accounts: AccountRepositoryPort,
    private val passwords: PasswordEncoder,
    private val tokens: JwtService
) {
    private val missingHash = passwords.encode(java.util.UUID.randomUUID().toString())

    fun register(email: String, password: String, name: String): SessionToken {
        val parts = name.trim().split(Regex("\\s+"), limit = 2)
        return session(createAccount(email, password, parts.first(), parts.getOrElse(1) { "" }, Role.USER))
    }

    fun login(email: String, password: String): SessionToken {
        val account = accounts.findAccountByEmail(email.lowercase())
        if (password.toByteArray().size > 72 ||
            !passwords.matches(password, account?.passwordHash ?: missingHash) ||
            account == null || account.passwordHash == null || !account.user.isActive
        ) {
            throw BadCredentialsException("Invalid email or password")
        }
        return session(account.user)
    }

    fun createAdmin(email: String, password: String) {
        val existing = accounts.findAccountByEmail(email.lowercase())
        if (existing != null) {
            require(existing.user.role == Role.ADMIN) { "ADMIN_EMAIL belongs to an existing non-admin user" }
            return
        }
        createAccount(email, password, "Admin", "", Role.ADMIN)
    }

    private fun createAccount(email: String, password: String, firstName: String, lastName: String, role: Role): User {
        val normalized = email.lowercase()
        if (accounts.existsByEmail(normalized)) throw AlreadyExistsException("User with this email already exists")
        if (password.length < 6 || password.toByteArray().size > 72) {
            throw InvalidPasswordException("Password must have at least 6 characters and at most 72 UTF-8 bytes")
        }
        val user = User(0, normalized, firstName, lastName, true, role)
        return accounts.createAccount(Account(user, passwords.encode(password)))
    }

    private fun session(user: User) = SessionToken(tokens.issue(user), user.email, user.role)
}
