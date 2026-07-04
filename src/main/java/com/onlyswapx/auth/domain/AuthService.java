package com.onlyswapx.auth.domain;

import com.onlyswapx.auth.components.JwtService;
import com.onlyswapx.auth.dto.SignInRequest;
import com.onlyswapx.auth.dto.SignUpRequest;
import com.onlyswapx.auth.dto.TokenResponse;
import com.onlyswapx.auth.dto.VerifyEmailRequest;
import com.onlyswapx.credit.domain.CreditTransaction;
import com.onlyswapx.credit.infrastructure.CreditTransactionRepository;
import com.onlyswapx.email.EmailService;
import com.onlyswapx.exceptions.BusinessValidationException;
import com.onlyswapx.exceptions.DuplicateResourceException;
import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.exceptions.UnauthorizedException;
import com.onlyswapx.user.domain.User;
import com.onlyswapx.user.domain.UserRegisteredEvent;
import com.onlyswapx.user.infrastructure.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@Slf4j
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ApplicationEventPublisher eventPublisher;
    private final CreditTransactionRepository creditTransactionRepository;
    private final EmailService emailService;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Value("${auth.log-verification-codes:false}")
    private boolean logVerificationCodes;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       ApplicationEventPublisher eventPublisher,
                       CreditTransactionRepository creditTransactionRepository,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.eventPublisher = eventPublisher;
        this.creditTransactionRepository = creditTransactionRepository;
        this.emailService = emailService;
    }

    @Transactional
    public TokenResponse signUp(SignUpRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered: " + request.getEmail());
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .university(request.getUniversity())
                .career(request.getCareer())
                .emailVerified(false)
                .verificationCode(generateVerificationCode())
                .verificationCodeExpiresAt(LocalDateTime.now().plusMinutes(15))
                .hasLoggedInBefore(false)
                .build();

        userRepository.save(user);
        logVerificationCodeIfEnabled(user);
        CreditTransaction initialGrant = CreditTransaction.builder()
                        .toUser(user)
                        .amount(10)
                        .transactionType(CreditTransaction.TransactionType.INITIAL_GRANT)
                        .description("Welcome bonus")
                        .build();
        creditTransactionRepository.save(initialGrant);

        eventPublisher.publishEvent(new UserRegisteredEvent(this, user));
        return buildResponse(user);
    }

    @Transactional
    public TokenResponse signIn(SignInRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new UnauthorizedException("Invalid credentials");
        }

        return buildResponse(user);
    }

    @Transactional
    public void verifyEmail(VerifyEmailRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            return;
        }
        if (user.getVerificationCode() == null || !user.getVerificationCode().equals(request.getCode())) {
            throw new BusinessValidationException("Invalid verification code");
        }
        if (user.getVerificationCodeExpiresAt() != null
                && user.getVerificationCodeExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessValidationException("Verification code expired");
        }
        user.setEmailVerified(true);
        user.setVerificationCode(null);
        user.setVerificationCodeExpiresAt(null);
        userRepository.save(user);

        emailService.sendWelcomeEmail(user.getEmail(), user.getFullName());
    }

    @Transactional
    public void resendVerificationCode(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new BusinessValidationException("Email already verified");
        }
        user.setVerificationCode(generateVerificationCode());
        user.setVerificationCodeExpiresAt(LocalDateTime.now().plusMinutes(15));
        userRepository.save(user);
        logVerificationCodeIfEnabled(user);
        emailService.sendVerificationCodeEmail(user.getEmail(), user.getFullName(), user.getVerificationCode());
    }

    private void logVerificationCodeIfEnabled(User user) {
        if (logVerificationCodes) {
            log.warn("[OTP DEMO] Verification code for {} is {}", user.getEmail(), user.getVerificationCode());
        }
    }

    private String generateVerificationCode() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    public TokenResponse refresh(String refreshToken) {
        if (!jwtService.isValid(refreshToken)) {
            throw new UnauthorizedException("Invalid refresh token");
        }
        String email = jwtService.extractEmail(refreshToken);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));
        return buildResponse(user);
    }

    private TokenResponse buildResponse(User user) {
        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRole());
        String refreshToken = jwtService.generateRefreshToken(user.getEmail());
        return TokenResponse.builder()
                .token(token)
                .refreshToken(refreshToken)
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole())
                .creditsBalance(user.getCreditsBalance())
                .build();
    }
}
