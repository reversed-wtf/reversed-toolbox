package wtf.reversed.toolbox.compress.lzma;

public final class LengthDecoder {
    private static final int MATCH_LEN_MIN = 2;
    private static final int POS_STATES_MAX = 1 << 4;

    private static final int LEN_LOW_BITS = 3;
    private static final int LEN_LOW_SYMBOLS = 1 << LEN_LOW_BITS;
    private static final int LEN_MID_BITS = 3;
    private static final int LEN_MID_SYMBOLS = 1 << LEN_MID_BITS;
    private static final int LEN_HIGH_BITS = 8;
    private static final int LEN_HIGH_SYMBOLS = 1 << LEN_HIGH_BITS;

    private final short[] choice = new short[2];
    private final short[][] low = new short[POS_STATES_MAX][LEN_LOW_SYMBOLS];
    private final short[][] mid = new short[POS_STATES_MAX][LEN_MID_SYMBOLS];
    private final short[] high = new short[LEN_HIGH_SYMBOLS];

    public LengthDecoder() {
        init();
    }

    private void init() {
        RangeDecoder.initProbs(choice);
        RangeDecoder.initProbs(low);
        RangeDecoder.initProbs(mid);
        RangeDecoder.initProbs(high);
    }

    int decode(RangeDecoder rc, int posState) {
        short[] probs;
        int limit;
        int length;

        if (rc.bit(choice, 0) == 0) {
            probs = low[posState];
            limit = LEN_LOW_SYMBOLS;
            length = MATCH_LEN_MIN;
        } else if (rc.bit(choice, 1) == 0) {
            probs = mid[posState];
            limit = LEN_MID_SYMBOLS;
            length = MATCH_LEN_MIN + LEN_LOW_SYMBOLS;
        } else {
            probs = high;
            limit = LEN_HIGH_SYMBOLS;
            length = MATCH_LEN_MIN + LEN_LOW_SYMBOLS + LEN_MID_SYMBOLS;
        }

        return length + rc.bitTree(probs, limit) - limit;
    }
}
