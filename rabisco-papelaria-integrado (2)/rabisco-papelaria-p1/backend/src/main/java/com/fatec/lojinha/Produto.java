package com.fatec.lojinha;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "produto")
public class Produto {
    @Id
    private Integer codigo;

    @Column(nullable = false, length = 160)
    private String nome;

    @Column(length = 100)
    private String marca;

    @Column(length = 80)
    private String categoria;

    @Column(length = 1800)
    private String descritivo;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor = BigDecimal.ZERO;

    @Column(nullable = false)
    private int quantidade = 0;

    @Column(precision = 10, scale = 2)
    private BigDecimal valorPromo = BigDecimal.ZERO;

    private int destaque = 0;

    @Column(length = 60)
    private String cor;

    @Lob
    private String especificacoesJson = "[]";

    public Integer getCodigo() { return codigo; }
    public void setCodigo(Integer codigo) { this.codigo = codigo; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public String getDescritivo() { return descritivo; }
    public void setDescritivo(String descritivo) { this.descritivo = descritivo; }
    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
    public int getQuantidade() { return quantidade; }
    public void setQuantidade(int quantidade) { this.quantidade = quantidade; }
    public BigDecimal getValorPromo() { return valorPromo; }
    public void setValorPromo(BigDecimal valorPromo) { this.valorPromo = valorPromo; }
    public int getDestaque() { return destaque; }
    public void setDestaque(int destaque) { this.destaque = destaque; }
    public String getCor() { return cor; }
    public void setCor(String cor) { this.cor = cor; }
    public String getEspecificacoesJson() { return especificacoesJson; }
    public void setEspecificacoesJson(String especificacoesJson) { this.especificacoesJson = especificacoesJson; }

    public BigDecimal getPrecoAtual() {
        return valorPromo != null && valorPromo.compareTo(BigDecimal.ZERO) > 0 ? valorPromo : valor;
    }
}
