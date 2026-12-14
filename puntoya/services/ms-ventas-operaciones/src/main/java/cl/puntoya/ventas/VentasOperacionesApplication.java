package cl.puntoya.ventas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class VentasOperacionesApplication {
    public static void main(String[] args) {
        SpringApplication.run(VentasOperacionesApplication.class, args);
    }
}
