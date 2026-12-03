package tn.fst.achat.product.resilience;

import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import tn.fst.achat.product.exceptions.InvalidStockResponseException;

/** Translates an exception from a stock-service call into a failure type. */
public enum FailureReason {

    CIRCUIT_OPEN("Circuit breaker is OPEN: calls to stock-service are suspended for a while"),
    TIMEOUT("stock-service did not answer within 5 seconds"),
    INVALID_RESPONSE("stock-service returned incorrect or corrupted data"),
    NETWORK("stock-service could not be reached (instance down or network error)"),
    NO_INSTANCE("No instance registered in Eureka under the configured service name (wrong URL or all instances down)"),
    SERVICE_ERROR("stock-service answered with a server error"),
    UNKNOWN("Unexpected error while calling stock-service");

    private final String description;

    FailureReason(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }

    public static FailureReason of(Throwable t) {
        if (t instanceof CallNotPermittedException) {
            return CIRCUIT_OPEN;
        }
        if (t instanceof InvalidStockResponseException) {
            return INVALID_RESPONSE;
        }
        if (hasCause(t, SocketTimeoutException.class)) {
            return TIMEOUT;
        }
        if (hasCause(t, UnknownHostException.class) || hasCause(t, java.net.ConnectException.class)) {
            return NETWORK;
        }
        if (t instanceof FeignException fe) {
            String message = String.valueOf(fe.getMessage());
            if (fe.status() == 503 && message.contains("Load balancer does not contain an instance")) {
                return NO_INSTANCE;
            }
            if (fe.status() >= 500) {
                return SERVICE_ERROR;
            }
            if (fe.status() == -1) {
                return NETWORK;
            }
        }
        return UNKNOWN;
    }

    public static boolean hasCause(Throwable t, Class<? extends Throwable> type) {
        for (Throwable c = t; c != null; c = c.getCause()) {
            if (type.isInstance(c)) {
                return true;
            }
            if (c.getCause() == c) {
                break;
            }
        }
        return false;
    }
}
