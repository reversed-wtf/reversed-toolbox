package wtf.reversed.toolbox.compress;

import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;
import wtf.reversed.toolbox.collect.*;

import java.util.*;
import java.util.stream.*;

import static org.assertj.core.api.Assertions.*;

class DeflateCompressorTest extends CompressorTest {
    private static final int BLOCK = 16383;
    private static final int MAX_STORED = 65535;

    private final byte[] incompressible = random(6 * BLOCK);
    private final int[] lengths = lengths();

    @Override
    Compressor compressor() {
        return Compressor.deflate(6, false);
    }

    @Override
    Decompressor decompressor() {
        return Decompressor.deflate(false);
    }

    @ParameterizedTest(name = "level={0}")
    @ValueSource(ints = {-2, 10})
    void deflateRejectsInvalidLevel(int level) {
        assertThatThrownBy(() -> Compressor.deflate(level, false))
            .isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Arguments> levelsAndWrappers() {
        return IntStream.rangeClosed(-1, 9).boxed()
            .flatMap(level -> Stream.of(Arguments.of(level, false), Arguments.of(level, true)));
    }

    @ParameterizedTest(name = "level={0}, nowrap={1}")
    @MethodSource("levelsAndWrappers")
    void incompressibleInputStaysWithinBound(int level, boolean nowrap) {
        var compressor = Compressor.deflate(level, nowrap);
        var decompressor = Decompressor.deflate(nowrap);

        for (var length : lengths) {
            var src = Bytes.wrap(incompressible, 0, length);
            var bound = compressor.maxCompressedLength(length);

            var compressed = compressor.compress(src);
            assertThat(compressed.length()).isLessThanOrEqualTo(bound);

            var decompressed = Bytes.allocate(length);
            decompressor.decompress(compressed, decompressed);
            assertThat(decompressed).isEqualTo(src);

            var tooSmall = Bytes.allocate(compressed.length() - 1);
            assertThatExceptionOfType(CompressorException.class)
                .isThrownBy(() -> compressor.compress(src, tooSmall));
        }
    }

    private int[] lengths() {
        var lengths = new TreeSet<Integer>();
        for (var length = 0; length <= 64; length++) {
            lengths.add(length);
        }
        for (var blocks = 1; blocks <= 5; blocks++) {
            for (var delta = -3; delta <= 3; delta++) {
                lengths.add(blocks * BLOCK + delta);
            }
        }
        for (var delta = -3; delta <= 3; delta++) {
            lengths.add(MAX_STORED + delta);
        }
        return lengths.stream().mapToInt(Integer::intValue).toArray();
    }

    private byte[] random(int length) {
        var result = new byte[length];
        new Random(0x5EED).nextBytes(result);
        return result;
    }
}
