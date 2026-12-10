package hungteen.htlib.common.network;

import hungteen.htlib.client.gui.widget.codec.RegistryEntriesCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 服务端 → 客户端：返回某个注册表的全部条目（排序后的资源定位字符串）。
 *
 * @author PangTeen
 * @program HTLib
 * @create 2026/9/6 21:30
 **/
public class RegistryEntriesResponsePacket {

    private final String registryName;
    private final List<String> entries;

    public RegistryEntriesResponsePacket(String registryName, List<String> entries) {
        this.registryName = registryName;
        this.entries = entries;
    }

    public RegistryEntriesResponsePacket(FriendlyByteBuf buffer) {
        this.registryName = buffer.readUtf(EditorPacketLimits.MAX_ID_LENGTH);
        int size = buffer.readVarInt();
        if (size < 0 || size > EditorPacketLimits.MAX_REGISTRY_ENTRIES) {
            throw new IllegalArgumentException("Registry entry count exceeds limit: " + size);
        }
        this.entries = new ArrayList<>(Math.min(size, EditorPacketLimits.INITIAL_COLLECTION_CAPACITY));
        for (int i = 0; i < size; i++) {
            this.entries.add(buffer.readUtf(EditorPacketLimits.MAX_ID_LENGTH));
        }
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(registryName, EditorPacketLimits.MAX_ID_LENGTH);
        buffer.writeVarInt(entries.size());
        for (String entry : entries) {
            buffer.writeUtf(entry);
        }
    }

    public static void onMessage(RegistryEntriesResponsePacket message, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> RegistryEntriesCache.acceptResponse(message.registryName, message.entries)));
        ctx.get().setPacketHandled(true);
    }
}
