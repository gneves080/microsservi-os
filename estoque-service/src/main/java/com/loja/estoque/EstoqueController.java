package com.loja.estoque;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/estoque")
public class EstoqueController {

    public record BaixaRequest(Long produtoId, Integer quantidade) {
    }

    public record EstoqueResponse(Long produtoId, Integer quantidade) {
    }

    private final ItemEstoqueRepository repo;

    public EstoqueController(ItemEstoqueRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/{produtoId}")
    public EstoqueResponse consultar(@PathVariable Long produtoId) {
        ItemEstoque item = buscar(produtoId);
        return new EstoqueResponse(item.getProdutoId(), item.getQuantidade());
    }

    @PostMapping("/baixa")
    @Transactional
    public EstoqueResponse baixar(@RequestBody BaixaRequest req) {
        if (req.quantidade() == null || req.quantidade() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantidade inválida");
        }
        ItemEstoque item = buscar(req.produtoId());
        if (item.getQuantidade() < req.quantidade()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Estoque insuficiente");
        }
        item.setQuantidade(item.getQuantidade() - req.quantidade());
        return new EstoqueResponse(item.getProdutoId(), item.getQuantidade());
    }

    private ItemEstoque buscar(Long produtoId) {
        return repo.findByProdutoId(produtoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto sem estoque cadastrado"));
    }
}
