package com.loja.pedido;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.loja.pedido.ClientesHttp.CatalogoClient;
import com.loja.pedido.ClientesHttp.EstoqueClient;
import com.loja.pedido.ClientesHttp.PagamentoClient;
import com.loja.pedido.ClientesHttp.PagamentoResponse;
import com.loja.pedido.ClientesHttp.ProdutoDto;

/**
 * Fluxo que atravessa TODOS os microsserviços:
 * pedido -> catálogo (preço) -> estoque (baixa) -> pedido (grava) -> pagamento (cobrança).
 */
@Service
public class PedidoService {

    private final PedidoRepository repo;
    private final CatalogoClient catalogo;
    private final EstoqueClient estoque;
    private final PagamentoClient pagamento;

    public PedidoService(PedidoRepository repo, CatalogoClient catalogo, EstoqueClient estoque,
            PagamentoClient pagamento) {
        this.repo = repo;
        this.catalogo = catalogo;
        this.estoque = estoque;
        this.pagamento = pagamento;
    }

    public Pedido criar(Long produtoId, Integer quantidade) {
        if (produtoId == null || quantidade == null || quantidade <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "produtoId e quantidade (> 0) são obrigatórios");
        }

        ProdutoDto produto = catalogo.buscar(produtoId);               // 1) catalogo-service
        estoque.baixar(produtoId, quantidade);                         // 2) estoque-service

        BigDecimal total = produto.preco().multiply(BigDecimal.valueOf(quantidade));
        Pedido pedido = repo.save(new Pedido(produtoId, quantidade, total, "CRIADO")); // 3) banco do pedido

        PagamentoResponse pag = pagamento.cobrar(pedido.getId(), total); // 4) pagamento-service (Circuit Breaker)
        pedido.setStatus("APROVADO".equals(pag.status()) ? "PAGO" : "PAGAMENTO_PENDENTE");
        return repo.save(pedido);
    }
}
