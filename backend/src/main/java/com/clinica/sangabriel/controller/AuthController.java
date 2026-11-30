package com.clinica.sangabriel.controller;

import com.clinica.sangabriel.dto.AuthMessageResponse;
import com.clinica.sangabriel.dto.LoginRequest;
import com.clinica.sangabriel.dto.LoginResponse;
import com.clinica.sangabriel.dto.RecoverDataRequest;
import com.clinica.sangabriel.dto.RecoverEmailRequest;
import com.clinica.sangabriel.dto.RecoveryCodeResponse;
import com.clinica.sangabriel.dto.RegisterRequest;
import com.clinica.sangabriel.dto.RegisterResponse;
import com.clinica.sangabriel.dto.ResetPasswordRequest;
import com.clinica.sangabriel.service.AuthService;
import com.clinica.sangabriel.service.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuthService authService;

    public AuthController(
            AuthenticationManager authenticationManager, JwtService jwtService, AuthService authService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        if (request == null || request.getUsername() == null || request.getPassword() == null
                || request.getUsername().isBlank() || request.getPassword().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Faltan credenciales");
        }
        try {
            Authentication autenticado = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    request.getUsername().trim(), request.getPassword()));
            String token = jwtService.generateToken((UserDetails) autenticado.getPrincipal());
            return ResponseEntity.ok(new LoginResponse(token));
        } catch (AuthenticationException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Credenciales incorrectas o usuario deshabilitado");
        }
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(request));
    }

    @PostMapping("/recover/email")
    public ResponseEntity<RecoveryCodeResponse> recoverByEmail(@Valid @RequestBody RecoverEmailRequest request) {
        return ResponseEntity.ok(authService.recuperarPorCorreo(request));
    }

    @PostMapping("/recover/verify-data")
    public ResponseEntity<RecoveryCodeResponse> recoverByData(@Valid @RequestBody RecoverDataRequest request) {
        return ResponseEntity.ok(authService.recuperarPorDatos(request));
    }

    @PostMapping("/recover/reset-password")
    public ResponseEntity<AuthMessageResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return ResponseEntity.ok(authService.restablecerPassword(request));
    }
}
