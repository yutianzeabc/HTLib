package hungteen.htlib.client.gui.widget.codec;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RegistryEntriesCacheTest {
    @AfterEach
    void clear() {
        RegistryEntriesCache.clear();
    }

    @Test
    void ignoresUnsolicitedResponsesAndNotifiesRequestedWaiters() {
        assertFalse(RegistryEntriesCache.acceptResponse("demo:unsolicited", List.of("demo:a")));
        assertTrue(RegistryEntriesCache.entries("demo:unsolicited").isEmpty());

        List<String> requests = new ArrayList<>();
        List<List<String>> replies = new ArrayList<>();
        RegistryEntriesCache.acquire("demo:requested", replies::add, requests::add);
        RegistryEntriesCache.acquire("demo:requested", replies::add, requests::add);
        assertEquals(List.of("demo:requested"), requests);

        assertTrue(RegistryEntriesCache.acceptResponse("demo:requested", List.of("demo:one", "demo:two")));
        assertEquals(2, replies.size());
        assertEquals(List.of("demo:one", "demo:two"), RegistryEntriesCache.entries("demo:requested"));

        // Duplicate response without re-acquiring is ignored.
        assertFalse(RegistryEntriesCache.acceptResponse("demo:requested", List.of("demo:tampered")));
        assertEquals(List.of("demo:one", "demo:two"), RegistryEntriesCache.entries("demo:requested"));
    }

    @Test
    void evictsOldestEntriesBeyondCapacity() {
        for (int i = 0; i < RegistryEntriesCache.MAX_CACHED_REGISTRIES + 16; i++) {
            RegistryEntriesCache.update("demo:reg_" + i, List.of("demo:val_" + i));
        }
        assertTrue(RegistryEntriesCache.entries("demo:reg_0").isEmpty());
        assertEquals(
            List.of("demo:val_" + (RegistryEntriesCache.MAX_CACHED_REGISTRIES + 15)),
            RegistryEntriesCache.entries("demo:reg_" + (RegistryEntriesCache.MAX_CACHED_REGISTRIES + 15))
        );
    }
}
