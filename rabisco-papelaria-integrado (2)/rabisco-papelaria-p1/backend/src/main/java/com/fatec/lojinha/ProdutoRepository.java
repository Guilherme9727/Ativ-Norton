package com.fatec.lojinha;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProdutoRepository extends JpaRepository<Produto, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Produto p where p.codigo = :id")
    Optional<Produto> buscarParaAtualizar(@Param("id") Integer id);

    @Query("select p from Produto p where lower(p.nome) like lower(concat('%', :termo, '%')) " +
           "or lower(p.marca) like lower(concat('%', :termo, '%')) order by p.destaque desc, p.nome")
    List<Produto> buscar(@Param("termo") String termo);
}
