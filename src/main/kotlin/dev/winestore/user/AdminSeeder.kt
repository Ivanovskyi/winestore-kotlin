package dev.winestore.user

import dev.winestore.common.hash
import dev.winestore.config.AdminProperties
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import java.time.LocalDate

private val log = LoggerFactory.getLogger(AdminSeeder::class.java)

@Component
class AdminSeeder(
    private val users: UserRepository,
    private val encoder: PasswordEncoder,
    private val props: AdminProperties,
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        if (users.existsByEmail(props.email)) return

        users.save(User(props.email, encoder.hash(props.password), LocalDate.of(1990, 1, 1), Role.ADMIN))
        log.info("Admin created {}", props.email)
    }
}
