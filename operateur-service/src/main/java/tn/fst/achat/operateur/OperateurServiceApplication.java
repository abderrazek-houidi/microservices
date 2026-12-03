package tn.fst.achat.operateur;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class OperateurServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OperateurServiceApplication.class, args);
    }
}
