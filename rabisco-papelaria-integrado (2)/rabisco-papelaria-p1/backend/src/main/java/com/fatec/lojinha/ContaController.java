package com.fatec.lojinha;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import com.fatec.lojinha.dto.AuthDtos.*;
import com.fatec.lojinha.service.TokenService;
import java.util.*;
@RestController
@RequestMapping("/api/clientes")
public class ContaController {
 private final ClienteRepository clientes; private final Acesso acesso; private final ClienteController auth;
 public ContaController(ClienteRepository clientes,Acesso acesso,ClienteController auth){this.clientes=clientes;this.acesso=acesso;this.auth=auth;}
 public record Dados(String name,String email,String cpf){}
 public record Perfil(Integer id,String name,String email,String cpf,boolean admin){}
 public record Senha(String currentPassword,String password){}
 private Perfil dto(Cliente c){return new Perfil(c.getCodigo(),c.getNome(),c.getEmail(),c.getDocumento(),c.isAdmin());}
 @PostMapping public ResponseEntity<?> criar(@RequestBody RegisterRequest d,@RequestHeader(value="Authorization",required=false) String h){
  acesso.admin(h);var resposta=auth.cadastrar(d);
  if(resposta.getStatusCode().value()!=201)return resposta;
  var cadastro=(AuthResponse)resposta.getBody();return ResponseEntity.status(201).body(dto(encontrar(cadastro.user().id())));
 }
 @GetMapping public List<Perfil> listar(@RequestHeader(value="Authorization",required=false) String h){acesso.admin(h);return clientes.findAll().stream().filter(c->c.getAtivo()==1).map(this::dto).toList();}
 @GetMapping("/{id}") public Perfil obter(@PathVariable Integer id,@RequestHeader(value="Authorization",required=false) String h){acesso.dono(acesso.cliente(h),id);return dto(encontrar(id));}
 private Cliente encontrar(Integer id){return clientes.findById(id).filter(c->c.getAtivo()==1).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Cliente não encontrado."));}
 @PutMapping("/{id}") @Transactional
 public Perfil editar(@PathVariable Integer id,@RequestBody Dados d,@RequestHeader(value="Authorization",required=false) String h){
  acesso.dono(acesso.cliente(h),id);Cliente c=encontrar(id);
  if(d.name()==null || d.name().trim().length()<3 || d.name().length()>80 || d.email()==null || d.email().length()>160 || !d.email().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || !Validacao.cpf(d.cpf())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Confira nome, e-mail e CPF.");
  String email=d.email().trim().toLowerCase(),cpf=d.cpf().replaceAll("\\D","");
  if(clientes.findAll().stream().anyMatch(x->!x.getCodigo().equals(id) && (email.equalsIgnoreCase(x.getEmail()) || cpf.equals(x.getDocumento())))) throw new ResponseStatusException(HttpStatus.CONFLICT,"E-mail ou CPF já cadastrado.");
  c.setNome(d.name().trim());c.setEmail(email);c.setDocumento(cpf);return dto(clientes.save(c));
 }
 @PatchMapping("/{id}/senha") @Transactional
 public ResponseEntity<?> senha(@PathVariable Integer id,@RequestBody Senha d,@RequestHeader(value="Authorization",required=false) String h){
  Cliente atual=acesso.cliente(h);if(!atual.getCodigo().equals(id)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Altere somente sua senha.");
  var enc=new BCryptPasswordEncoder();if(d.currentPassword()==null || !enc.matches(d.currentPassword(),atual.getSenha()) || !Validacao.senha(d.password())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Confira a senha atual e a nova senha (mínimo 8 caracteres)." );
  atual.setSenha(enc.encode(d.password()));atual.setResetHash(null);atual.setResetExpira(null);clientes.save(atual);return ResponseEntity.noContent().build();
 }
 @DeleteMapping("/{id}") @Transactional
 public ResponseEntity<?> excluir(@PathVariable Integer id,@RequestHeader(value="Authorization",required=false) String h){
  acesso.dono(acesso.cliente(h),id);Cliente c=encontrar(id);c.setAtivo(0);c.setResetHash(null);c.setResetExpira(null);clientes.save(c);return ResponseEntity.noContent().build();
 }
}
