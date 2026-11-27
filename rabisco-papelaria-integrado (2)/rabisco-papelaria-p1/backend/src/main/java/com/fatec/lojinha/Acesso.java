package com.fatec.lojinha;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.fatec.lojinha.service.TokenService;
@Service
public class Acesso {
 private final ClienteRepository clientes; private final TokenService tokens;
 public Acesso(ClienteRepository clientes, TokenService tokens) { this.clientes=clientes; this.tokens=tokens; }
 public Cliente cliente(String authorization) {
  String email=authorization != null && authorization.startsWith("Bearer ") ? tokens.validarEObterEmail(authorization.substring(7)) : null;
  if(email==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Entre na sua conta.");
  return clientes.findByEmailIgnoreCase(email).filter(c->c.getAtivo()==1).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Conta indisponível."));
 }
 public Cliente admin(String header) { Cliente c=cliente(header); if(!c.isAdmin()) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Acesso exclusivo do administrador."); return c; }
 public void dono(Cliente c, Integer id) { if(!c.isAdmin() && !c.getCodigo().equals(id)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Acesso não autorizado."); }
}
