package com.fatec.lojinha;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "cliente")
public class Cliente {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer codigo;

    @Column(nullable = false, length = 80)
    private String nome;

    @Column(length = 20)
    private String telefone;

    @Column(length = 11, unique = true)
    private String documento;

    @JsonIgnore
    @Column(nullable = false, length = 100)
    private String senha;

    @Column(length = 180)
    private String logradouro;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(nullable = false)
    private int ativo = 1;
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean admin = false;
    public boolean isAdmin() { return admin; }
    public void setAdmin(boolean value) { admin = value; }

    private String resetHash;
    private java.time.Instant resetExpira;
    public String getResetHash() { return resetHash; }
    public void setResetHash(String value) { resetHash = value; }
    public java.time.Instant getResetExpira() { return resetExpira; }
    public void setResetExpira(java.time.Instant value) { resetExpira = value; }

    public Integer getCodigo() { return codigo; }
    public void setCodigo(Integer codigo) { this.codigo = codigo; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }
    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
    public String getLogradouro() { return logradouro; }
    public void setLogradouro(String logradouro) { this.logradouro = logradouro; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public int getAtivo() { return ativo; }
    public void setAtivo(int ativo) { this.ativo = ativo; }
}
