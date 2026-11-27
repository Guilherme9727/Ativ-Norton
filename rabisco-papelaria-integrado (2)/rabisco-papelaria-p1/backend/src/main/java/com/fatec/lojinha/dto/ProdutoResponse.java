package com.fatec.lojinha.dto;

import java.util.List;

public record ProdutoResponse(
    Integer id,
    String name,
    String brand,
    String category,
    long price,
    String description,
    String color,
    List<Especificacao> specifications,
    int stock
) {
    public record Especificacao(String label, String value) {}
}
