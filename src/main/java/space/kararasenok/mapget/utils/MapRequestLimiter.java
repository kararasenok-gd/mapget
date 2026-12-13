package space.kararasenok.mapget.utils;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Limits how often each player can start a map request. */
public final class MapRequestLimiter {
    private final Map<UUID, Long> nextAllowedAt = new HashMap<>();

    /**
     * Attempts to acquire permission for a request.
     *
     * @param playerId player making the request
     * @param cooldownSeconds minimum interval between requests; zero disables the limit
     * @return zero when allowed, otherwise the remaining cooldown in whole seconds (rounded up)
     */
    public synchronized long tryAcquire(UUID playerId, int cooldownSeconds) {
        if (cooldownSeconds <= 0) {
            nextAllowedAt.clear();
            return 0;
        }

        long now = System.nanoTime();
        nextAllowedAt.entrySet().removeIf(entry -> entry.getValue() <= now);

        Long deadline = nextAllowedAt.get(playerId);
        if (deadline != null) {
            long remainingNanos = deadline - now;
            long oneSecondNanos = TimeUnit.SECONDS.toNanos(1);
            return (remainingNanos + oneSecondNanos - 1) / oneSecondNanos;
        }

        nextAllowedAt.put(playerId, now + TimeUnit.SECONDS.toNanos(cooldownSeconds));
        return 0;
    }
}
