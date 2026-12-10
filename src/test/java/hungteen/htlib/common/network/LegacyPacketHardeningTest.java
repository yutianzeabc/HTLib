package hungteen.htlib.common.network;

import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LegacyPacketHardeningTest {

    @Test
    void dummyEntityPacketIgnoresInvalidOperationIndexAndMalformedEntityType() {
        FriendlyByteBuf negativeOp = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf overflowOp = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf badCreate = new FriendlyByteBuf(Unpooled.buffer());
        try {
            negativeOp.writeInt(-1);
            assertDoesNotThrow(() -> new DummyEntityPacket(negativeOp));

            overflowOp.writeInt(999);
            assertDoesNotThrow(() -> new DummyEntityPacket(overflowOp));

            badCreate.writeInt(DummyEntityPacket.Operation.CREATE.ordinal());
            badCreate.writeInt(42);
            badCreate.writeUtf("INVALID!");
            badCreate.writeNbt(new CompoundTag());
            assertDoesNotThrow(() -> new DummyEntityPacket(badCreate));
        } finally {
            negativeOp.release();
            overflowOp.release();
            badCreate.release();
        }
    }

    @Test
    void dummyEntityPacketValidRoundTripPreservesFields() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf reencoded = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeInt(DummyEntityPacket.Operation.CREATE.ordinal());
            buffer.writeInt(7);
            buffer.writeUtf("htlib:test_dummy");
            CompoundTag nbt = new CompoundTag();
            nbt.putInt("Tick", 12);
            buffer.writeNbt(nbt);

            DummyEntityPacket decoded = new DummyEntityPacket(buffer);
            assertEquals(0, buffer.readableBytes());
            decoded.encode(reencoded);
            assertEquals(DummyEntityPacket.Operation.CREATE.ordinal(), reencoded.readInt());
            assertEquals(7, reencoded.readInt());
            assertEquals("htlib:test_dummy", reencoded.readUtf(1024));
            assertEquals(12, reencoded.readNbt().getInt("Tick"));
            assertEquals(0, reencoded.readableBytes());

            // CLEAR round-trip
            FriendlyByteBuf clearBuf = new FriendlyByteBuf(Unpooled.buffer());
            try {
                new DummyEntityPacket().encode(clearBuf);
                DummyEntityPacket clearDecoded = new DummyEntityPacket(clearBuf);
                assertEquals(0, clearBuf.readableBytes());
                FriendlyByteBuf clearOut = new FriendlyByteBuf(Unpooled.buffer());
                try {
                    clearDecoded.encode(clearOut);
                    assertEquals(DummyEntityPacket.Operation.CLEAR.ordinal(), clearOut.readInt());
                    assertEquals(0, clearOut.readableBytes());
                } finally {
                    clearOut.release();
                }
            } finally {
                clearBuf.release();
            }
        } finally {
            reencoded.release();
            buffer.release();
        }
    }

    @Test
    void syncDatapackPacketIgnoresInvalidLocationAndRoundTripsValidPacket() {
        FriendlyByteBuf bad = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf valid = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf reencoded = new FriendlyByteBuf(Unpooled.buffer());
        try {
            bad.writeUtf("htlib:custom");
            bad.writeUtf("INVALID!");
            bad.writeNbt(new CompoundTag());
            assertDoesNotThrow(() -> new SyncDatapackPacket(bad));

            CompoundTag data = new CompoundTag();
            data.putString("name", "demo");
            new SyncDatapackPacket(new ResourceLocation("htlib", "custom"), new ResourceLocation("htlib", "entry"), data).encode(valid);
            SyncDatapackPacket decoded = new SyncDatapackPacket(valid);
            assertEquals(0, valid.readableBytes());
            decoded.encode(reencoded);
            assertEquals("htlib:custom", reencoded.readUtf(1024));
            assertEquals("htlib:entry", reencoded.readUtf(1024));
            assertEquals("demo", reencoded.readNbt().getString("name"));
            assertEquals(0, reencoded.readableBytes());
        } finally {
            reencoded.release();
            valid.release();
            bad.release();
        }
    }

    @Test
    void playSoundPacketRoundTripsValidSoundId() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf reencoded = new FriendlyByteBuf(Unpooled.buffer());
        try {
            new PlaySoundPacket("minecraft:entity.experience_orb.pickup").encode(buffer);
            PlaySoundPacket decoded = new PlaySoundPacket(buffer);
            assertEquals(0, buffer.readableBytes());
            decoded.encode(reencoded);
            assertEquals("minecraft:entity.experience_orb.pickup", reencoded.readUtf(1024));
            assertEquals(0, reencoded.readableBytes());
        } finally {
            reencoded.release();
            buffer.release();
        }
    }
}
