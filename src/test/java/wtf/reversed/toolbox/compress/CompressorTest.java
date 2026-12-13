package wtf.reversed.toolbox.compress;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;
import wtf.reversed.toolbox.collect.*;

import java.util.*;

import static org.assertj.core.api.Assertions.*;

abstract class CompressorTest {
    private static final byte JUNK = (byte) 0xA5;
    private static final int LENGTH = 100_000;

    private final byte[] data = generate(LENGTH);

    abstract Compressor compressor();

    abstract Decompressor decompressor();

    @ParameterizedTest(name = "length={0}")
    @ValueSource(ints = {0, 1, 2, 3, 15, 16, 255, 256, 65536, LENGTH})
    void compressRoundTrips(int length) {
        var src = Bytes.wrap(data, 0, length);

        var compressed = compressor().compress(src);
        assertThat(compressed.length()).isBetween(1, compressor().maxCompressedLength(length));

        var decompressed = Bytes.allocate(length);
        decompressor().decompress(compressed, decompressed);
        assertThat(decompressed).isEqualTo(src);
    }

    @ParameterizedTest(name = "before={0}, after={1}")
    @CsvSource({
        "1,  0",
        "0,  1",
        "3,  5",
        "7,  9",
        "8,  8",
        "13, 17",
    })
    void compressIgnoresSurroundingBytes(int before, int after) {
        var expected = compressor().compress(Bytes.wrap(data));

        var bound = compressor().maxCompressedLength(LENGTH);
        var source = padded(data, before, after);
        var target = padded(new byte[bound], before, after);

        var length = compressor().compress(
            Bytes.wrap(source, before, LENGTH),
            Bytes.Mutable.wrap(target, before, bound)
        );

        assertThat(Bytes.wrap(target, before, length)).isEqualTo(expected);
        assertThat(Arrays.copyOfRange(target, 0, before)).as("bytes before dst").isEqualTo(junk(before));
        assertThat(Arrays.copyOfRange(target, before + bound, target.length)).as("bytes after dst").isEqualTo(junk(after));
    }

    @ParameterizedTest(name = "length={0}")
    @ValueSource(ints = {0, 1, LENGTH})
    void compressRejectsShortOutput(int length) {
        var src = Bytes.wrap(data, 0, length);
        var actual = compressor().compress(src).length();

        var target = new byte[actual];
        Arrays.fill(target, JUNK);
        var dst = Bytes.Mutable.wrap(target, 0, actual - 1);

        assertThatThrownBy(() -> compressor().compress(src, dst))
            .isInstanceOf(CompressorException.class);
        assertThat(target[actual - 1]).as("byte after dst").isEqualTo(JUNK);
    }

    @Test
    void compressRejectsOverlap() {
        var bound = compressor().maxCompressedLength(LENGTH);
        var array = new byte[LENGTH + bound];
        System.arraycopy(data, 0, array, 0, LENGTH);

        // dst starts inside src
        var src = Bytes.wrap(array, 0, LENGTH);
        var dst = Bytes.Mutable.wrap(array, LENGTH - 1, bound);

        assertThatThrownBy(() -> compressor().compress(src, dst))
            .isInstanceOf(IllegalArgumentException.class);
    }

    private byte[] generate(int length) {
        // Somewhat compressible
        var random = new Random(0x5EED);
        var result = new byte[length];
        for (var i = 0; i < length; i++) {
            result[i] = (byte) ('a' + random.nextInt(8));
        }
        return result;
    }

    private byte[] junk(int length) {
        var result = new byte[length];
        Arrays.fill(result, JUNK);
        return result;
    }

    private byte[] padded(byte[] data, int before, int after) {
        var result = new byte[before + data.length + after];
        Arrays.fill(result, JUNK);
        System.arraycopy(data, 0, result, before, data.length);
        return result;
    }
}
