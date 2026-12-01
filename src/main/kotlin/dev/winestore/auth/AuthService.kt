package dev.winestore.auth

import dev.winestore.common.ConflictException
import dev.winestore.common.UnauthorizedException
import dev.winestore.common.hash
import dev.winestore.user.User
import dev.winestore.user.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AuthService(
    private val users: UserRepository,
    private val encoder: PasswordEncoder,
    private val jwt: JwtService,
) {

    @Transactional
    fun register(req: RegisterRequest): TokenResponse {
        val email = req.email.normalized()
        if (users.existsByEmail(email)) {
            throw ConflictException("Email already registered")
        }
        val user = users.save(User(email, encoder.hash(req.password), req.birthDate))
        return jwt.issue(user)
    }

    @Transactional(readOnly = true)
    fun login(req: LoginRequest): TokenResponse {
        val user = users.findByEmail(req.email.normalized())
        if (user == null || !encoder.matches(req.password, user.passwordHash)) {
            throw UnauthorizedException("Invalid email or password")
        }
        return jwt.issue(user)
    }

    private fun String.normalized() = trim().lowercase()
}
