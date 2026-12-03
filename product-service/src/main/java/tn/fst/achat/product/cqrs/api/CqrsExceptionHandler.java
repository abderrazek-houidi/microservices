package tn.fst.achat.product.cqrs.api;

import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.eventsourcing.AggregateDeletedException;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Translates Axon exceptions into HTTP answers for the CQRS endpoints. */
@RestControllerAdvice(assignableTypes = {ProductCommandController.class, ProductQueryController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CqrsExceptionHandler {

    @ExceptionHandler({AggregateNotFoundException.class, ProductViewNotFoundException.class})
    public ProblemDetail notFound(Exception e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
                e instanceof AggregateDeletedException ? "Product was deleted" : e.getMessage());
    }

    /** Business rule rejected by the aggregate (possibly on another replica, through Axon Server). */
    @ExceptionHandler({IllegalArgumentException.class, CommandExecutionException.class})
    public ProblemDetail rejected(Exception e) {
        String message = rootMessage(e);
        HttpStatus status = message.contains("not found") || message.contains("was not found")
                || message.contains("deleted") ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
        return ProblemDetail.forStatusAndDetail(status, message);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalid(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " " + f.getDefaultMessage())
                .reduce((a, b) -> a + ", " + b).orElse("Invalid request");
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    }

    private static final String REMOTE_PREFIX = "An exception was thrown by the remote message handling component: ";

    private static String rootMessage(Throwable t) {
        Throwable c = t;
        while (c.getCause() != null && c.getCause() != c) {
            c = c.getCause();
        }
        String message = c.getMessage() == null ? t.getMessage() : c.getMessage();
        return message == null ? "Command rejected" : message.replace(REMOTE_PREFIX, "");
    }
}
