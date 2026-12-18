package com.internshiptracker.auth;

import com.internshiptracker.auth.dto.AuthResponse;
import com.internshiptracker.auth.dto.LoginRequest;
import com.internshiptracker.auth.dto.RegisterRequest;
import com.internshiptracker.auth.dto.UserResponse;
import com.internshiptracker.common.ConflictException;
import com.internshiptracker.security.JwtService;
import com.internshiptracker.security.UserPrincipal;
import com.internshiptracker.user.User;
import com.internshiptracker.user.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email is already registered");
        }
        User user = userRepository.save(new User(email, passwordEncoder.encode(request.password()),
                request.fullName().trim()));
        return issueToken(UserResponse.from(user));
    }

    /**
     * Delegates credential checking to Spring Security, which throws
     * {@link org.springframework.security.authentication.BadCredentialsException} on failure.
     */
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizeEmail(request.email()), request.password()));
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return issueToken(UserResponse.from(principal));
    }

    private AuthResponse issueToken(UserResponse user) {
        return AuthResponse.bearer(jwtService.generateToken(user.email()), jwtService.getExpirationSeconds(), user);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
