package wtf.reversed.toolbox.compress;

class LZ4BlockCompressorTest extends CompressorTest {
    @Override
    Compressor compressor() {
        return Compressor.lz4Block();
    }

    @Override
    Decompressor decompressor() {
        return Decompressor.lz4Block();
    }
}
