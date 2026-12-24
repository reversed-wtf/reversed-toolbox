package wtf.reversed.toolbox.collect;

import org.junit.jupiter.api.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.*;

import static org.assertj.core.api.Assertions.*;

// Only what is specific to shorts, IntsTest covers the code that all slices share
class ShortsTest {
    // The 9s on either side must never change
    private final Shorts.Mutable backing = Shorts.Mutable.copyOf(new short[]{9, 1, 2, 3, 9});
    private final Shorts.Mutable shorts = backing.slice(1, 3);

    @Test
    void elementsAreLittleEndian() {
        shorts.set(0, (short) 0x0102).set(2, (short) -2);

        assertThat(shorts.get(0)).isEqualTo((short) 0x0102);
        assertThat(shorts.get(2)).isEqualTo((short) -2);
        assertThat(shorts.slice(0, 1).asBytes().toArray()).containsExactly(2, 1);
        assertThat(backing.toArray()).containsExactly(9, 0x0102, 2, -2, 9);
    }

    @Test
    void getUnsignedDoesNotSignExtend() {
        shorts.set(1, (short) -1);

        assertThat(shorts.getUnsigned(1)).isEqualTo(0xFFFF);
    }

    @Test
    void compareToUsesSignedElements() {
        var one = Shorts.copyOf(new short[]{1});

        assertThat(Shorts.copyOf(new short[]{-1}).compareTo(one)).isNegative();
        assertThat(one.compareTo(Shorts.copyOf(new short[]{256}))).isNegative();
        assertThat(Shorts.copyOf(new short[]{1, 3}).compareTo(Shorts.copyOf(new short[]{1, 2}))).isPositive();
        assertThat(one.compareTo(Shorts.copyOf(new short[]{1, -1}))).isNegative();
        assertThat(one.compareTo(Shorts.copyOf(new short[]{1}))).isZero();
    }

    @Test
    void fillStaysWithinTheSlice() {
        // 0x0101 and 0 repeat a single byte, which takes a faster path
        for (var value : new short[]{0x0102, 0x0101, -1, 0}) {
            shorts.fill(value);
            assertThat(backing.toArray()).containsExactly(9, value, value, value, 9);
        }
    }

    @Test
    void fillFromUsesTheByteOrderOfTheReader() throws IOException {
        var buffer = ByteBuffer.allocate(3 * Short.BYTES);
        buffer.asShortBuffer().put(new short[]{0x0102, 5, -2});
        shorts.fillFrom(BinaryReader.wrap(Bytes.wrap(buffer)).order(ByteOrder.BIG_ENDIAN));
        assertThat(backing.toArray()).containsExactly(9, 0x0102, 5, -2, 9);

        var bytes = Shorts.copyOf(new short[]{4, 0x0102, 6}).asBytes();
        shorts.fillFrom(BinaryReader.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN));
        assertThat(backing.toArray()).containsExactly(9, 4, 0x0102, 6, 9);
    }
}
