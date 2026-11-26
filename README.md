# Loja – Microsserviços com Database per Service e Circuit Breaker

Projeto Spring Boot 3 (Java 17, Maven) com **4 microsserviços independentes**.

## Arquitetura

| Serviço | Porta | Domínio | Tabela própria (H2 isolado) |
|---|---|---|---|
| `catalogo-service` | 8081 | Produtos e preços | `catalogo_produto` |
| `estoque-service` | 8082 | Quantidade em estoque | `estoque_item` |
| `pagamento-service` | 8083 | Cobranças | `pagamento_registro` |
| `pedido-service` | 8080 | Pedidos (orquestra o fluxo) | `pedido_pedido` |

```
Cliente --POST /pedidos--> pedido-service --GET--->  catalogo-service  (preço)
                                  |-------POST--->  estoque-service   (baixa)
                                  |-------POST--->  pagamento-service (cobrança) [Circuit Breaker + fallback]
```

### Database per service
Cada serviço tem seu próprio banco H2 em memória (`catalogodb`, `estoquedb`, `pagamentodb`, `pedidodb`)
e suas próprias tabelas. Nenhuma tabela tem chave estrangeira ou relacionamento JPA com tabela de outro
domínio: `produtoId` e `pedidoId` são apenas valores de referência lógica.

### Circuit Breaker (Resilience4j)
Aplicado na chamada ao `pagamento-service` (`ClientesHttp.PagamentoClient#cobrar`) com
`@CircuitBreaker(name = "pagamento", fallbackMethod = "cobrarFallback")`.
Configuração em `pedido-service/src/main/resources/application.yml`
(janela de 5 chamadas, abre com 50% de falhas após 3 chamadas, 10s aberto, depois meio-aberto).
O **fallback** devolve status `PENDENTE`, e o pedido fica `PAGAMENTO_PENDENTE` em vez de falhar.

## Como executar
Requisitos: Java 17+ e Maven 3.9+. Em 4 terminais (a partir da raiz do projeto):

```bash
mvn -pl catalogo-service  spring-boot:run
mvn -pl estoque-service   spring-boot:run
mvn -pl pagamento-service spring-boot:run
mvn -pl pedido-service    spring-boot:run
```

## Validando o fluxo completo (passa pelos 4 serviços)
Dados iniciais: produtos 1 (Notebook, estoque 10), 2 (Mouse, estoque 50), 3 (Teclado, estoque 30).

```bash
curl -X POST localhost:8080/pedidos -H "Content-Type: application/json" \
     -d '{"produtoId":2,"quantidade":3}'
# -> status "PAGO"

curl localhost:8082/estoque/2      # estoque caiu de 50 para 47
curl localhost:8083/pagamentos     # pagamento registrado
curl localhost:8080/pedidos        # pedido registrado
```

## Validando o Circuit Breaker e o fallback
```bash
# 1) Simula falha no serviço de pagamento
curl -X POST "localhost:8083/pagamentos/admin/falha?ativo=true"

# 2) Faça 3+ pedidos: o fallback é acionado e o pedido fica PAGAMENTO_PENDENTE
curl -X POST localhost:8080/pedidos -H "Content-Type: application/json" -d '{"produtoId":2,"quantidade":1}'

# 3) Estado do circuito (CLOSED -> OPEN)
curl localhost:8080/actuator/circuitbreakers

# 4) Com o circuito OPEN, as chamadas nem chegam ao pagamento-service (fallback imediato).
#    Restaure o serviço e aguarde 10s para o estado HALF_OPEN -> CLOSED
curl -X POST "localhost:8083/pagamentos/admin/falha?ativo=false"
```
Também é possível derrubar o `pagamento-service` por completo para ver o mesmo comportamento.

## Outros cenários
- Produto inexistente: `{"produtoId":99,"quantidade":1}` -> 404
- Estoque insuficiente: `{"produtoId":1,"quantidade":999}` -> 409
