package tn.fst.achat.stock.chaos;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

/** Applies the simulated failure to the business API (/stocks/**) only. */
@Component
@Slf4j
public class ChaosFilter extends OncePerRequestFilter {

    private static final String CORRUPTED_STOCK =
            "{\"idStock\":null,\"libelleStock\":\"#&!corrupted\",\"qte\":-999,\"qteMin\":-1}";

    private final ChaosState chaos;

    public ChaosFilter(ChaosState chaos) {
        this.chaos = chaos;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/stocks");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        switch (chaos.getMode()) {
            case DOWN -> {
                log.warn("[chaos] DOWN: answering 503 to {}", request.getRequestURI());
                response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write("{\"error\":\"stock-service unavailable (simulated)\"}");
            }
            case SLOW -> {
                log.warn("[chaos] SLOW: delaying {} by {} ms", request.getRequestURI(), chaos.getDelayMs());
                sleep(chaos.getDelayMs());
                chain.doFilter(request, response);
            }
            case CORRUPT -> {
                log.warn("[chaos] CORRUPT: returning invalid data to {}", request.getRequestURI());
                response.setStatus(HttpStatus.OK.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write(CORRUPTED_STOCK);
            }
            default -> chain.doFilter(request, response);
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
