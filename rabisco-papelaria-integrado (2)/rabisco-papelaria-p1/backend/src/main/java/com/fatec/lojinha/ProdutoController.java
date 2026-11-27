package com.fatec.lojinha;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import com.fatec.lojinha.dto.ProdutoResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/produtos")
@CrossOrigin(origins = "*")
public class ProdutoController {
    private final ProdutoRepository produtos;
    private final JsonMapper mapper;
    private final Acesso acesso;

    public ProdutoController(ProdutoRepository produtos, JsonMapper mapper, Acesso acesso) {
        this.produtos = produtos;
        this.mapper = mapper;
        this.acesso = acesso;
    }

    @GetMapping
    public List<ProdutoResponse> listar(@RequestParam(required = false) String termo) {
        List<Produto> lista = termo == null || termo.isBlank()
            ? produtos.findAll().stream().sorted(java.util.Comparator.comparing(Produto::getCodigo)).toList()
            : produtos.buscar(termo.trim());
        return lista.stream().map(this::dto).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProdutoResponse> buscarPorId(@PathVariable Integer id) {
        return produtos.findById(id).map(p -> ResponseEntity.ok(dto(p)))
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    public record Dados(Integer id, String name, String brand, String category, Long price, String description, String color, List<ProdutoResponse.Especificacao> specifications, Integer stock) {}
    private void preencher(Produto p, Dados d) {
        if(d.name()==null || d.name().isBlank() || d.name().length()>160 || d.brand()==null || d.brand().length()>100 ||
           d.category()==null || !java.util.Set.of("Escrita","Cores & criação","Essenciais","Organização").contains(d.category()) ||
           d.price()==null || d.price()<1 || d.price()>9999999999L || d.stock()==null || d.stock()<0 || d.stock()>1000000 ||
           d.description()==null || d.description().length()>1800 || d.color()==null || d.color().length()>60 ||
           d.specifications()==null || d.specifications().size()>30 || d.specifications().stream().anyMatch(s->s==null || s.label()==null || s.value()==null || s.label().length()>120 || s.value().length()>500))
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Confira os dados do produto.");
        p.setNome(d.name().trim()); p.setMarca(d.brand()); p.setCategoria(d.category()); p.setValor(BigDecimal.valueOf(d.price(),2));
        p.setValorPromo(BigDecimal.ZERO); p.setQuantidade(d.stock());p.setDescritivo(d.description());p.setCor(d.color());
        p.setEspecificacoesJson(mapper.writeValueAsString(d.specifications()));
    }
    @PostMapping @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<?> criar(@RequestBody Dados d,@RequestHeader(value="Authorization",required=false) String h) {
        acesso.admin(h);
        if(d.id()==null || d.id()<1 || produtos.existsById(d.id())) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Informe um código positivo ainda não utilizado.");
        Produto p=new Produto();p.setCodigo(d.id());preencher(p,d);
        // INSERT explícito: uma criação concorrente não pode atualizar um produto existente.
        return inserir(p);
    }
    @org.springframework.beans.factory.annotation.Autowired private jakarta.persistence.EntityManager em;
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<?> inserir(Produto p) { em.persist(p);em.flush();return ResponseEntity.status(201).body(dto(p)); }
    @PutMapping("/{id}") @org.springframework.transaction.annotation.Transactional
    public ProdutoResponse editar(@PathVariable Integer id,@RequestBody Dados d,@RequestHeader(value="Authorization",required=false) String h) {
        acesso.admin(h);Produto p=produtos.buscarParaAtualizar(id).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"Produto não encontrado."));preencher(p,d);return dto(produtos.save(p));
    }
    @DeleteMapping("/{id}") @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<?> excluir(@PathVariable Integer id,@RequestHeader(value="Authorization",required=false) String h) {
        acesso.admin(h);Produto p=produtos.buscarParaAtualizar(id).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"Produto não encontrado."));
        Long usos=em.createQuery("select count(i) from ItemPedido i where i.produto.codigo = :id",Long.class).setParameter("id",id).getSingleResult();
        if(usos>0) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Produto com pedidos não pode ser excluído. Ajuste seu estoque para zero.");
        produtos.delete(p);produtos.flush();return ResponseEntity.noContent().build();
    }

    private ProdutoResponse dto(Produto p) {
        List<ProdutoResponse.Especificacao> specs;
        try {
            specs = mapper.readValue(p.getEspecificacoesJson() == null ? "[]" : p.getEspecificacoesJson(),
                new TypeReference<List<ProdutoResponse.Especificacao>>() {});
        } catch (Exception e) {
            specs = List.of();
        }
        BigDecimal preco = p.getPrecoAtual() == null ? BigDecimal.ZERO : p.getPrecoAtual();
        long centavos = preco.movePointRight(2).longValue();
        return new ProdutoResponse(p.getCodigo(), p.getNome(), p.getMarca(), p.getCategoria(), centavos,
            p.getDescritivo(), p.getCor(), specs, p.getQuantidade());
    }
}
