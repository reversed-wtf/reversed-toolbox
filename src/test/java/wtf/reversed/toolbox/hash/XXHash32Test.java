package wtf.reversed.toolbox.hash;

import org.junit.jupiter.params.*;
import org.junit.jupiter.params.provider.*;

import static org.assertj.core.api.Assertions.*;

class XXHash32Test extends HashFunctionTest {
    @Override
    HashFunction hashFunction() {
        return HashFunction.xxHash32(0x9E3779B1);
    }

    @ParameterizedTest
    @CsvFileSource(resources = "XXHash32.csv")
    void testXXHash32Bytes(int length, String seedString, String expectedString) {
        int seed = Integer.parseUnsignedInt(seedString, 16);

        var buffer = XXHashGenerator.generate(length);
        int actual = new XXHash32(seed).hash(buffer).asInt();
        int expected = Integer.parseUnsignedInt(expectedString, 16);
        assertThat(actual).isEqualTo(expected);
    }
}
