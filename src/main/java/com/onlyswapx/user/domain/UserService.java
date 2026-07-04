package com.onlyswapx.user.domain;

import com.onlyswapx.exceptions.BusinessValidationException;
import com.onlyswapx.exceptions.DuplicateResourceException;
import com.onlyswapx.credit.infrastructure.CreditTransactionRepository;
import com.onlyswapx.exchange.infrastructure.ExchangeRepository;
import com.onlyswapx.exceptions.ResourceNotFoundException;
import com.onlyswapx.message.infrastructure.MessageRepository;
import com.onlyswapx.review.infrastructure.ReviewRepository;
import com.onlyswapx.session.infrastructure.SessionRepository;
import com.onlyswapx.skill.infrastructure.SkillRepository;
import com.onlyswapx.user.dto.UserDetailResponse;
import com.onlyswapx.user.dto.UserSummaryResponse;
import com.onlyswapx.user.infrastructure.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.onlyswapx.exceptions.EmailNotFoundException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
public class UserService implements UserDetailsService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final MessageRepository messageRepository;
    private final ReviewRepository reviewRepository;
    private final CreditTransactionRepository creditTransactionRepository;
    private final SessionRepository sessionRepository;
    private final ExchangeRepository exchangeRepository;
    private final SkillRepository skillRepository;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       MessageRepository messageRepository,
                       ReviewRepository reviewRepository,
                       CreditTransactionRepository creditTransactionRepository,
                       SessionRepository sessionRepository,
                       ExchangeRepository exchangeRepository,
                       SkillRepository skillRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.messageRepository = messageRepository;
        this.reviewRepository = reviewRepository;
        this.creditTransactionRepository = creditTransactionRepository;
        this.sessionRepository = sessionRepository;
        this.exchangeRepository = exchangeRepository;
        this.skillRepository = skillRepository;
    }

    public UserDetails loadUserByEmail(String email) throws EmailNotFoundException {
        return userRepository
                .findByEmail(email)
                .orElseThrow(() -> new EmailNotFoundException(email));
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return loadUserByEmail(email);
    }

    @PreAuthorize("isAuthenticated()")
    public UserDetailResponse findById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return UserMapper.toDetailResponse(user);
    }

    @PreAuthorize("isAuthenticated()")
    public UserDetailResponse findByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new EmailNotFoundException(email));
        return UserMapper.toDetailResponse(user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<UserSummaryResponse> findAll() {
        return userRepository.findAll().stream().map(UserMapper::toSummaryResponse).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserDetailResponse createAdmin(String email, String password, String fullName) {
        return createUser(email, password, fullName, null, null, "ADMIN");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserDetailResponse createUser(String email, String password, String fullName, String university, String career, String role) {
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email already registered: " + email);
        }
        String normalizedRole = normalizeRole(role);
        User created = User.builder()
                .email(email)
                .password(passwordEncoder.encode(password))
                .fullName(fullName != null && !fullName.isBlank() ? fullName : "OnlySwapX User")
                .university(university)
                .career(career)
                .role(normalizedRole)
                .emailVerified(true)
                .hasLoggedInBefore(true)
                .build();
        userRepository.save(created);
        return UserMapper.toDetailResponse(created);
    }

    private static final String UPLOAD_DIR = "uploads/profile-photos";

    @PreAuthorize("isAuthenticated()")
    @Transactional
    public UserDetailResponse updateProfilePhoto(String email, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessValidationException("File is empty");
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new EmailNotFoundException(email));

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessValidationException("Only image files are allowed");
        }

        try {
            Path dir = Paths.get(UPLOAD_DIR);
            Files.createDirectories(dir);
            String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "photo";
            String extension = originalName.contains(".")
                    ? originalName.substring(originalName.lastIndexOf('.'))
                    : "";
            String fileName = "user-" + user.getId() + "-" + UUID.randomUUID() + extension;
            Path target = dir.resolve(fileName);
            Files.copy(file.getInputStream(), target);

            user.setProfilePhotoUrl("/uploads/profile-photos/" + fileName);
            userRepository.save(user);
        } catch (IOException e) {
            throw new BusinessValidationException("Failed to store profile photo: " + e.getMessage());
        }

        return UserMapper.toDetailResponse(user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void updateRole(Long userId, String newRole) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setRole(normalizeRole(newRole));
        userRepository.save(user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void deleteUser(Long userId, String adminEmail) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (target.getEmail().equals(adminEmail)) {
            throw new BusinessValidationException("Admins cannot delete their own account");
        }

        messageRepository.deleteRelatedToUser(userId);
        reviewRepository.deleteRelatedToUser(userId);
        creditTransactionRepository.deleteRelatedToUser(userId);
        sessionRepository.deleteRelatedToUser(userId);
        exchangeRepository.deleteRelatedToUser(userId);
        skillRepository.deleteByUserIdHard(userId);
        userRepository.delete(target);
    }

    private String normalizeRole(String role) {
        String normalized = role == null || role.isBlank() ? "USER" : role.trim().toUpperCase();
        if (!List.of("USER", "VERIFIED_TEACHER", "ADMIN").contains(normalized)) {
            throw new BusinessValidationException("Invalid role: " + role);
        }
        return normalized;
    }
}
