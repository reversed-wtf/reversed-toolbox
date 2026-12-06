package wtf.reversed.toolbox.compress.lzma;

import wtf.reversed.toolbox.compress.*;
import wtf.reversed.toolbox.compress.internal.*;
import wtf.reversed.toolbox.util.*;

public record LZMAProperties(
    int lc,
    int lp,
    int pb,
    int dictionarySize
) {
    public static final int BYTES = 5;
    private static final int LZMA_DIC_MIN = 1 << 12;

    public LZMAProperties {
        Check.between(lc, 0, 8, "lc");
        Check.between(lp, 0, 4, "lp");
        Check.between(pb, 0, 4, "pb");
        Check.nonNegative(dictionarySize, "dictionarySize");
        dictionarySize = Math.max(dictionarySize, LZMA_DIC_MIN);
    }

    public static LZMAProperties read(byte[] src, int srcPos, int srcEnd) {
        int props = LZUtils.getUnsigned(src, srcPos, srcEnd);
        if (props >= 9 * 5 * 5) {
            throw new DecompressorException("Invalid LZMA properties: " + props);
        }

        int dictionarySize = LZUtils.getIntLE(src, srcPos + 1, srcEnd);
        if (dictionarySize < 0) {
            throw new DecompressorException("Dictionary size too large: " + Integer.toUnsignedString(dictionarySize));
        }

        int lc = props % 9;
        props /= 9;
        int lp = props % 5;
        int pb = props / 5;
        return new LZMAProperties(lc, lp, pb, dictionarySize);
    }
}
