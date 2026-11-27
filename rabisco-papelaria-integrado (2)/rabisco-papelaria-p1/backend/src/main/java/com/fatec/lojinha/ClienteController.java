package com.fatec.lojinha;

import com.fatec.lojinha.dto.AuthDtos.*;
import com.fatec.lojinha.service.TokenService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class ClienteController {
    private final ClienteRepository clientes;
    private final TokenService tokens;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public ClienteController(ClienteRepository clientes, TokenService tokens) {
        this.clientes = clientes;
        this.tokens = tokens;
    }

    @PostMapping("/register")
    public ResponseEntity<?> cadastrar(@RequestBody RegisterRequest req) {
        if (req.name() == null || req.name().trim().length() < 3 || req.name().trim().length() > 80 ||
            req.email() == null || !req.email().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") ||
            !Validacao.senha(req.password()) || req.email().length() > 160) {
            return ResponseEntity.badRequest().body(Map.of("message", "Confira nome, e-mail e senha (mínimo de 8 caracteres)."));
        }
        String email = req.email().trim().toLowerCase();
        if (clientes.existsByEmailIgnoreCase(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Este e-mail já está cadastrado."));
        }
        if (!Validacao.cpf(req.cpf())) return ResponseEntity.badRequest().body(Map.of("message", "Informe um CPF válido."));
        if (clientes.existsByDocumento(req.cpf().replaceAll("\\D", "")))
            return ResponseEntity.status(409).body(Map.of("message", "Este CPF já está cadastrado."));
        Cliente cliente = new Cliente();
        cliente.setNome(req.name().trim());
        cliente.setEmail(email);
        cliente.setDocumento(req.cpf() == null ? null : req.cpf().replaceAll("\\D", ""));
        cliente.setSenha(encoder.encode(req.password()));
        cliente.setAtivo(1);
        clientes.save(cliente);
        return ResponseEntity.status(HttpStatus.CREATED).body(resposta(cliente));
    }

    @PostMapping("/login")
    public ResponseEntity<?> entrar(@RequestBody LoginRequest req) {
        if (req.email() == null || req.password() == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Informe e-mail e senha."));
        }
        return clientes.findByEmailIgnoreCase(req.email().trim())
            .filter(c -> c.getAtivo() == 1 && encoder.matches(req.password(), c.getSenha()))
            .<ResponseEntity<?>>map(c -> ResponseEntity.ok(resposta(c)))
            .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "E-mail ou senha incorretos.")));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        String email = extrairEmail(authorization);
        if (email == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Sessão inválida ou expirada."));
        return clientes.findByEmailIgnoreCase(email)
            .filter(c -> c.getAtivo() == 1)
            .<ResponseEntity<?>>map(c -> ResponseEntity.ok(new UserResponse(c.getCodigo(), c.getNome(), c.getEmail(), c.isAdmin())))
            .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Conta não encontrada.")));
    }

    private AuthResponse resposta(Cliente cliente) {
        return new AuthResponse(tokens.gerar(cliente.getEmail()),
            new UserResponse(cliente.getCodigo(), cliente.getNome(), cliente.getEmail(), cliente.isAdmin()));
    }

    private String extrairEmail(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) return null;
        return tokens.validarEObterEmail(authorization.substring(7));
    }
}
