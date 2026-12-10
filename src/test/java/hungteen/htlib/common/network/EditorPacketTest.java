package hungteen.htlib.common.network;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EditorPacketTest {
    @Test
    void saveWithMaximumUtf8StringsFitsServerboundPayloadAndRoundTrips() {
        UUID request = UUID.randomUUID();
        String registry = "中".repeat(EditorPacketLimits.MAX_ID_LENGTH);
        String pack = "包".repeat(EditorPacketLimits.MAX_ID_LENGTH);
        String resource = "条".repeat(EditorPacketLimits.MAX_ID_LENGTH);
        String json = "\"" + "中".repeat((EditorPacketLimits.MAX_JSON_BYTES - 2) / 3) + "\"";
        assertTrue(EditorPacketLimits.fitsJson(json));
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeVarInt(4);
            new SaveDataPacket(request, registry, pack, resource, json).encode(buffer);
            assertTrue(buffer.readableBytes() <= 32767);
            assertEquals(4, buffer.readVarInt());
            SaveDataPacket decoded = new SaveDataPacket(buffer);
            assertEquals(0, buffer.readableBytes());
            buffer.clear();
            decoded.encode(buffer);
            assertEquals(request, buffer.readUUID());
            assertEquals(registry, buffer.readUtf(EditorPacketLimits.MAX_ID_LENGTH));
            assertEquals(pack, buffer.readUtf(EditorPacketLimits.MAX_ID_LENGTH));
            assertEquals(resource, buffer.readUtf(EditorPacketLimits.MAX_ID_LENGTH));
            assertEquals(json, buffer.readUtf(EditorPacketLimits.MAX_JSON_LENGTH));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    @Test
    void validateUsesSameUtf8BudgetAndPreservesItsRequestId() {
        UUID request = UUID.randomUUID();
        String json = "\"" + "中".repeat(9999) + "\"";
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            new ValidateDataPacket(request, "minecraft:damage_type", json).encode(buffer);
            assertTrue(buffer.readableBytes() < 32767);
            ValidateDataPacket decoded = new ValidateDataPacket(buffer);
            assertEquals(0, buffer.readableBytes());
            buffer.clear();
            decoded.encode(buffer);
            assertEquals(request, buffer.readUUID());
            assertEquals("minecraft:damage_type", buffer.readUtf(EditorPacketLimits.MAX_ID_LENGTH));
            assertEquals(json, buffer.readUtf(EditorPacketLimits.MAX_JSON_LENGTH));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
        assertFalse(EditorPacketLimits.fitsJson("中".repeat(10001)));
        assertFalse(EditorPacketLimits.fitsJson("a".repeat(30001)));
    }

    @Test
    void openCodecPacketRoundTripsAndRejectsUnboundedCounts() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf oversized = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf negative = new FriendlyByteBuf(Unpooled.buffer());
        try {
            new OpenCodecPacket(
                List.of(new ResourceLocation("minecraft", "damage_type"), new ResourceLocation("htlib", "raid")),
                "htlib:raid",
                OpenCodecPacket.Mode.EDITOR
            ).encode(buffer);
            OpenCodecPacket decoded = new OpenCodecPacket(buffer);
            assertEquals(0, buffer.readableBytes());

            FriendlyByteBuf reencoded = new FriendlyByteBuf(Unpooled.buffer());
            try {
                decoded.encode(reencoded);
                assertEquals(2, reencoded.readVarInt());
                assertEquals(new ResourceLocation("minecraft", "damage_type"), reencoded.readResourceLocation());
                assertEquals(new ResourceLocation("htlib", "raid"), reencoded.readResourceLocation());
                assertEquals("htlib:raid", reencoded.readUtf(EditorPacketLimits.MAX_ID_LENGTH));
                assertTrue(reencoded.readBoolean());
                assertEquals(0, reencoded.readableBytes());
            } finally {
                reencoded.release();
            }

            oversized.writeVarInt(Integer.MAX_VALUE);
            assertThrows(IllegalArgumentException.class, () -> new OpenCodecPacket(oversized));

            negative.writeVarInt(-1);
            assertThrows(IllegalArgumentException.class, () -> new OpenCodecPacket(negative));
        } finally {
            negative.release();
            oversized.release();
            buffer.release();
        }
    }

    @Test
    void registryEntriesResponsePacketRoundTripsAndRejectsUnboundedCounts() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf oversized = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf negative = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf truncated = new FriendlyByteBuf(Unpooled.buffer());
        try {
            new RegistryEntriesResponsePacket("minecraft:damage_type", List.of("minecraft:in_fire", "minecraft:fall")).encode(buffer);
            RegistryEntriesResponsePacket decoded = new RegistryEntriesResponsePacket(buffer);
            assertEquals(0, buffer.readableBytes());

            FriendlyByteBuf reencoded = new FriendlyByteBuf(Unpooled.buffer());
            try {
                decoded.encode(reencoded);
                assertEquals("minecraft:damage_type", reencoded.readUtf(EditorPacketLimits.MAX_ID_LENGTH));
                assertEquals(2, reencoded.readVarInt());
                assertEquals("minecraft:in_fire", reencoded.readUtf(EditorPacketLimits.MAX_ID_LENGTH));
                assertEquals("minecraft:fall", reencoded.readUtf(EditorPacketLimits.MAX_ID_LENGTH));
                assertEquals(0, reencoded.readableBytes());
            } finally {
                reencoded.release();
            }

            oversized.writeUtf("minecraft:damage_type", EditorPacketLimits.MAX_ID_LENGTH);
            oversized.writeVarInt(Integer.MAX_VALUE);
            assertThrows(IllegalArgumentException.class, () -> new RegistryEntriesResponsePacket(oversized));

            negative.writeUtf("minecraft:damage_type", EditorPacketLimits.MAX_ID_LENGTH);
            negative.writeVarInt(-1);
            assertThrows(IllegalArgumentException.class, () -> new RegistryEntriesResponsePacket(negative));

            // Within limit but truncated buffer should fail fast without giant allocation.
            truncated.writeUtf("minecraft:damage_type", EditorPacketLimits.MAX_ID_LENGTH);
            truncated.writeVarInt(50000);
            assertThrows(IndexOutOfBoundsException.class, () -> new RegistryEntriesResponsePacket(truncated));
        } finally {
            truncated.release();
            negative.release();
            oversized.release();
            buffer.release();
        }
    }
}
