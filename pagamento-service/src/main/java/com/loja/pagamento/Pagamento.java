package com.loja.pagamento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "pagamento_registro")
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long pedidoId; // referência lógica, sem relacionamento JPA/FK
    private BigDecimal valor;
    private String status;
    private LocalDateTime criadoEm = LocalDateTime.now();

    protected Pagamento() {
    }

    public Pagamento(Long pedidoId, BigDecimal valor, String status) {
        this.pedidoId = pedidoId;
        this.valor = valor;
        this.status = status;
    }

    public Long getId() { return id; }
    public Long getPedidoId() { return pedidoId; }
    public BigDecimal getValor() { return valor; }
    public String getStatus() { return status; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
}
