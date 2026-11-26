package com.loja.estoque;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class EstoqueApplication {

    public static void main(String[] args) {
        SpringApplication.run(EstoqueApplication.class, args);
    }

    @Bean
    CommandLineRunner seed(ItemEstoqueRepository repo) {
        return args -> {
            if (repo.count() == 0) {
                // produtoId é apenas um número de referência: NÃO há chave estrangeira para o catálogo
                repo.save(new ItemEstoque(1L, 10));
                repo.save(new ItemEstoque(2L, 50));
                repo.save(new ItemEstoque(3L, 30));
            }
        };
    }
}
