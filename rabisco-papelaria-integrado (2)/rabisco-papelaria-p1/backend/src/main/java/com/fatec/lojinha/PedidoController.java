package com.fatec.lojinha;

import com.fatec.lojinha.dto.PedidoDtos.*;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@RestController
@RequestMapping("/api/pedidos")
@CrossOrigin(origins = "*")
public class PedidoController {
    private final PedidoRepository pedidos;
    private final ProdutoRepository produtos;
    private final Acesso acesso;

    public PedidoController(PedidoRepository pedidos, ProdutoRepository produtos, Acesso acesso) {
        this.pedidos = pedidos;
        this.produtos = produtos;
        this.acesso = acesso;
    }

    @PostMapping
    @Transactional
    public ResponseEntity<?> criar(@RequestBody CreateRequest req,@RequestHeader(value="Authorization",required=false) String h) {
        Cliente cliente=acesso.cliente(h);
        return salvar(req, new Pedido(), cliente);
    }

    private ResponseEntity<?> salvar(CreateRequest req, Pedido pedido, Cliente cliente) {
        if (req.name() == null || req.name().trim().isBlank() || req.email() == null ||
            !req.email().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") ||
            req.cep() == null || req.cep().replaceAll("\\D", "").length() != 8 ||
            req.address() == null || req.address().isBlank() || req.number() == null || req.number().isBlank() ||
            req.city() == null || req.city().isBlank() || req.state() == null || req.state().length() != 2 ||
            req.items() == null || req.items().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Os dados de entrega ou os itens do pedido são inválidos."));
        }
        if (req.name().length() > 80 || req.email().length() > 160 || req.address().length() > 180 ||
            req.number().length() > 15 || req.city().length() > 80 ||
            !java.util.Set.of("AC","AL","AP","AM","BA","CE","DF","ES","GO","MA","MT","MS","MG","PA","PB","PR","PE","PI","RJ","RN","RS","RO","RR","SC","SP","SE","TO").contains(req.state()))
            return ResponseEntity.badRequest().body(Map.of("message", "Confira os limites dos campos e a UF de entrega."));
        if (req.items().size() > 50) return ResponseEntity.badRequest().body(Map.of("message", "O pedido contém itens demais."));

        // Agrupa IDs repetidos para que a mesma mercadoria não ultrapasse o estoque disponível.
        Map<Integer, Integer> quantidades = new java.util.TreeMap<>();
        for (ItemRequest item : req.items()) {
            if (item == null || item.productId() == null || item.quantity() == null ||
                item.quantity() < 1 || item.quantity() > 99) {
                return ResponseEntity.badRequest().body(Map.of("message", "Quantidade ou produto inválido."));
            }
            int acumulada = quantidades.getOrDefault(item.productId(), 0) + item.quantity();
            if (acumulada > 99) return ResponseEntity.badRequest().body(Map.of("message", "Limite de 99 unidades por produto."));
            quantidades.put(item.productId(), acumulada);
        }

        // Primeiro valida todos os produtos e preços; só depois baixa o estoque.
        Map<Integer,Integer> anteriores = new java.util.TreeMap<>();
        for(ItemPedido item:pedido.getItens()) anteriores.merge(item.getProduto().getCodigo(),item.getQuantidade(),Integer::sum);
        // Trava todos os produtos em ordem, incluindo os removidos, para evitar deadlocks.
        java.util.Set<Integer> ids=new java.util.TreeSet<>(quantidades.keySet());ids.addAll(anteriores.keySet());
        Map<Integer,Produto> travados=new java.util.TreeMap<>();
        for(Integer id:ids) travados.put(id,produtos.buscarParaAtualizar(id).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,"Produto não encontrado.")));
        List<ValidatedItem> validados = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        List<OrderLine> linhas = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : quantidades.entrySet()) {
            Produto produto = travados.get(entry.getKey());
            if (produto == null) return ResponseEntity.badRequest().body(Map.of("message", "Um dos produtos não foi encontrado."));
            int quantidade = entry.getValue();
            if (produto.getQuantidade() + anteriores.getOrDefault(produto.getCodigo(),0) < quantidade) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Estoque insuficiente para: " + produto.getNome()));
            }
            BigDecimal preco = produto.getPrecoAtual();
            total = total.add(preco.multiply(BigDecimal.valueOf(quantidade)));
            validados.add(new ValidatedItem(produto, quantidade, preco));
            linhas.add(new OrderLine(produto.getCodigo(), quantidade,
                new ProductSummary(produto.getCodigo(), produto.getNome(), preco.movePointRight(2).longValue())));
        }

        pedido.setCliente(cliente);
        pedido.setNomeCliente(req.name().trim());
        pedido.setEmailCliente(req.email().trim().toLowerCase());
        pedido.setCep(req.cep().replaceAll("\\D", ""));
        pedido.setEndereco(req.address().trim());
        pedido.setNumero(req.number().trim());
        pedido.setCidade(req.city().trim());
        pedido.setEstado(req.state().trim().toUpperCase());

        for(var old:anteriores.entrySet()) { Produto p=travados.get(old.getKey());p.setQuantidade(p.getQuantidade()+old.getValue()); }
        pedido.getItens().clear();
        for (ValidatedItem validado : validados) {
            validado.produto().setQuantidade(validado.produto().getQuantidade() - validado.quantidade());
            ItemPedido linha = new ItemPedido();
            linha.setProduto(validado.produto());
            linha.setQuantidade(validado.quantidade());
            linha.setValorUnitario(validado.preco());
            pedido.adicionarItem(linha);
        }
        pedido.setValorTotal(total);
        Pedido salvo = pedidos.save(pedido);
        long totalCentavos = total.movePointRight(2).longValue();
        String idExibicao = "RB-" + String.format("%08d", salvo.getCodigoPedido());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new OrderResponse(idExibicao, salvo.getNomeCliente(), linhas, totalCentavos));
    }

    public record Detalhes(Long code,String id,Integer customerId,String name,String email,String cep,String address,String number,String city,String state,java.time.LocalDateTime date,List<OrderLine> lines,long total) {}
    private Detalhes dto(Pedido p) {
        return new Detalhes(p.getCodigoPedido(),"RB-"+String.format("%08d",p.getCodigoPedido()),p.getCliente()==null?null:p.getCliente().getCodigo(),p.getNomeCliente(),p.getEmailCliente(),p.getCep(),p.getEndereco(),p.getNumero(),p.getCidade(),p.getEstado(),p.getDataPedido(),p.getItens().stream().map(i->new OrderLine(i.getProduto().getCodigo(),i.getQuantidade(),new ProductSummary(i.getProduto().getCodigo(),i.getProduto().getNome(),i.getValorUnitario().movePointRight(2).longValue()))).toList(),p.getValorTotal().movePointRight(2).longValue());
    }
    private Pedido autorizado(Long id,Cliente c,boolean trava) {
        Pedido p=(trava?pedidos.bloquear(id):pedidos.findById(id)).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND,"Pedido não encontrado."));
        acesso.dono(c,p.getCliente()==null?null:p.getCliente().getCodigo());return p;
    }
    @GetMapping @Transactional
    public List<Detalhes> listar(@RequestHeader(value="Authorization",required=false) String h) {
        Cliente c=acesso.cliente(h);
        return (c.isAdmin()?pedidos.findAll():pedidos.findByClienteCodigoOrderByCodigoPedidoDesc(c.getCodigo())).stream().map(this::dto).toList();
    }
    @GetMapping("/cliente/{id}") @Transactional
    public List<Detalhes> porCliente(@PathVariable Integer id,@RequestHeader(value="Authorization",required=false) String h) {
        acesso.dono(acesso.cliente(h),id);return pedidos.findByClienteCodigoOrderByCodigoPedidoDesc(id).stream().map(this::dto).toList();
    }
    @GetMapping("/{id}") @Transactional
    public Detalhes obter(@PathVariable Long id,@RequestHeader(value="Authorization",required=false) String h) { return dto(autorizado(id,acesso.cliente(h),false)); }
    @PutMapping("/{id}") @Transactional
    public ResponseEntity<?> alterar(@PathVariable Long id,@RequestBody CreateRequest req,@RequestHeader(value="Authorization",required=false) String h) {
        Pedido p=autorizado(id,acesso.cliente(h),true);
        var result=salvar(req,p,p.getCliente());
        return ResponseEntity.status(result.getStatusCode().value()==201?200:result.getStatusCode().value()).body(result.getBody());
    }
    @DeleteMapping("/{id}") @Transactional
    public ResponseEntity<?> excluir(@PathVariable Long id,@RequestHeader(value="Authorization",required=false) String h) {
        Pedido p=autorizado(id,acesso.cliente(h),true);
        p.getItens().stream().sorted(java.util.Comparator.comparing(i->i.getProduto().getCodigo())).forEach(i->{
            Produto produto=produtos.buscarParaAtualizar(i.getProduto().getCodigo()).orElseThrow();
            produto.setQuantidade(produto.getQuantidade()+i.getQuantidade());
        });
        pedidos.delete(p);pedidos.flush();return ResponseEntity.noContent().build();
    }
    private record ValidatedItem(Produto produto, int quantidade, BigDecimal preco) {}
}
