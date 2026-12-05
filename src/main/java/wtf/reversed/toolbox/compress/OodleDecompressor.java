package wtf.reversed.toolbox.compress;

import wtf.reversed.toolbox.compress.oodle.*;

import java.lang.foreign.*;
import java.nio.file.*;

final class OodleDecompressor implements Decompressor {
    private final OodleFFM ffm;
    private final ThreadLocal<MemorySegment> decodeBuffer;

    OodleDecompressor(Path path) {
        this.ffm = new OodleFFM(path, Arena.ofAuto());
        // System.out.println("Loaded Oodle version: " + getVersion());

        var memorySizeNeeded = ffm.OodleLZDecoder_MemorySizeNeeded(-1 /* OodleLZ_Compressor_Invalid */, -1);
        this.decodeBuffer = ThreadLocal.withInitial(() -> Arena.ofAuto().allocate(memorySizeNeeded));
    }

    @Override
    public void decompress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    ) {
        DecompressorUtils.validate(src, srcOffset, srcLength, dst, dstOffset, dstLength);

        var srcSegment = MemorySegment.ofArray(src).asSlice(srcOffset, srcLength);
        var dstSegment = MemorySegment.ofArray(dst).asSlice(dstOffset, dstLength);

        var decoderMemory = decodeBuffer.get();
        var result = (int) ffm.OodleLZ_Decompress(
            srcSegment, srcSegment.byteSize(),
            dstSegment, dstSegment.byteSize(),
            1 /* OodleLZ_FuzzSafe_Yes */,
            1 /* OodleLZ_CheckCRC_Yes */,
            0 /* OodleLZ_Verbosity_None */,
            MemorySegment.NULL, 0,
            MemorySegment.NULL, MemorySegment.NULL,
            decoderMemory, decoderMemory.byteSize(),
            3 /* OodleLZ_Decode_ThreadPhaseAll */
        );

        if (result == 0) {
            throw new DecompressorException("Decompression failed");
        }
        if (result != dstLength) {
            throw new DecompressorException("Expected " + dstLength + " bytes, got " + result);
        }
    }

    private String getVersion() {
        var values = new int[7]; // OodleConfigValues: 7x OO_S32
        ffm.Oodle_GetConfigValues(MemorySegment.ofArray(values));

        var version = values[6]; // m_oodle_header_version
        var major = (version >>> 16) & 0xFF;
        var minor = (version >>> +8) & 0xFF;
        return "2." + major + "." + minor;
    }
}
