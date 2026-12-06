package wtf.reversed.toolbox.compress.lzma;

public final class LengthDecoder {
    private static final int NUM_POS_STATES_MAX = 1 << LZMADecoder.POS_STATE_BITS;
    private static final int LOW_BITS = 3;
    private static final int MID_BITS = 3;
    private static final int HIGH_BITS = 8;
    private static final int MID_OFFSET = 1 << LOW_BITS;
    private static final int HIGH_OFFSET = MID_OFFSET + (1 << MID_BITS);

    private final short[] choice = new short[2];
    private final short[] lowTrees = new short[NUM_POS_STATES_MAX << LOW_BITS];
    private final short[] midTrees = new short[NUM_POS_STATES_MAX << MID_BITS];
    private final short[] highTree = new short[1 << HIGH_BITS];

    public LengthDecoder() {
        RangeDecoder.initBitModels(choice);
        RangeDecoder.initBitModels(lowTrees);
        RangeDecoder.initBitModels(midTrees);
        RangeDecoder.initBitModels(highTree);
    }

    int decode(RangeDecoder rangeDecoder, int posState) {
        if (rangeDecoder.bit(choice, 0) == 0) {
            return rangeDecoder.bitTree(lowTrees, posState << LOW_BITS, 1 << LOW_BITS) - (1 << LOW_BITS);
        }
        if (rangeDecoder.bit(choice, 1) == 0) {
            return MID_OFFSET + rangeDecoder.bitTree(midTrees, posState << MID_BITS, 1 << MID_BITS) - (1 << MID_BITS);
        }
        return HIGH_OFFSET + rangeDecoder.bitTree(highTree, 0, 1 << HIGH_BITS) - (1 << HIGH_BITS);
    }
}
