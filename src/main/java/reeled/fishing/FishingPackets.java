package reeled.fishing;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import reeled.Reeled;

/** Defines timed clicks, held input, and server views shared by both sides. */
public final class FishingPackets {
    public static final Identifier REEL_STATE = new Identifier(Reeled.MOD_ID, "reel_state");
    public static final Identifier LANDING_CLICK = new Identifier(Reeled.MOD_ID, "landing_click");
    // Version the view channel when its payload changes so older clients don't read an incompatible packet.
    public static final Identifier FIGHT_VIEW = new Identifier(Reeled.MOD_ID, "reel_fight_view_v3");
    public static final int REEL_STATE_BYTES = Integer.BYTES + 1;
    public static final int CLICK_BYTES = 2 * Integer.BYTES + Float.BYTES;
    public static final int REEL_REFRESH_TICKS = 4;
    public static final int METER_MAX = 100;

    private FishingPackets() {}

    /** The phases shown in the HUD. IDs are explicit so the wire format does not depend on enum order. */
    public enum Phase {
        CLOSED(0), STEADY(1), WARNING(2), SURGE(3), LANDING(4);

        private final int id;

        Phase(int id) {
            this.id = id;
        }

        public boolean isStruggle() {
            return this == STEADY || this == WARNING || this == SURGE;
        }

        private static Phase fromId(int id) {
            return switch (id) {
                case 1 -> STEADY;
                case 2 -> WARNING;
                case 3 -> SURGE;
                case 4 -> LANDING;
                default -> CLOSED;
            };
        }
    }

    /** A change or refresh of the player's reel intent for one bobber. */
    public record ReelState(int bobberId, boolean held) {
        public PacketByteBuf encode() {
            PacketByteBuf buffer = PacketByteBufs.create();
            buffer.writeInt(bobberId).writeBoolean(held);
            return buffer;
        }

        public static ReelState decode(PacketByteBuf buffer) {
            return new ReelState(buffer.readInt(), buffer.readBoolean());
        }
    }

    /** A fresh click against the marker the player saw during a specific landing attempt. */
    public record Click(int bobberId, int landingStartTick, float shownTick) {
        public PacketByteBuf encode() {
            PacketByteBuf buffer = PacketByteBufs.create();
            buffer.writeInt(bobberId).writeInt(landingStartTick).writeFloat(shownTick);
            return buffer;
        }

        public static Click decode(PacketByteBuf buffer) {
            return new Click(buffer.readInt(), buffer.readInt(), buffer.readFloat());
        }
    }

    /** Snapshot of the meters and clock. The landing starts its sweep at phaseStartTick. */
    public record View(int bobberId, Phase phase, int elapsedTicks, int phaseStartTick,
                       int stamina, int tension, int targetStart, float pullStrength, boolean unsteady) {
        public static View closed(int bobberId) {
            return new View(bobberId, Phase.CLOSED, 0, 0, 0, 0, 0, 0.0f, false);
        }

        public PacketByteBuf encode() {
            PacketByteBuf buffer = PacketByteBufs.create();
            buffer.writeInt(bobberId).writeByte(phase.id);
            buffer.writeVarInt(elapsedTicks).writeVarInt(phaseStartTick);
            buffer.writeByte(stamina).writeByte(tension).writeByte(targetStart);
            buffer.writeFloat(pullStrength).writeBoolean(unsteady);
            return buffer;
        }

        public static View decode(PacketByteBuf buffer) {
            return new View(buffer.readInt(), Phase.fromId(buffer.readUnsignedByte()),
                    buffer.readVarInt(), buffer.readVarInt(), buffer.readUnsignedByte(),
                    buffer.readUnsignedByte(), buffer.readUnsignedByte(), buffer.readFloat(),
                    buffer.readBoolean());
        }
    }
}
