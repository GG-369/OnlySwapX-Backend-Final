package com.onlyswapx.config;

import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ensures the default OnlySwapX administrator account exists on startup.
 * This account is pre-verified and requires no email verification code (no MFA),
 * since it is provisioned directly by the backend rather than through public sign-up.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminInitializer implements ApplicationRunner {

    private static final String DEFAULT_ADMIN_EMAIL = "onlyswapx_admin@gmail.com";
    private static final String DEFAULT_ADMIN_PASSWORD = "onlyswapx_admin";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        userRepository.findByEmail(DEFAULT_ADMIN_EMAIL).ifPresentOrElse(
                existing -> {
                    boolean changed = false;
                    if (!"ADMIN".equals(existing.getRole())) {
                        existing.setRole("ADMIN");
                        changed = true;
                    }
                    if (Boolean.FALSE.equals(existing.getEmailVerified())) {
                        existing.setEmailVerified(true);
                        existing.setVerificationCode(null);
                        existing.setVerificationCodeExpiresAt(null);
                        changed = true;
                    }
                    if (changed) {
                        userRepository.save(existing);
                        log.info("[ADMIN INIT] Existing user '{}' ensured as verified ADMIN.", DEFAULT_ADMIN_EMAIL);
                    } else {
                        log.info("[ADMIN INIT] Default admin '{}' already present.", DEFAULT_ADMIN_EMAIL);
                    }
                },
                () -> {
                    User admin = User.builder()
                            .email(DEFAULT_ADMIN_EMAIL)
                            .password(passwordEncoder.encode(DEFAULT_ADMIN_PASSWORD))
                            .fullName("OnlySwapX Admin")
                            .role("ADMIN")
                            .emailVerified(true)
                            .hasLoggedInBefore(true)
                            .build();
                    userRepository.save(admin);
                    log.info("[ADMIN INIT] Default admin account created: {}", DEFAULT_ADMIN_EMAIL);
                }
        );
    }
}
