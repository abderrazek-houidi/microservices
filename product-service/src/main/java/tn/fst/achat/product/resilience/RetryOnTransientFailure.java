package tn.fst.achat.product.resilience;

import java.net.SocketTimeoutException;
import java.util.function.Predicate;

import feign.FeignException;

/**
 * Decides which failures are worth retrying (referenced from product-service.yml).
 * <ul>
 *   <li>Timeouts are NOT retried: the service is already slow, retrying makes it worse.</li>
 *   <li>Client errors (4xx) are NOT retried: the same request would fail again.</li>
 *   <li>Everything else (503, connection refused, corrupted data...) is retried.</li>
 * </ul>
 */
public class RetryOnTransientFailure implements Predicate<Throwable> {

    @Override
    public boolean test(Throwable t) {
        if (FailureReason.hasCause(t, SocketTimeoutException.class)) {
            return false;
        }
        return !(t instanceof FeignException.FeignClientException);
    }
}
