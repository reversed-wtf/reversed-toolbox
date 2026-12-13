package wtf.reversed.toolbox.compress;

import wtf.reversed.toolbox.compress.internal.*;
import wtf.reversed.toolbox.util.*;

import java.util.zip.*;

final class DeflateCompressor implements Compressor {
    private final int level;
    private final boolean nowrap;

    DeflateCompressor(int level, boolean nowrap) {
        this.level = Check.between(level, -1, 9, "level");
        this.nowrap = nowrap;
    }

    @Override
    public int compress(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    ) {
        Preconditions.checkSlices(src, srcOffset, srcLength, dst, dstOffset, dstLength);

        int dstPos = dstOffset;
        int dstEnd = dstOffset + dstLength;
        try (Deflater deflater = new Deflater(level, nowrap)) {
            deflater.setInput(src, srcOffset, srcLength);
            deflater.finish();

            while (!deflater.finished()) {
                int deflated = deflater.deflate(dst, dstPos, dstEnd - dstPos);
                if (deflated == 0) {
                    throw new CompressorException(
                        "Destination too small: " + dstLength + " bytes, need up to " + maxCompressedLength(srcLength));
                }
                dstPos += deflated;
            }
        }
        return dstPos - dstOffset;
    }

    @Override
    public int maxCompressedLength(int length) {
        /*
         * Incompressible input becomes stored blocks (zlib as bundled with the JDK, memLevel 8):
         * - At most 16383 bytes per block, at most 5 bytes of header each (not RFC 1951's 32K).
         * - One extra block for the partial or empty final block.
         * - zlib's deflateBound() constant of 7, which also covers the spare byte raw output needs.
         * - zlib wrapper: 2-byte header, 4-byte Adler-32.
         */
        //                    | orig    | per block                 |  fix  | wrap          |
        return Math.toIntExact(length + (5L * ((length / 16383) + 1)) + 7 + (nowrap ? 0 : 6));
    }
}
