package com.fatec.lojinha;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class RecuperacaoController {
    private final ClienteRepository clientes;
    private final ObjectProvider<JavaMailSender> correio;
    @Value("${app.reset.delivery:console}") private String entrega;
    @Value("${app.reset.from:rabisco@localhost}") private String remetente;
    public RecuperacaoController(ClienteRepository clientes, ObjectProvider<JavaMailSender> correio) {
        this.clientes = clientes; this.correio = correio;
    }
    public record Solicitar(String email) {}
    public record Redefinir(String token, String password) {}
    static String hash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }
    @PostMapping("/forgot-password")
    @Transactional
    public ResponseEntity<?> solicitar(@RequestBody Solicitar req) {
        if (req.email() == null || req.email().length() > 160 || !req.email().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
            return ResponseEntity.badRequest().body(Map.of("message", "Informe um e-mail válido."));
        Cliente c = clientes.findByEmailIgnoreCase(req.email().trim()).filter(x -> x.getAtivo() == 1).orElse(null);
        if (c != null) {
            // Uma solicitação por minuto por conta; a resposta não revela se o e-mail existe.
            if (c.getResetExpira() == null || c.getResetExpira().isBefore(Instant.now().plusSeconds(840))) {
                byte[] bytes = new byte[32]; new SecureRandom().nextBytes(bytes);
                String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                c.setResetHash(hash(token)); c.setResetExpira(Instant.now().plusSeconds(900));
                if ("console".equals(entrega)) {
                    // Canal local para apresentação. Nunca devolve o token pela API pública.
                    org.slf4j.LoggerFactory.getLogger(getClass()).info("Recuperação local para {} — código: {}", c.getEmail(), token);
                } else {
                    JavaMailSender sender = correio.getIfAvailable();
                    if (sender == null) throw new IllegalStateException("Configure o SMTP para recuperação por e-mail.");
                    SimpleMailMessage mail = new SimpleMailMessage();
                    mail.setFrom(remetente); mail.setTo(c.getEmail()); mail.setSubject("Rabisco — redefinir senha");
                    mail.setText("Seu código para redefinir a senha, válido por 15 minutos: " + token);
                    sender.send(mail);
                }
                clientes.save(c);
            }
        }
        return ResponseEntity.ok(Map.of("message", "Se a conta existir, o código será enviado pelo canal configurado. Ele vale por 15 minutos."));
    }
    @PostMapping("/reset-password")
    @Transactional
    public ResponseEntity<?> redefinir(@RequestBody Redefinir req) {
        if (req.token() == null || req.token().length() > 100 || !Validacao.senha(req.password()))
            return ResponseEntity.badRequest().body(Map.of("message", "Informe o código e uma senha de 8 caracteres ou mais (até 72 bytes)."));
        Cliente c = clientes.buscarReset(hash(req.token().trim())).orElse(null);
        if (c == null || c.getAtivo() != 1 || c.getResetExpira() == null || !c.getResetExpira().isAfter(Instant.now()))
            return ResponseEntity.badRequest().body(Map.of("message", "Código inválido ou expirado. Solicite outro."));
        c.setSenha(new BCryptPasswordEncoder().encode(req.password()));
        c.setResetHash(null); c.setResetExpira(null); clientes.save(c);
        return ResponseEntity.ok(Map.of("message", "Senha alterada."));
    }
}
