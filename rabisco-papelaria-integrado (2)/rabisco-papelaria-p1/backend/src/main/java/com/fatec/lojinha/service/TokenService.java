package com.fatec.lojinha.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

@Service
public class TokenService {
    private final com.fatec.lojinha.ClienteRepository clientes;
    public TokenService(com.fatec.lojinha.ClienteRepository clientes) { this.clientes=clientes; }
    @Value("${app.auth.secret}")
    private String secret;

    @Value("${app.auth.expiration-hours:12}")
    private long expirationHours;

    public String gerar(String email) {
        long expira = Instant.now().plusSeconds(expirationHours * 3600).getEpochSecond();
        String payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString((email.toLowerCase() + "|" + expira).getBytes(StandardCharsets.UTF_8));
        return payload + "." + assinar(payload);
    }

    public String validarEObterEmail(String token) {
        try {
            String[] partes = token.split("\\.", 2);
            if (partes.length != 2 || !MessageDigest.isEqual(
                partes[1].getBytes(StandardCharsets.UTF_8), assinar(partes[0]).getBytes(StandardCharsets.UTF_8))) {
                return null;
            }
            String conteudo = new String(Base64.getUrlDecoder().decode(partes[0]), StandardCharsets.UTF_8);
            int separador = conteudo.lastIndexOf('|');
            if (separador <= 0) return null;
            String email = conteudo.substring(0, separador);
            long expira = Long.parseLong(conteudo.substring(separador + 1));
            return Instant.now().getEpochSecond() < expira ? email : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private String assinar(String texto) {
        try {
            String conteudo=new String(Base64.getUrlDecoder().decode(texto),StandardCharsets.UTF_8);
            String email=conteudo.substring(0,conteudo.lastIndexOf('|'));
            var cliente=clientes.findByEmailIgnoreCase(email).filter(c->c.getAtivo()==1).orElseThrow();
            // Trocar a senha invalida as sessões anteriores. O hash nunca entra no payload público.
            String chave=secret+":"+cliente.getCodigo()+":"+cliente.getSenha();
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(chave.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível assinar o token", e);
        }
    }
}
