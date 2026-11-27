package com.fatec.lojinha;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.io.InputStream;
import java.util.List;

@Component
public class DataSeeder implements ApplicationRunner {
    private final ProdutoRepository produtos;
    private final JsonMapper mapper;

    public DataSeeder(ProdutoRepository produtos, JsonMapper mapper) {
        this.produtos = produtos;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (produtos.count() > 0) return;
        try (InputStream input = new ClassPathResource("products-seed.json").getInputStream()) {
            List<SeedProduct> catalogo = mapper.readValue(input, new TypeReference<List<SeedProduct>>() {});
            for (SeedProduct seed : catalogo) {
                Produto p = new Produto();
                p.setCodigo(seed.id());
                p.setNome(seed.name());
                p.setMarca(seed.brand());
                p.setCategoria(seed.category());
                p.setDescritivo(seed.description());
                p.setCor(seed.color());
                p.setValor(BigDecimal.valueOf(seed.price(), 2));
                p.setValorPromo(BigDecimal.ZERO);
                p.setQuantidade(50);
                p.setDestaque(seed.id());
                p.setEspecificacoesJson(mapper.writeValueAsString(seed.specifications() == null ? List.of() : seed.specifications()));
                produtos.save(p);
            }
        }
    }

    private record SeedProduct(Integer id, String name, String brand, String category,
                               long price, String description, String color,
                               List<ProdutoResponseSeed> specifications) {}
    private record ProdutoResponseSeed(String label, String value) {}
}
