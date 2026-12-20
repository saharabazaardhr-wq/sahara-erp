package in.saharabazaar.erp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Sahara Bazaar ERP — Enterprise Retail Management System API.
 * Stack: Java 21 + Spring Boot 3, PostgreSQL (Flyway), Redis, REST, OAuth2.
 */
@SpringBootApplication
public class ErpApplication {
    public static void main(String[] args) {
        SpringApplication.run(ErpApplication.class, args);
    }
}
