package tn.fst.achat.product.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Synchronous REST call to stock-service. The name is resolved through Eureka and
 * the call is load balanced between instances by Spring Cloud LoadBalancer.
 */
@FeignClient(name = "stock-service")
public interface StockClient {

    @GetMapping("/stocks/{stockId}")
    StockDto getStock(@PathVariable("stockId") Long stockId);
}
