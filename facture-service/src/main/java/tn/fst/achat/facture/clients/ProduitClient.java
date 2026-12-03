package tn.fst.achat.facture.clients;

import java.util.Collection;
import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Synchronous call to product-service (resolved through Eureka, load balanced). */
@FeignClient(name = "product-service")
public interface ProduitClient {

    @GetMapping("/produits/batch")
    List<ProduitDto> getProduits(@RequestParam("ids") Collection<Long> ids);
}
