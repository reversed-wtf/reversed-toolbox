package wtf.reversed.toolbox.compress.internal;

import wtf.reversed.toolbox.util.*;

public final class Preconditions {
    private Preconditions() {
    }

    public static void checkSlices(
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
