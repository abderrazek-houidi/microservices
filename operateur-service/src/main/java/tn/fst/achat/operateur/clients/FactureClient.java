package tn.fst.achat.operateur.clients;

import java.time.LocalDate;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** Synchronous calls to facture-service (resolved through Eureka, load balanced). */
@FeignClient(name = "facture-service")
public interface FactureClient {

    @GetMapping("/facture/retrieve-facture/{id}")
    FactureDto getFacture(@PathVariable("id") Long id);

    @GetMapping("/facture/total")
    double getTotal(@RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                    @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate);
}
