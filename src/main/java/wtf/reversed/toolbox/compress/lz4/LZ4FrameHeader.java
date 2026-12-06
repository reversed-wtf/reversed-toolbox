package wtf.reversed.toolbox.compress.lz4;

import wtf.reversed.toolbox.compress.*;
import wtf.reversed.toolbox.hash.*;
import wtf.reversed.toolbox.internal.*;
import wtf.reversed.toolbox.util.*;

import java.util.*;

public record LZ4FrameHeader(
    Set<LZ4FrameFlag> flags,
    int blockMaximumSize,
    OptionalLong contentSize,
    OptionalInt dictionaryId
) {
    private static final HashFunction HASH = HashFunction.xxHash32(0);

    public static LZ4FrameHeader read(byte[] src, int srcPos, int srcEnd) {
        if (srcPos > srcEnd - 7) {
            throw new DecompressorException("Truncated frame header");
        }
        if (ByteArrays.getIntLE(src, srcPos) != 0x184D2204) {
            throw new DecompressorException("Invalid magic");
        }

        int flg = Byte.toUnsignedInt(src[srcPos + 4]);
        if ((flg & 0xC2) != 0x40) {
            throw new DecompressorException("Invalid FLG byte");
        }
        Set<LZ4FrameFlag> flags = FlagEnum.fromValue(LZ4FrameFlag.class, flg & 0x3D);

        int length = 7
            + (flags.contains(LZ4FrameFlag.CONTENT_SIZE) ? 8 : 0)
            + (flags.contains(LZ4FrameFlag.DICTIONARY_ID) ? 4 : 0);
        if (srcPos > srcEnd - length) {
            throw new DecompressorException("Truncated frame header");
        }

        int expected = (HASH.hash(src, srcPos + 4, length - 5).asInt() >>> 8) & 0xFF;
        if (Byte.toUnsignedInt(src[srcPos + length - 1]) != expected) {
            throw new DecompressorException("Invalid frame header checksum");
        }

        int bd = Byte.toUnsignedInt(src[srcPos + 5]);
        if ((bd & 0x8F) != 0x00) {
            throw new DecompressorException("Invalid BD byte");
        }
        int blockMaximumSize = switch ((bd >>> 4) & 0x07) {
            case 4 -> 64 * 1024;
            case 5 -> 256 * 1024;
            case 6 -> 1024 * 1024;
            case 7 -> 4 * 1024 * 1024;
            default -> throw new DecompressorException("Invalid block maximum size");
        };

        OptionalLong contentSize = flags.contains(LZ4FrameFlag.CONTENT_SIZE)
            ? OptionalLong.of(ByteArrays.getLongLE(src, srcPos + 6))
            : OptionalLong.empty();

        OptionalInt dictionaryId = flags.contains(LZ4FrameFlag.DICTIONARY_ID)
            ? OptionalInt.of(ByteArrays.getIntLE(src, srcPos + (contentSize.isPresent() ? 14 : 6)))
            : OptionalInt.empty();

        return new LZ4FrameHeader(flags, blockMaximumSize, contentSize, dictionaryId);
    }

    public boolean hasBlockChecksum() {
        return flags.contains(LZ4FrameFlag.BLOCK_CHECKSUM);
    }

    public boolean hasContentChecksum() {
        return flags.contains(LZ4FrameFlag.CONTENT_CHECKSUM);
    }

    public int length() {
        return 7 + (contentSize.isPresent() ? 8 : 0) + (dictionaryId.isPresent() ? 4 : 0);
    }
}
