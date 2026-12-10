package hungteen.htlib.common.registry;

import com.mojang.serialization.Codec;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HTCodecRegistrySyncTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void rejectsWrongTypeNullAndDuplicateValueWithoutThrowing() {
        HTCodecRegistry<String> registry = new HTCodecRegistry<>(
            new ResourceLocation("htlib", "test_sync"),
            () -> Codec.STRING,
            () -> Codec.STRING,
            String.class,
            false
        );

        registry.syncRegister(null, "a");
        registry.syncRegister(new ResourceLocation("htlib", "null_val"), null);
        registry.syncRegister(new ResourceLocation("htlib", "wrong_type"), 12345);
        assertTrue(registry.getClientValues().isEmpty());

        ResourceLocation first = new ResourceLocation("htlib", "first");
        ResourceLocation second = new ResourceLocation("htlib", "second");
        registry.syncRegister(first, "shared_value");
        // Different key with equals-identical value would throw in HashBiMap without inverse guard.
        assertDoesNotThrow(() -> registry.syncRegister(second, "shared_value"));
        assertEquals(1, registry.getClientKeys().size());
        assertTrue(registry.getClientOptValue(registry.createKey(first)).isPresent());
        assertTrue(registry.getClientOptValue(registry.createKey(second)).isEmpty());

        // Updating the same key with the same or new value remains allowed.
        assertDoesNotThrow(() -> registry.syncRegister(first, "updated_value"));
        assertEquals("updated_value", registry.getClientOptValue(registry.createKey(first)).orElseThrow());
    }

    @Test
    void ignoresWritesOnNonCustomSyncRegistry() {
        HTCodecRegistry<String> defaultSyncRegistry = new HTCodecRegistry<>(
            new ResourceLocation("htlib", "default_sync"),
            () -> Codec.STRING,
            () -> Codec.STRING,
            null,
            false
        );
        defaultSyncRegistry.syncRegister(new ResourceLocation("htlib", "entry"), "value");
        assertTrue(defaultSyncRegistry.getClientValues().isEmpty());
    }

    @Test
    void enforcesMaxSyncEntriesLimitWhileAllowingUpdates() {
        HTCodecRegistry<String> registry = new HTCodecRegistry<>(
            new ResourceLocation("htlib", "capped_sync"),
            () -> Codec.STRING,
            () -> Codec.STRING,
            String.class,
            false
        );

        for (int i = 0; i < HTCodecRegistry.MAX_SYNC_ENTRIES; i++) {
            registry.syncRegister(new ResourceLocation("htlib", "entry_" + i), "val_" + i);
        }
        assertEquals(HTCodecRegistry.MAX_SYNC_ENTRIES, registry.getClientKeys().size());

        ResourceLocation overflow = new ResourceLocation("htlib", "overflow");
        registry.syncRegister(overflow, "overflow_val");
        assertEquals(HTCodecRegistry.MAX_SYNC_ENTRIES, registry.getClientKeys().size());
        assertTrue(registry.getClientOptValue(registry.createKey(overflow)).isEmpty());

        // Existing entry can still be updated when at capacity.
        ResourceLocation first = new ResourceLocation("htlib", "entry_0");
        registry.syncRegister(first, "val_0_updated");
        assertEquals("val_0_updated", registry.getClientOptValue(registry.createKey(first)).orElseThrow());
    }
}
