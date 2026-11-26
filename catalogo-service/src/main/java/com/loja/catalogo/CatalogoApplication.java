package com.loja.catalogo;

import java.math.BigDecimal;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class CatalogoApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogoApplication.class, args);
    }

    @Bean
    CommandLineRunner seed(ProdutoRepository repo) {
        return args -> {
            if (repo.count() == 0) {
                repo.save(new Produto("Notebook", new BigDecimal("4500.00")));      // id 1
                repo.save(new Produto("Mouse sem fio", new BigDecimal("89.90")));   // id 2
                repo.save(new Produto("Teclado mecânico", new BigDecimal("249.90"))); // id 3
            }
        };
    }
}
