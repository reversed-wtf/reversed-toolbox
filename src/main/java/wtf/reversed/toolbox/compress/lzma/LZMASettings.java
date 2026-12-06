package wtf.reversed.toolbox.compress.lzma;

import wtf.reversed.toolbox.util.*;

public record LZMASettings(
    int lc,
    int lp,
    int pb,
    int dictionarySize
) {
    private static final int LZMA_DIC_MIN = 1 << 12;

    public LZMASettings {
        Check.between(lc, 0, 8, "lc");
        Check.between(lp, 0, 4, "lp");
        Check.between(pb, 0, 4, "pb");
        Check.nonNegative(dictionarySize, "dictionarySize");
        dictionarySize = Math.max(dictionarySize, LZMA_DIC_MIN);
    }

    static LZMASettings of(int props, int dictionarySize) {
        Check.between(props, 0, 9 * 5 * 5 - 1, "props");
        int lc = props % 9;
        props /= 9;
        int lp = props % 5;
        int pb = props / 5;

        return new LZMASettings(lc, lp, pb, dictionarySize);
    }

    int pbMask() {
        return (1 << pb) - 1;
    }
}
