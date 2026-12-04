package wtf.reversed.toolbox.compress;

import wtf.reversed.toolbox.util.*;

final class DecompressorUtils {
    private DecompressorUtils() {
    }

    static void validate(
        byte[] src, int srcOffset, int srcLength,
        byte[] dst, int dstOffset, int dstLength
    ) {
        Check.fromIndexSize(srcOffset, srcLength, src.length);
        Check.fromIndexSize(dstOffset, dstLength, dst.length);
        Check.argument(
            src != dst || srcOffset >= dstOffset + dstLength || dstOffset >= srcOffset + srcLength,
            () -> "src [" + srcOffset + ", +" + srcLength + ") and dst [" + dstOffset + ", +" + dstLength + ") overlap"
        );
    }
}
