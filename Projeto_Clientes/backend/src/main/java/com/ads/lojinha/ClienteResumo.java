package com.ads.lojinha;

public record ClienteResumo(int codigo, String nome, String email,
        String telefone, String documento, String logradouro, int ativo) {
    public ClienteResumo(Cliente cliente) {
        this(cliente.getCodigo(), cliente.getNome(), cliente.getEmail(),
            cliente.getTelefone(), cliente.getDocumento(),
            cliente.getLogradouro(), cliente.getAtivo());
    }
}
