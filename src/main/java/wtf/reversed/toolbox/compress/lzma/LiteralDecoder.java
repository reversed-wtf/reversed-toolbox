package wtf.reversed.toolbox.compress.lzma;

public final class LiteralDecoder {
    private static final int LITERAL_CODER_SIZE = 0x300;

    private final short[][] literal;
    private final int lc;
    private final int lpMask;

    public LiteralDecoder(int lc, int lp) {
        this.lc = lc;
        this.lpMask = (1 << lp) - 1;
        this.literal = new short[1 << (lc + lp)][LITERAL_CODER_SIZE];
        RangeDecoder.initProbs(literal);
    }

    byte decode(RangeDecoder rc, int pos, int prevByte, int matchByte) {
        short[] probs = literalProbs(pos, prevByte);

        int symbol;
        if (matchByte < 0) {
            symbol = rc.bitTree(probs, 0x100);
        } else {
            symbol = 1;
            matchByte <<= 1;
            int offset = 0x100;

            do {
                int matchBit = matchByte & offset;
                matchByte <<= 1;
                int i = offset + matchBit + symbol;

                if (rc.bit(probs, i) != 0) {
                    symbol = (symbol << 1) + 1;
                    offset &= matchBit;
                } else {
                    symbol <<= 1;
                    offset &= ~matchBit;
                }
            } while (symbol < 0x100);
        }
        return (byte) symbol;
    }

    private short[] literalProbs(int pos, int prevByte) {
        int low = prevByte >>> (8 - lc);
        int high = (pos & lpMask) << lc;
        return literal[low + high];
    }
}
