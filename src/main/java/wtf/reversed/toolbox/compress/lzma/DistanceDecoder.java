package wtf.reversed.toolbox.compress.lzma;

public final class DistanceDecoder {
    private static final int MATCH_LEN_MIN = 2;

    private static final int DIST_STATES = 4;
    private static final int DIST_SLOT_BITS = 6;
    private static final int DIST_SLOTS = 1 << DIST_SLOT_BITS;

    private static final int DIST_MODEL_START = 4;
    private static final int DIST_MODEL_END = 14;
    private static final int FULL_DISTANCES_BITS = DIST_MODEL_END / 2;
    private static final int FULL_DISTANCES = 1 << FULL_DISTANCES_BITS;

    private static final int ALIGN_BITS = 4;
    private static final int ALIGN_SIZE = 1 << ALIGN_BITS;

    private final short[][] distSlot = new short[DIST_STATES][DIST_SLOTS];
    private final short[] distSpecial = new short[FULL_DISTANCES - DIST_MODEL_END];
    private final short[] distAlign = new short[ALIGN_SIZE];

    public DistanceDecoder() {
        RangeDecoder.initProbs(distSlot);
        RangeDecoder.initProbs(distSpecial);
        RangeDecoder.initProbs(distAlign);
    }

    int decode(RangeDecoder rc, int length) {
        short[] probs = distSlot[getDistState(length)];
        int slot = rc.bitTree(probs, DIST_SLOTS) - DIST_SLOTS;
        if (slot < DIST_MODEL_START) {
            return slot;
        }

        int limit = (slot >>> 1) - 1;
        int rep0 = 2 + (slot & 1);
        if (slot < DIST_MODEL_END) {
            rep0 <<= limit;
            return rep0 + rc.bitTreeReverse(distSpecial, rep0 - slot - 1, limit);
        }
        rep0 = (rep0 << (limit - ALIGN_BITS)) + rc.direct(limit - ALIGN_BITS);
        return (rep0 << ALIGN_BITS) + rc.bitTreeReverse(distAlign, 0, ALIGN_BITS);
    }

    private int getDistState(int len) {
        return len < DIST_STATES + MATCH_LEN_MIN
            ? len - MATCH_LEN_MIN
            : DIST_STATES - 1;
    }
}
