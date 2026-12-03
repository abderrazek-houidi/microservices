package tn.fst.achat.product.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import feign.FeignException;
import feign.Request;
import feign.RetryableException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import tn.fst.achat.product.clients.StockClient;
import tn.fst.achat.product.clients.StockDto;
import tn.fst.achat.product.exceptions.InvalidStockResponseException;
import tn.fst.achat.product.exceptions.StockNotFoundException;
import tn.fst.achat.product.resilience.FailureReason;
import tn.fst.achat.product.resilience.RetryOnTransientFailure;
import tn.fst.achat.product.resilience.StockLookup;

/** Response validation, fallback and retry decisions for the calls to stock-service. */
class StockIntegrationServiceTest {

    private static final Request REQUEST = Request.create(Request.HttpMethod.GET, "http://stock-service/stocks/1",
            Map.of(), null, StandardCharsets.UTF_8, null);

    private StockClient client;
    private SimpleMeterRegistry meters;
    private StockIntegrationService service;

    @BeforeEach
    void setUp() {
        client = mock(StockClient.class);
        meters = new SimpleMeterRegistry();
        service = new StockIntegrationService(client, meters);
    }

    @Test
    void validStockIsAvailable() {
        StockDto stock = new StockDto(1L, "Main warehouse", 100, 10, false);
        when(client.getStock(1L)).thenReturn(stock);

        StockLookup lookup = service.lookupStock(1L);

        assertThat(lookup.isAvailable()).isTrue();
        assertThat(lookup.stock()).isEqualTo(stock);
    }

    @Test
    void corruptedStockIsRejected() {
        when(client.getStock(1L)).thenReturn(new StockDto(null, "#&!corrupted", -999, -1, false));

        assertThatThrownBy(() -> service.lookupStock(1L))
                .isInstanceOf(InvalidStockResponseException.class)
                .hasMessageContaining("unexpected id");
    }

    @Test
    void negativeQuantityIsRejected() {
        when(client.getStock(1L)).thenReturn(new StockDto(1L, "Main", -5, 10, false));

        assertThatThrownBy(() -> service.lookupStock(1L)).isInstanceOf(InvalidStockResponseException.class);
    }

    @Test
    void notFoundBecomesBusinessException() {
        when(client.getStock(9L)).thenThrow(error(404));

        assertThatThrownBy(() -> service.lookupStock(9L)).isInstanceOf(StockNotFoundException.class);
    }

    @Test
    void fallbackReturnsDegradedAnswerAndCountsIt() {
        StockLookup lookup = service.stockFallback(1L, error(503));

        assertThat(lookup.isAvailable()).isFalse();
        assertThat(lookup.reason()).isEqualTo("SERVICE_ERROR");
        assertThat(meters.counter("achat.stock.fallbacks", "reason", "SERVICE_ERROR").count()).isEqualTo(1.0);
    }

    @Test
    void fallbackLetsNotFoundThrough() {
        StockNotFoundException notFound = new StockNotFoundException(9L);

        assertThatThrownBy(() -> service.stockFallback(9L, notFound)).isSameAs(notFound);
    }

    @Test
    void failureReasonsAreRecognised() {
        CallNotPermittedException open =
                CallNotPermittedException.createCallNotPermittedException(CircuitBreaker.ofDefaults("stockService"));

        assertThat(FailureReason.of(open)).isEqualTo(FailureReason.CIRCUIT_OPEN);
        assertThat(FailureReason.of(timeout())).isEqualTo(FailureReason.TIMEOUT);
        assertThat(FailureReason.of(new InvalidStockResponseException(1L, "x"))).isEqualTo(FailureReason.INVALID_RESPONSE);
        assertThat(FailureReason.of(error(503))).isEqualTo(FailureReason.SERVICE_ERROR);
        assertThat(FailureReason.of(new IllegalStateException())).isEqualTo(FailureReason.UNKNOWN);
    }

    @Test
    void onlyTransientFailuresAreRetried() {
        RetryOnTransientFailure retry = new RetryOnTransientFailure();

        assertThat(retry.test(error(503))).isTrue();
        assertThat(retry.test(new InvalidStockResponseException(1L, "x"))).isTrue();
        assertThat(retry.test(timeout())).isFalse();
        assertThat(retry.test(error(400))).isFalse();
    }

    private static FeignException error(int status) {
        feign.Response response = feign.Response.builder().status(status).reason("error").request(REQUEST)
                .headers(Map.of()).build();
        return FeignException.errorStatus("StockClient#getStock(Long)", response);
    }

    private static RetryableException timeout() {
        return new RetryableException(-1, "Read timed out", Request.HttpMethod.GET,
                new SocketTimeoutException("Read timed out"), (Long) null, REQUEST);
    }
}
