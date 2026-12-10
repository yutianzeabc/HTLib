package hungteen.htlib.common.network;

import hungteen.htlib.HTLib;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Supplier;

/**
 * @program: HTLib
 * @author: HungTeen
 * @create: 2022-09-29 22:28
 **/
public class PlaySoundPacket {

    private String type;

    public PlaySoundPacket(String type) {
        this.type = type;
    }

    public PlaySoundPacket(FriendlyByteBuf buffer) {
        this.type = buffer.readUtf(1024);
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(type);
    }

    public static class Handler {
        public static void onMessage(PlaySoundPacket message, Supplier<NetworkEvent.Context> ctx) {
            if (!ctx.get().getDirection().getReceptionSide().isClient()) {
                ctx.get().setPacketHandled(true);
                return;
            }
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                ResourceLocation soundLoc = ResourceLocation.tryParse(message.type);
                if (soundLoc == null) {
                    return;
                }
                SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(soundLoc);
                if (sound != null && HTLib.PROXY.getPlayer() != null) {
                    HTLib.PROXY.getPlayer().playSound(sound, 1F, 1F);
                }
            }));
            ctx.get().setPacketHandled(true);
        }
    }

}
