package dev.harsh.chatterbox.auth;

import dev.harsh.chatterbox.auth.dto.AuthResponse;
import dev.harsh.chatterbox.auth.dto.LoginRequest;
import dev.harsh.chatterbox.auth.dto.RegisterRequest;
import dev.harsh.chatterbox.user.User;
import dev.harsh.chatterbox.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final AuthenticationManager authenticationManager;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .build();

        user = userRepository.save(user);

        String token = jwtProvider.generateToken(user.getUsername());

        return AuthResponse.builder()
                .userId(user.getId())
                .token(token)
                .username(user.getUsername())
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String token = jwtProvider.generateToken(request.getUsername());

        return AuthResponse.builder()
                .userId(user.getId())
                .token(token)
                .username(request.getUsername())
                .build();
    }
}
