package hungteen.htlib.common.network;

import hungteen.htlib.HTLib;
import hungteen.htlib.common.registry.HTRegistryManager;
import hungteen.htlib.util.helper.CodecHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * @author PangTeen
 * @program HTLib
 * @data 2023/8/25 16:23
 */
public class SyncDatapackPacket {

    private final String type;
    private final ResourceLocation location;
    private final CompoundTag data;

    public SyncDatapackPacket(ResourceLocation type, ResourceLocation location, CompoundTag data) {
        this.type = type.toString();
        this.location = location;
        this.data = data;
    }

    public SyncDatapackPacket(FriendlyByteBuf buffer) {
        this.type = buffer.readUtf(1024);
        this.location = ResourceLocation.tryParse(buffer.readUtf(1024));
        this.data = buffer.readNbt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(this.type);
        buffer.writeUtf(this.location.toString());
        buffer.writeNbt(this.data);
    }

    public static class Handler {
        public static void onMessage(SyncDatapackPacket message, Supplier<NetworkEvent.Context> ctx) {
            if (!ctx.get().getDirection().getReceptionSide().isClient()) {
                ctx.get().setPacketHandled(true);
                return;
            }
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                ResourceLocation registryName = ResourceLocation.tryParse(message.type);
                if (registryName == null || message.location == null || message.data == null) {
                    HTLib.getLogger().warn("Ignoring invalid SyncDatapackPacket for registry '{}'", message.type);
                    return;
                }
                HTRegistryManager.get(registryName).ifPresent(registry -> {
                    if (!registry.customSync()) {
                        HTLib.getLogger().warn("Ignoring SyncDatapackPacket for non-customSync registry {}", registryName);
                        return;
                    }
                    registry.getSyncCodec().flatMap(codec -> CodecHelper.parse(codec, message.data)
                            .resultOrPartial(msg -> HTLib.getLogger().warn("HTLib sync datapack : " + msg))).ifPresent(value -> {
                        registry.syncRegister(message.location, value);
                    });

                });
            }));
            ctx.get().setPacketHandled(true);
        }
    }
}
