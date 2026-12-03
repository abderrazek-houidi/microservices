package tn.fst.achat.reglement.resilience;

import java.net.SocketTimeoutException;
import java.util.function.Predicate;

import feign.FeignException;

/** Timeouts and client errors (4xx) are not worth retrying; other failures are. */
public class RetryOnTransientFailure implements Predicate<Throwable> {

    @Override
    public boolean test(Throwable t) {
        for (Throwable c = t; c != null; c = c.getCause()) {
            if (c instanceof SocketTimeoutException) {
                return false;
            }
        }
        return !(t instanceof FeignException.FeignClientException);
    }
}
