package wtf.reversed.toolbox.hash;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;
import wtf.reversed.toolbox.collect.*;

import java.util.*;

import static org.assertj.core.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class HashFunctionTest {
    private static final int MAX_LENGTH = 130;
    private static final byte JUNK = (byte) 0xA5;
    private static final byte[] DATA = XXHashGenerator.generate(MAX_LENGTH).toArray();

    private final HashCode[] unpadded = new HashCode[MAX_LENGTH + 1];

    abstract HashFunction hashFunction();

    @BeforeAll
    void hashUnpadded() {
        var function = hashFunction();
        for (var length = 0; length <= MAX_LENGTH; length++) {
            unpadded[length] = function.hash(Arrays.copyOf(DATA, length), 0, length);
        }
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
    void hashIgnoresSurroundingBytes(int before, int after) {
        var function = hashFunction();
        for (var length = 0; length <= MAX_LENGTH; length++) {
            var buffer = new byte[before + length + after];
            Arrays.fill(buffer, JUNK);
            System.arraycopy(DATA, 0, buffer, before, length);

            var actual = function.hash(Bytes.wrap(buffer, before, length));
            assertThat(actual).as("length %d", length).isEqualTo(unpadded[length]);
        }
    }
}
