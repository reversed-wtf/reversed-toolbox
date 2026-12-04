package wtf.reversed.toolbox.hash;

import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;
import wtf.reversed.toolbox.collect.*;

import static org.assertj.core.api.Assertions.*;

class XXHash64Test extends HashFunctionTest {
    @Override
    HashFunction hashFunction() {
        return HashFunction.xxHash64(0x9E3779B185EBCA8DL);
    }

    @ParameterizedTest
    @CsvFileSource(resources = "XXHash64.csv")
    void testXXHash64(int length, String seedString, String expectedString) {
        long seed = Long.parseUnsignedLong(seedString, 16);

        Bytes buffer = XXHashGenerator.generate(length);
        long actual = new XXHash64(seed).hash(buffer).asLong();
        long expected = Long.parseUnsignedLong(expectedString, 16);
        assertThat(actual).isEqualTo(expected);
    }
}
