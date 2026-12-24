package wtf.reversed.toolbox.collect;

import org.junit.jupiter.api.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

// Only what is specific to floats, IntsTest covers the code that all slices share
class FloatsTest {
    // The 9s on either side must never change
    private final Floats.Mutable backing = Floats.Mutable.copyOf(new float[]{9, 1, 2, 3, 9});
    private final Floats.Mutable floats = backing.slice(1, 3);

    @Test
    void elementsAreLittleEndian() {
        floats.set(0, 1.1f).set(2, -2.5f);

        assertThat(floats.get(0)).isEqualTo(1.1f);
        assertThat(floats.get(2)).isEqualTo(-2.5f);
        assertThat(floats.slice(0, 1).asBytes().toArray()).containsExactly(0xCD, 0xCC, 0x8C, 0x3F);
        assertThat(backing.toArray()).containsExactly(9, 1.1f, 2, -2.5f, 9);
    }

    @Test
    void streamKeepsTheValues() {
        floats.set(1, -2.5f);

        assertThat(floats.stream().toArray()).containsExactly(1, -2.5, 3);
    }

    @Test
    void searchComparesBits() {
        floats.set(1, -0.0f).set(2, Float.NaN);

        assertThat(floats.indexOf(0.0f)).isEqualTo(-1);
        assertThat(floats.indexOf(-0.0f)).isEqualTo(1);
        assertThat(floats.lastIndexOf(-0.0f)).isEqualTo(1);
        assertThat(floats.lastIndexOf(0.0f)).isEqualTo(-1);
        assertThat(floats.contains(Float.NaN)).isTrue();
        assertThat(floats.contains(9)).isFalse();
    }

    @Test
    void compareToSortsLikeAnArray() {
        var arrays = new float[][]{
            {}, {-2}, {-1}, {-0.0f}, {0}, {1}, {1, 2}, {1.5f}, {256}, {Float.POSITIVE_INFINITY},
            {Float.NaN}, {Float.NaN, 1}
        };

        for (var a : arrays) {
            for (var b : arrays) {
                assertThat(Integer.signum(Floats.copyOf(a).compareTo(Floats.copyOf(b))))
                    .as("%s, %s", Arrays.toString(a), Arrays.toString(b))
                    .isEqualTo(Integer.signum(Arrays.compare(a, b)));
            }
        }
    }

    @Test
    void compareToIsConsistentWithEquals() {
        // Float.compare treats both NaNs as equal, but equals compares the raw bits
        var nan = Floats.copyOf(new float[]{Float.NaN, 1});
        var otherNaN = Floats.copyOf(new float[]{Float.intBitsToFloat(0xFFC00001), 1});

        assertThat(nan).isNotEqualTo(otherNaN);
        assertThat(nan.compareTo(otherNaN)).isPositive();
        assertThat(otherNaN.compareTo(nan)).isNegative();
    }

    @Test
    void fillStaysWithinTheSlice() {
        // 0 takes a faster path, which -0.0 must not
        for (var value : new float[]{1.1f, 0, -0.0f}) {
            floats.fill(value);
            assertThat(backing.toArray()).containsExactly(9, value, value, value, 9);
        }
    }

    @Test
    void fillFromUsesTheByteOrderOfTheReader() throws IOException {
        var buffer = ByteBuffer.allocate(3 * Float.BYTES);
        buffer.asFloatBuffer().put(new float[]{1.1f, 5, -2.5f});
        floats.fillFrom(BinaryReader.wrap(Bytes.wrap(buffer)).order(ByteOrder.BIG_ENDIAN));
        assertThat(backing.toArray()).containsExactly(9, 1.1f, 5, -2.5f, 9);

        var bytes = Floats.copyOf(new float[]{4, 1.1f, 6}).asBytes();
        floats.fillFrom(BinaryReader.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN));
        assertThat(backing.toArray()).containsExactly(9, 4, 1.1f, 6, 9);
    }
}
