package com.fatec.lojinha;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.fatec.lojinha.dto.AuthDtos.*;
import com.fatec.lojinha.dto.PedidoDtos.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @ActiveProfiles("test") @Transactional
class CrudTests {
 @Autowired ClienteController auth; @Autowired ClienteRepository clientes;
 @Autowired ContaController contas; @Autowired ProdutoController catalogo;
 @Autowired ProdutoRepository produtos; @Autowired PedidoController checkout;
 @Autowired PedidoRepository pedidos;
 private AuthResponse usuario(String email,String cpf,boolean admin){
  var resposta=(AuthResponse)auth.cadastrar(new RegisterRequest("Pessoa Teste",cpf,email,"senha1234")).getBody();
  var c=clientes.findById(resposta.user().id()).orElseThrow(); c.setAdmin(admin);clientes.saveAndFlush(c);return resposta;
 }
 private CreateRequest compra(int qty){return new CreateRequest("Pessoa Teste","p@example.com","01156000","Rua Teste","10","São Paulo","SP",List.of(new ItemRequest(1,qty)));}
 @Test void produtoCrudEPermissao(){
  var a=usuario("admin@example.com","52998224725",true);var u=usuario("u@example.com","11144477735",false);
  String h="Bearer "+a.token(), uh="Bearer "+u.token();
  var d=new ProdutoController.Dados(99,"Caderno teste","Rabisco","Escrita",1500L,"Caderno A5","Azul",List.of(),10);
  assertEquals(403,assertThrows(ResponseStatusException.class,()->catalogo.criar(d,uh)).getStatusCode().value());
  assertEquals(201,catalogo.criar(d,h).getStatusCode().value());assertEquals(200,catalogo.buscarPorId(99).getStatusCode().value());
  var novo=new ProdutoController.Dados(99,"Caderno editado","Rabisco","Escrita",1800L,"Caderno","Azul",List.of(),12);
  assertEquals(1800,catalogo.editar(99,novo,h).price());
  assertEquals(204,catalogo.excluir(99,h).getStatusCode().value());assertFalse(produtos.existsById(99));
 }
 @Test void pedidoEdicaoExclusaoEstoqueEPrivacidade(){
  var u=usuario("u@example.com","52998224725",false);var outro=usuario("outro@example.com","11144477735",false);
  String h="Bearer "+u.token(), oh="Bearer "+outro.token();int estoque=produtos.findById(1).orElseThrow().getQuantidade();
  assertEquals(401,assertThrows(ResponseStatusException.class,()->checkout.criar(compra(2),null)).getStatusCode().value());
  checkout.criar(compra(2),h);var p=checkout.listar(h).get(0);assertEquals(u.user().id(),p.customerId());
  assertTrue(checkout.listar(oh).isEmpty());assertEquals(403,assertThrows(ResponseStatusException.class,()->checkout.obter(p.code(),oh)).getStatusCode().value());
  assertEquals(200,checkout.alterar(p.code(),compra(3),h).getStatusCode().value());assertEquals(estoque-3,produtos.findById(1).orElseThrow().getQuantidade());
  assertEquals(409,checkout.alterar(p.code(),compra(99),h).getStatusCode().value());assertEquals(estoque-3,produtos.findById(1).orElseThrow().getQuantidade());
  assertEquals(3,checkout.obter(p.code(),h).lines().get(0).qty());
  assertEquals(204,checkout.excluir(p.code(),h).getStatusCode().value());assertEquals(estoque,produtos.findById(1).orElseThrow().getQuantidade());assertTrue(checkout.listar(h).isEmpty());
 }
 @Test void contaEditaSenhaInvalidaSessaoEExclui(){
  var u=usuario("u@example.com","52998224725",false);String h="Bearer "+u.token();int id=u.user().id();
  assertEquals("Nome Alterado",contas.editar(id,new ContaController.Dados("Nome Alterado","u@example.com","52998224725"),h).name());
  contas.senha(id,new ContaController.Senha("senha1234","outrasenha123"),h);
  assertEquals(401,auth.me(h).getStatusCode().value());
  var login=(AuthResponse)auth.entrar(new LoginRequest("u@example.com","outrasenha123")).getBody();
  contas.excluir(id,"Bearer "+login.token());assertEquals(401,auth.entrar(new LoginRequest("u@example.com","outrasenha123")).getStatusCode().value());
 }
}
