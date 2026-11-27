package com.fatec.lojinha.dto;

import java.util.List;

public final class PedidoDtos {
    private PedidoDtos() {}
    public record ItemRequest(Integer productId, Integer quantity) {}
    public record CreateRequest(
        String name, String email, String cep, String address,
        String number, String city, String state, List<ItemRequest> items
    ) {}
    public record ProductSummary(Integer id, String name, long price) {}
    public record OrderLine(Integer id, int qty, ProductSummary product) {}
    public record OrderResponse(String id, String name, List<OrderLine> lines, long total) {}
}
