package tn.fst.achat.product.cqrs.api;

import java.util.Map;
import java.util.UUID;

import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import tn.fst.achat.product.cqrs.commands.CreateProductCommand;
import tn.fst.achat.product.cqrs.commands.DeleteProductCommand;
import tn.fst.achat.product.cqrs.commands.UpdateProductCommand;
import tn.fst.achat.product.cqrs.commands.UpdateProductStockCommand;

/** Write side of CQRS: only sends commands, never reads the database. */
@RestController
@RequestMapping("/cqrs/products")
@Tag(name = "CQRS - Commands", description = "Write side: commands sent to the ProductAggregate through Axon")
public class ProductCommandController {

    private final CommandGateway commandGateway;

    public ProductCommandController(CommandGateway commandGateway) {
        this.commandGateway = commandGateway;
    }

    @PostMapping
    @Operation(summary = "CreateProductCommand")
    public ResponseEntity<Map<String, String>> create(@Valid @RequestBody ProductCommandRequest request) {
        String id = UUID.randomUUID().toString();
        commandGateway.sendAndWait(new CreateProductCommand(id, request.code(), request.libelle(), request.prix(),
                request.quantite(), request.categorie()));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("productId", id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "UpdateProductCommand")
    public Map<String, String> update(@PathVariable String id, @Valid @RequestBody ProductCommandRequest request) {
        commandGateway.sendAndWait(new UpdateProductCommand(id, request.libelle(), request.prix(), request.categorie()));
        return Map.of("productId", id);
    }

    @PutMapping("/{id}/stock")
    @Operation(summary = "UpdateProductStockCommand (delta > 0 reception, < 0 consumption)")
    public Map<String, String> moveStock(@PathVariable String id, @RequestBody StockMovementRequest request) {
        commandGateway.sendAndWait(new UpdateProductStockCommand(id, request.delta(), request.reason()));
        return Map.of("productId", id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "DeleteProductCommand")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        commandGateway.sendAndWait(new DeleteProductCommand(id));
        return ResponseEntity.noContent().build();
    }
}
