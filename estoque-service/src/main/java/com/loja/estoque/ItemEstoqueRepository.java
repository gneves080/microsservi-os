package com.loja.estoque;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemEstoqueRepository extends JpaRepository<ItemEstoque, Long> {
    Optional<ItemEstoque> findByProdutoId(Long produtoId);
}
