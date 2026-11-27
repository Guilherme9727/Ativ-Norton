package com.fatec.lojinha;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import com.fatec.lojinha.dto.AuthDtos.*;
import com.fatec.lojinha.dto.PedidoDtos.*;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FluxosTests {
 @Autowired ClienteController auth;
 @Autowired RecuperacaoController reset;
 @Autowired ClienteRepository clientes;
 @Autowired PedidoController checkout;
 @Autowired PedidoRepository pedidos;
 @Autowired ProdutoRepository produtos;
 @Test void cadastroCpfLoginRecuperacao() {
  assertEquals(400, auth.cadastrar(new RegisterRequest("Teste Pessoa", "11111111111", "a@example.com", "senha1234")).getStatusCode().value());
  assertEquals(201, auth.cadastrar(new RegisterRequest("Teste Pessoa", "52998224725", "a@example.com", "senha1234")).getStatusCode().value());
  assertEquals(409, auth.cadastrar(new RegisterRequest("Outra Pessoa", "52998224725", "b@example.com", "senha1234")).getStatusCode().value());
  assertEquals(200, auth.entrar(new LoginRequest("a@example.com", "senha1234")).getStatusCode().value());
  assertEquals(200, reset.solicitar(new RecuperacaoController.Solicitar("a@example.com")).getStatusCode().value());
  Cliente c=clientes.findByEmailIgnoreCase("a@example.com").orElseThrow();
  assertNotNull(c.getResetHash()); assertTrue(c.getResetExpira().isAfter(Instant.now()));
  c.setResetHash(RecuperacaoController.hash("codigo-teste")); c.setResetExpira(Instant.now().minusSeconds(1)); clientes.saveAndFlush(c);
  assertEquals(400, reset.redefinir(new RecuperacaoController.Redefinir("codigo-teste", "novasenha123")).getStatusCode().value());
  c.setResetExpira(Instant.now().plusSeconds(600)); clientes.saveAndFlush(c);
  assertEquals(200, reset.redefinir(new RecuperacaoController.Redefinir("codigo-teste", "novasenha123")).getStatusCode().value());
  assertEquals(400, reset.redefinir(new RecuperacaoController.Redefinir("codigo-teste", "novasenha123")).getStatusCode().value());
  assertEquals(401, auth.entrar(new LoginRequest("a@example.com", "senha1234")).getStatusCode().value());
  assertEquals(200, auth.entrar(new LoginRequest("a@example.com", "novasenha123")).getStatusCode().value());
 }
 @Test void pedidoGravaItensTotalEBaixaEstoque() {
  var login=(AuthResponse)auth.cadastrar(new RegisterRequest("Teste Pessoa","52998224725","p@example.com","senha1234")).getBody();
  String h="Bearer "+login.token();
  Produto p=produtos.findById(1).orElseThrow(); int estoque=p.getQuantidade(); long antes=pedidos.count();
  CreateRequest req=new CreateRequest("Teste Pessoa", "p@example.com", "01156000", "Rua Teste", "10", "São Paulo", "SP", List.of(new ItemRequest(1, 2)));
  var resposta=checkout.criar(req,h);
  assertEquals(201,resposta.getStatusCode().value());
  assertEquals(estoque-2,produtos.findById(1).orElseThrow().getQuantidade());
  assertEquals(antes+1,pedidos.count());
  OrderResponse order=(OrderResponse)resposta.getBody();
  assertEquals(p.getPrecoAtual().movePointRight(2).longValue()*2,order.total());
  var pedido=pedidos.findAll().get(pedidos.findAll().size()-1); assertEquals(1,pedido.getItens().size());
  long contagem=pedidos.count(); int atual=p.getQuantidade();
  assertEquals(409,checkout.criar(new CreateRequest("Teste Pessoa", "p@example.com", "01156000", "Rua Teste", "10", "São Paulo", "SP", List.of(new ItemRequest(1,99))),h).getStatusCode().value());
  assertEquals(contagem,pedidos.count()); assertEquals(atual,p.getQuantidade());
 }
}
