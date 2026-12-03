package tn.fst.achat.stock.chaos;

import org.springframework.stereotype.Component;

/** Current simulated failure of this instance. */
@Component
public class ChaosState {

    private volatile ChaosMode mode = ChaosMode.NONE;
    private volatile long delayMs = 6000;

    public ChaosMode getMode() {
        return mode;
    }

    public long getDelayMs() {
        return delayMs;
    }

    public void set(ChaosMode mode, long delayMs) {
        this.mode = mode;
        this.delayMs = delayMs;
    }

    public void reset() {
        set(ChaosMode.NONE, 6000);
    }
}
