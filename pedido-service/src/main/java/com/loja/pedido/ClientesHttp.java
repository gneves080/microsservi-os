package com.loja.pedido;

import java.math.BigDecimal;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

/**
 * Clientes HTTP dos outros microsserviços. Ficam juntos neste arquivo apenas para facilitar a leitura.
 */
public final class ClientesHttp {

    private ClientesHttp() {
    }

    static RestClient criar(String baseUrl) {
        var settings = ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(Duration.ofSeconds(2))
                .withReadTimeout(Duration.ofSeconds(3));
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(ClientHttpRequestFactories.get(settings))
                .build();
    }

    // ---------- DTOs ----------
    public record ProdutoDto(Long id, String nome, BigDecimal preco) {
    }

    public record BaixaRequest(Long produtoId, Integer quantidade) {
    }

    public record PagamentoRequest(Long pedidoId, BigDecimal valor) {
    }

    public record PagamentoResponse(Long id, Long pedidoId, String status) {
    }

    // ---------- Catálogo ----------
    @Component
    public static class CatalogoClient {
        private final RestClient http;

        public CatalogoClient(@Value("${servicos.catalogo-url}") String url) {
            this.http = criar(url);
        }

        public ProdutoDto buscar(Long id) {
            try {
                return http.get().uri("/produtos/{id}", id).retrieve().body(ProdutoDto.class);
            } catch (HttpClientErrorException.NotFound e) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado no catálogo");
            }
        }
    }

    // ---------- Estoque ----------
    @Component
    public static class EstoqueClient {
        private final RestClient http;

        public EstoqueClient(@Value("${servicos.estoque-url}") String url) {
            this.http = criar(url);
        }

        public void baixar(Long produtoId, Integer quantidade) {
            try {
                http.post().uri("/estoque/baixa").body(new BaixaRequest(produtoId, quantidade))
                        .retrieve().toBodilessEntity();
            } catch (HttpClientErrorException e) {
                HttpStatusCode status = e.getStatusCode();
                throw new ResponseStatusException(status, "Falha na baixa de estoque: " + e.getStatusText());
            }
        }
    }

    // ---------- Pagamento (protegido por Circuit Breaker) ----------
    @Component
    public static class PagamentoClient {
        private final RestClient http;

        public PagamentoClient(@Value("${servicos.pagamento-url}") String url) {
            this.http = criar(url);
        }

        @CircuitBreaker(name = "pagamento", fallbackMethod = "cobrarFallback")
        public PagamentoResponse cobrar(Long pedidoId, BigDecimal valor) {
            return http.post().uri("/pagamentos").body(new PagamentoRequest(pedidoId, valor))
                    .retrieve().body(PagamentoResponse.class);
        }

        /**
         * Fallback: chamado quando o pagamento-service falha OU quando o circuito está ABERTO.
         * O pedido não é perdido: fica como PAGAMENTO_PENDENTE para ser reprocessado depois.
         */
        public PagamentoResponse cobrarFallback(Long pedidoId, BigDecimal valor, Throwable ex) {
            return new PagamentoResponse(null, pedidoId, "PENDENTE");
        }
    }
}
