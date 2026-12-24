package wtf.reversed.toolbox.collect;

import org.junit.jupiter.api.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.*;

import static org.assertj.core.api.Assertions.*;

// Only what is specific to longs, IntsTest covers the code that all slices share
class LongsTest {
    // The 9s on either side must never change
    private final Longs.Mutable backing = Longs.Mutable.copyOf(new long[]{9, 1, 2, 3, 9});
    private final Longs.Mutable longs = backing.slice(1, 3);

    @Test
    void elementsAreLittleEndian() {
        longs.set(0, 0x0102030405060708L).set(2, -2);

        assertThat(longs.get(0)).isEqualTo(0x0102030405060708L);
        assertThat(longs.get(2)).isEqualTo(-2);
        assertThat(longs.slice(0, 1).asBytes().toArray()).containsExactly(8, 7, 6, 5, 4, 3, 2, 1);
        assertThat(backing.toArray()).containsExactly(9, 0x0102030405060708L, 2, -2, 9);
    }

    @Test
    void streamKeepsTheValues() {
        longs.set(1, -2);

        assertThat(longs.stream().toArray()).containsExactly(1, -2, 3);
    }

    @Test
    void compareToUsesSignedElements() {
        var one = Longs.copyOf(new long[]{1});

        assertThat(Longs.copyOf(new long[]{-1}).compareTo(one)).isNegative();
        assertThat(one.compareTo(Longs.copyOf(new long[]{1L << 32}))).isNegative();
        assertThat(Longs.copyOf(new long[]{1, 3}).compareTo(Longs.copyOf(new long[]{1, 2}))).isPositive();
        assertThat(one.compareTo(Longs.copyOf(new long[]{1, -1}))).isNegative();
        assertThat(one.compareTo(Longs.copyOf(new long[]{1}))).isZero();
    }

    @Test
    void fillStaysWithinTheSlice() {
        // 0x0101010101010101, -1 and 0 repeat a single byte, which takes a faster path. 0x01010101 only looks like it
        for (var value : new long[]{0x0102030405060708L, 0x0101010101010101L, 0x01010101, -1, 0}) {
            longs.fill(value);
            assertThat(backing.toArray()).containsExactly(9, value, value, value, 9);
        }
    }

    @Test
    void fillFromUsesTheByteOrderOfTheReader() throws IOException {
        var buffer = ByteBuffer.allocate(3 * Long.BYTES);
        buffer.asLongBuffer().put(new long[]{0x0102030405060708L, 5, -2});
        longs.fillFrom(BinaryReader.wrap(Bytes.wrap(buffer)).order(ByteOrder.BIG_ENDIAN));
        assertThat(backing.toArray()).containsExactly(9, 0x0102030405060708L, 5, -2, 9);

        var bytes = Longs.copyOf(new long[]{4, 0x0102030405060708L, 6}).asBytes();
        longs.fillFrom(BinaryReader.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN));
        assertThat(backing.toArray()).containsExactly(9, 4, 0x0102030405060708L, 6, 9);
    }
}
