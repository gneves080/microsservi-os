package com.loja.pagamento;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/pagamentos")
public class PagamentoController {

    public record PagamentoRequest(Long pedidoId, BigDecimal valor) {
    }

    public record PagamentoResponse(Long id, Long pedidoId, String status) {
    }

    private final PagamentoRepository repo;

    /** Chave para simular uma falha do serviço e demonstrar o Circuit Breaker no pedido-service. */
    private final AtomicBoolean simularFalha = new AtomicBoolean(false);

    public PagamentoController(PagamentoRepository repo) {
        this.repo = repo;
    }

    @PostMapping
    public PagamentoResponse cobrar(@RequestBody PagamentoRequest req) {
        if (simularFalha.get()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Gateway de pagamento indisponível");
        }
        Pagamento p = repo.save(new Pagamento(req.pedidoId(), req.valor(), "APROVADO"));
        return new PagamentoResponse(p.getId(), p.getPedidoId(), p.getStatus());
    }

    @GetMapping
    public List<Pagamento> listar() {
        return repo.findAll();
    }

    /** POST /pagamentos/admin/falha?ativo=true liga a falha simulada; ativo=false desliga. */
    @PostMapping("/admin/falha")
    public Map<String, Boolean> alternarFalha(@RequestParam boolean ativo) {
        simularFalha.set(ativo);
        return Map.of("simularFalha", ativo);
    }
}
