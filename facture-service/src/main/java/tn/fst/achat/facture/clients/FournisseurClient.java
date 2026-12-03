package tn.fst.achat.facture.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Synchronous call to fournisseur-service (resolved through Eureka). */
@FeignClient(name = "fournisseur-service")
public interface FournisseurClient {

    @GetMapping("/fournisseurs/{id}")
    FournisseurDto getFournisseur(@PathVariable("id") Long id);
}
