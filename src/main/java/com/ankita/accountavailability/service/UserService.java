
package com.ankita.accountavailability.service;

import java.time.Duration;
import java.util.Locale;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.ankita.accountavailability.dto.RegisterRequest;
import com.ankita.accountavailability.entity.User;
import com.ankita.accountavailability.repository.UserRepository;

@Service
public class UserService {

    private static final Duration CACHE_TTL = Duration.ofSeconds(30);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate redisTemplate;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            StringRedisTemplate redisTemplate) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.redisTemplate = redisTemplate;
    }

    public boolean isUsernameAvailable(String username) {

        String normalizedUsername =
                username.trim().toLowerCase(Locale.ROOT);

        String cacheKey = "availability:username:" + normalizedUsername;

        return checkAvailability(
                cacheKey,
                () -> userRepository.existsByUsername(normalizedUsername)
        );
    }

    public boolean isEmailAvailable(String email) {

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        String cacheKey = "availability:email:" + normalizedEmail;

        return checkAvailability(
                cacheKey,
                () -> userRepository.existsByEmail(normalizedEmail)
        );
    }

    private boolean checkAvailability(
            String cacheKey,
            java.util.function.BooleanSupplier existsInDatabase) {

        // Redis cache: only cache usernames/emails already taken.
        // Never trust Redis as the final uniqueness authority.
        try {
            String cachedValue =
                    redisTemplate.opsForValue().get(cacheKey);

            if ("TAKEN".equals(cachedValue)) {
                return false;
            }
        } catch (DataAccessException exception) {
            // Redis unavailable: continue with PostgreSQL.
        }

        boolean exists = existsInDatabase.getAsBoolean();

        if (exists) {
            try {
                redisTemplate.opsForValue()
                        .set(cacheKey, "TAKEN", CACHE_TTL);
            } catch (DataAccessException exception) {
                // Cache failure must not break availability checks.
            }
        }

        return !exists;
    }

    @Transactional
    public User registerUser(RegisterRequest request) {

        String username =
                request.getUsername().trim().toLowerCase(Locale.ROOT);

        String email =
                request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException(
                    "Username already exists");
        }

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "Email already exists");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);

        // Never store plain-text passwords.
        user.setPassword(
                passwordEncoder.encode(request.getPassword()));

        // PostgreSQL unique constraints remain authoritative.
        User savedUser = userRepository.saveAndFlush(user);

        // Clear cache only after the database transaction commits.
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        evictCache("availability:username:" + username);
                        evictCache("availability:email:" + email);
                    }
                }
        );

        return savedUser;
    }

    private void evictCache(String cacheKey) {
        try {
            redisTemplate.delete(cacheKey);
        } catch (DataAccessException exception) {
            // Redis failure must not undo a successful registration.
        }
    }
}
