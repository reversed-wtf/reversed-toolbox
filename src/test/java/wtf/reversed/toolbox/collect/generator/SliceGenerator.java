package wtf.reversed.toolbox.collect.generator;

import com.squareup.javapoet.*;
import wtf.reversed.toolbox.internal.*;
import wtf.reversed.toolbox.io.*;

import javax.annotation.processing.*;
import javax.lang.model.element.*;
import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

final class SliceGenerator {
    private static final String PACKAGE_NAME = "wtf.reversed.toolbox.collect";
    private static final ClassName PARENT_CLASS = ClassName.get(PACKAGE_NAME, "Slice");
    private static final ClassName CHECK_CLASS = ClassName.get("wtf.reversed.toolbox.util", "Check");
    private static final ClassName BYTEARRAYS_CLASS = ClassName.get("wtf.reversed.toolbox.internal", "ByteArrays");

    private final SliceType type;
    private final ClassName thisType;
    private final ClassName mutableType;
    private final Class<?> primitiveType;
    private final TypeName arrayType;
    private final ClassName boxedType;
    private final ClassName bufferType;

    SliceGenerator(SliceType type) {
        this.type = type;
        this.thisType = ClassName.get("", type.typeName());
        this.mutableType = ClassName.get("", "Mutable");
        this.primitiveType = type.primitiveType();
        this.arrayType = ArrayTypeName.of(TypeName.get(primitiveType));
        this.boxedType = ClassName.get(type.boxedType());
        this.bufferType = ClassName.get(type.bufferType());
    }

    static void main(String[] args) throws Exception {
        for (var t : SliceType.values()) {
            new SliceGenerator(t).generate();
        }
    }

    private void generate() throws IOException {
        writeClass(createWrapperClass());
    }

    private TypeSpec createWrapperClass() {
        var builder = TypeSpec.classBuilder(thisType)
            .addJavadoc("""
                A read-only slice of {@code $L} values.
                <p>
                Mind that read-only does not mean immutable, as the data can still be
                changed by whoever has the mutable version. Use {@link Mutable} to make changes.
                """, type.primitiveType())
            .addModifiers(Modifier.PUBLIC, Modifier.SEALED)
            .superclass(PARENT_CLASS)
            .addSuperinterface(ParameterizedTypeName.get(ClassName.get(Comparable.class), thisType))
            .addAnnotation(AnnotationSpec.builder(Generated.class)
                .addMember("value", "$S", this.getClass().getName())
                .build());

        builder.addField(FieldSpec.builder(thisType, "EMPTY", Modifier.PRIVATE, Modifier.STATIC, Modifier.FINAL)
            .initializer("new $T(EMPTY_ARRAY, 0, 0)", thisType)
            .build());

        if (type.isByte()) builder.addStaticBlock(generateStaticInitializer());
        builder.addMethod(generateConstructor());
        builder.addMethod(generateEmpty());
        builder.addMethod(generateWrapCopyOfArray1(thisType));
        builder.addMethod(generateWrapCopyOfArray3(thisType));
        builder.addMethod(generateWrapCopyOfBuffer());
        builder.addMethod(generateAllocate());

        builder.addMethod(generateGet());
        if (type.isByte()) builder.addMethods(generateByteOnlyAccessors());
        builder.addMethods(generateUnsignedGetters());
        builder.addMethod(generateGetInternal());

        builder.addMethod(generateLength());
        builder.addMethod(generateContains());
        builder.addMethod(generateIndexOf());
        builder.addMethod(generateLastIndexOf());

        builder.addMethod(generateAsBuffer());
        if (type.isByte()) builder.addMethod(generateAsBytes());
        if (type.isByte()) builder.addMethods(generateAsTypes(false));
        if (type.isByte()) builder.addMethod(generateAsInputStream());
        builder.addMethod(generateCopyTo());
        builder.addMethod(generateCopyToArray1());
        builder.addMethod(generateCopyToArray3());
        builder.addMethod(generateSlice1(thisType));
        builder.addMethod(generateSlice2(thisType));
        builder.addMethod(generateCompact(thisType));
        builder.addMethod(generateStream());
        builder.addMethod(generateToArray());
        if (type.isByte()) builder.addMethod(generateToHexStringWithFormat());
        if (type.isByte()) builder.addMethod(generateToStringWithCharset());

        if (!type.isByte()) builder.addMethod(generateAsTypedBuffer());

        builder.addMethod(generateCompareTo());

        builder.addType(createMutableWrapperClass());

        return builder.build();
    }

    private TypeSpec createMutableWrapperClass() {
        var builder = TypeSpec.classBuilder(mutableType)
            .addJavadoc("""
                A slice of {@code $L} values that can be changed.
                <p>
                Use {@link #asReadOnly()} before handing it out, if nobody else should change it.
                """, type.primitiveType())
            .addModifiers(Modifier.PUBLIC, Modifier.STATIC, Modifier.FINAL)
            .superclass(thisType);

        builder.addMethod(generateMutableConstructor());
        builder.addMethod(generateWrapCopyOfArray1(mutableType));
        builder.addMethod(generateWrapCopyOfArray3(mutableType));

        builder.addMethod(generateSet());
        if (type.isByte()) builder.addMethods(generateByteOnlyMutators());
        builder.addMethod(generateSetInternal());

        builder.addMethod(generateAsReadOnly());
        builder.addMethod(generateAsMutableBuffer());
        builder.addMethod(generateMutableAsBytes());
        if (type.isByte()) builder.addMethods(generateAsTypes(true));
        builder.addMethod(generateSlice1(mutableType));
        builder.addMethod(generateSlice2(mutableType));
        builder.addMethod(generateCompact(mutableType));
        builder.addMethod(generateCopyFromArray1());
        builder.addMethod(generateCopyFromArray3());
        builder.addMethod(generateFill());
        builder.addMethod(generateFillFrom());
        if (type.isByte()) builder.addMethod(generateFillFromInputStream());

        return builder.build();
    }

    // region Constructors and factories

    private CodeBlock generateStaticInitializer() {
        var accessor = TypeSpec.anonymousClassBuilder("")
            .addSuperinterface(SliceAccess.Accessor.class)
            .addMethod(override("array")
                .addParameter(thisType, "bytes")
                .returns(byte[].class)
                .addStatement("return bytes.array")
                .build())
            .addMethod(override("offset")
                .addParameter(thisType, "bytes")
                .returns(int.class)
                .addStatement("return bytes.offset")
                .build())
            .build();

        return CodeBlock.builder()
            .addStatement("$T.set($L)", SliceAccess.class, accessor)
            .build();
    }

    private MethodSpec generateConstructor() {
        var builder = MethodSpec.constructorBuilder()
            .addParameter(byte[].class, "array")
            .addParameter(int.class, "offset")
            .addParameter(int.class, "length")
            .addStatement("super(array, offset, length)");
        if (!type.isByte()) {
            builder.addStatement("$T.argument((length & ($T.BYTES - 1)) == 0, $S)",
                CHECK_CLASS, boxedType, "length must be a multiple of " + (1 << type.primitiveShift()));
        }
        return builder.build();
    }

    private MethodSpec generateMutableConstructor() {
        return MethodSpec.constructorBuilder()
            .addParameter(byte[].class, "array")
            .addParameter(int.class, "offset")
            .addParameter(int.class, "length")
            .addStatement("super(array, offset, length)")
            .build();
    }

    private MethodSpec generateEmpty() {
        return method("empty")
            .addJavadoc("""
                Returns an empty slice. May be shared.
                
                @return An empty slice.
                """)
            .addModifiers(Modifier.STATIC)
            .returns(thisType)
            .addStatement("return EMPTY")
            .build();
    }

    private MethodSpec generateWrapCopyOfArray1(ClassName className) {
        return method(factoryName())
            .addJavadoc("""
                $L
                
                @param array The array to use.
                @return A slice with the contents of the array.
                """, factoryDoc())
            .addModifiers(Modifier.STATIC)
            .addParameter(arrayType, "array")
            .returns(className)
            .addStatement("return $L(array, 0, array.length)", factoryName())
            .build();
    }

    private MethodSpec generateWrapCopyOfArray3(ClassName className) {
        var builder = method(factoryName())
            .addJavadoc("""
                $L
                
                @param array The array to use.
                @param offset The index of the first element in the array.
                @param length The number of elements.
                @return A slice with the given range of the array.
                @throws IndexOutOfBoundsException If the range is not within the array.
                """, factoryDoc())
            .addModifiers(Modifier.STATIC)
            .addParameter(arrayType, "array")
            .addParameter(int.class, "offset")
            .addParameter(int.class, "length")
            .returns(className);

        if (type.isByte()) {
            builder.addStatement("return new $L(array, offset, length)", className);
        } else {
            builder.addStatement("byte[] buffer = new byte[$L]", toByteOffset("length"));
            builder.addStatement("$T.wrap(buffer).order($T.LITTLE_ENDIAN).as$LBuffer().put(array, offset, length)",
                ByteBuffer.class, ByteOrder.class, type.capitalizedPrimitiveName());
            builder.addStatement("return new $L(buffer, 0, buffer.length)", className);
        }
        return builder.build();
    }

    private MethodSpec generateWrapCopyOfBuffer() {
        return method(factoryName())
            .addJavadoc("""
                $L
                Uses whatever is remaining in the buffer, the position is left as is.
                
                @param buffer The buffer to use, which must be backed by an accessible array.
                @return A slice with the remaining elements of the buffer.
                @throws IllegalArgumentException If the buffer is read-only or not backed by an array.
                """, factoryDoc())
            .addModifiers(Modifier.STATIC)
            .addParameter(bufferType, "buffer")
            .returns(thisType)
            .addStatement("$T.argument(buffer.hasArray(), \"buffer must be backed by an array\")", CHECK_CLASS)
            .addStatement("return $L(buffer.array(), buffer.arrayOffset() + buffer.position(), buffer.remaining())",
                factoryName())
            .build();
    }

    private MethodSpec generateAllocate() {
        return method("allocate")
            .addJavadoc("""
                Allocates a new slice, filled with zeros. It is mutable, as there would be no way to fill it otherwise.
                
                @param length The number of elements.
                @return A new mutable slice.
                """)
            .addModifiers(Modifier.STATIC)
            .addParameter(int.class, "length")
            .returns(mutableType)
            .addStatement("int byteLength = $L", toByteOffset("length"))
            .addStatement("return new $L(new byte[byteLength], 0, byteLength)", mutableType)
            .build();
    }

    private String factoryName() {
        return type.isByte() ? "wrap" : "copyOf";
    }

    // endregion

    // region Accessors

    private MethodSpec generateGet() {
        return method("get")
            .addJavadoc("""
                Returns the element at the given index.
                
                @param index The index of the element.
                @return The element.
                @throws IndexOutOfBoundsException If the index is out of bounds.
                """)
            .addParameter(int.class, "index")
            .returns(primitiveType)
            .addStatement("$T.index(index, $L)", CHECK_CLASS, elementCount())
            .addStatement("return getInternal(index)")
            .build();
    }

    private List<MethodSpec> generateByteOnlyAccessors() {
        return Arrays.stream(SliceType.values())
            .filter(value -> !value.isByte())
            .map(this::generateByteOnlyAccessor)
            .toList();
    }

    private MethodSpec generateByteOnlyAccessor(SliceType valueType) {
        return method("get" + valueType.capitalizedPrimitiveName())
            .addJavadoc("""
                Reads a little-endian {@code $L}. The offset is in bytes, and does not need to be aligned.
                
                @param offset The offset in bytes.
                @return The value.
                @throws IndexOutOfBoundsException If the value does not fit in this slice at that offset.
                """, valueType.primitiveType())
            .addParameter(int.class, "offset")
            .returns(valueType.primitiveType())
            .addStatement("$T.fromIndexSize(offset, $T.BYTES, length)", CHECK_CLASS, valueType.boxedType())
            .addStatement("return $T.$L(array, this.offset + offset)",
                BYTEARRAYS_CLASS, valueType.baGetMethodName(ByteOrder.LITTLE_ENDIAN))
            .build();
    }

    private List<MethodSpec> generateUnsignedGetters() {
        return switch (type) {
            case Bytes -> List.of(
                generateGetUnsigned(int.class, "getUnsigned", "get", Byte.class, "toUnsignedInt"),
                generateGetUnsigned(int.class, "getUnsignedShort", "getShort", Short.class, "toUnsignedInt"),
                generateGetUnsigned(long.class, "getUnsignedInt", "getInt", Integer.class, "toUnsignedLong")
            );
            case Shorts -> List.of(generateGetUnsigned(int.class, "getUnsigned", "get", Short.class, "toUnsignedInt"));
            case Ints ->
                List.of(generateGetUnsigned(long.class, "getUnsigned", "get", Integer.class, "toUnsignedLong"));
            default -> List.of();
        };
    }

    private MethodSpec generateGetUnsigned(Class<?> returnType, String name, String accessor, Class<?> converterClass, String converterMethod) {
        var position = accessor.equals("get") ? "index" : "offset";
        return method(name)
            .addJavadoc("""
                Same as {@link #$L(int)}, but unsigned, hence the {@code $L}.
                
                @param $L The $L, same as for {@link #$L(int)}.
                @return The unsigned value.
                @throws IndexOutOfBoundsException If the $L is out of bounds.
                """, accessor, returnType, position, position, accessor, position)
            .addParameter(int.class, position)
            .returns(returnType)
            .addStatement("return $T.$L($L($L))", converterClass, converterMethod, accessor, position)
            .build();
    }

    private MethodSpec generateGetInternal() {
        // Package-private rather than private because the Mutable subtype needs it.
        var builder = MethodSpec.methodBuilder("getInternal")
            .addParameter(int.class, "index")
            .returns(primitiveType);

        if (type.isByte()) {
            builder.addStatement("return array[offset + index]");
        } else {
            builder.addStatement("return $T.$L(array, offset + $L)",
                BYTEARRAYS_CLASS, type.baGetMethodName(ByteOrder.LITTLE_ENDIAN), toByteOffsetUnchecked("index"));
        }
        return builder.build();
    }

    // endregion

    // region List-equivalent methods

    private MethodSpec generateLength() {
        var builder = override("length")
            .returns(int.class);
        if (type.isByte()) {
            builder.addStatement("return length");
        } else {
            builder.addStatement("return length >>> $L", type.primitiveShift());
        }
        return builder.build();
    }

    private MethodSpec generateContains() {
        return method("contains")
            .addJavadoc("""
                Checks if the given value is in this slice.$L
                
                @param value The value to look for.
                @return Whether the value was found.
                """, equalityDoc())
            .addParameter(primitiveType, "value")
            .returns(boolean.class)
            .addStatement("return indexOf(value) >= 0")
            .build();
    }

    private MethodSpec generateIndexOf() {
        var builder = method("indexOf")
            .addJavadoc("""
                Returns the index of the first occurrence of the given value.$L
                
                @param value The value to look for.
                @return The index, or -1 if the value is not in this slice.
                """, equalityDoc())
            .addParameter(primitiveType, "value")
            .returns(int.class);

        forEachElement(builder, CodeBlock.builder()
            .beginControlFlow("if ($L)", generateEquals("getInternal(i)", "value"))
            .addStatement("return i")
            .endControlFlow()
            .build());

        return builder
            .addStatement("return -1")
            .build();
    }

    private MethodSpec generateLastIndexOf() {
        return method("lastIndexOf")
            .addJavadoc("""
                Returns the index of the last occurrence of the given value.$L
                
                @param value The value to look for.
                @return The index, or -1 if the value is not in this slice.
                """, equalityDoc())
            .addParameter(primitiveType, "value")
            .returns(int.class)
            .beginControlFlow("for (int i = $L - 1; i >= 0; i--)", elementCount())
            .beginControlFlow("if ($L)", generateEquals("getInternal(i)", "value"))
            .addStatement("return i")
            .endControlFlow()
            .endControlFlow()
            .addStatement("return -1")
            .build();
    }

    private CodeBlock generateEquals(String left, String right) {
        return switch (type) {
            case Bytes, Shorts, Ints, Longs -> CodeBlock.of("$L == $L", left, right);
            case Floats ->
                CodeBlock.of("$T.floatToRawIntBits($L) == $T.floatToRawIntBits($L)", Float.class, left, Float.class, right);
            case Doubles ->
                CodeBlock.of("$T.doubleToRawLongBits($L) == $T.doubleToRawLongBits($L)", Double.class, left, Double.class, right);
        };
    }

    // endregion

    // region Mutable Accessors

    private MethodSpec generateSet() {
        return method("set")
            .addJavadoc("""
                Sets the element at the given index.
                
                @param index The index of the element.
                @param value The new value.
                @return This slice, for chaining.
                @throws IndexOutOfBoundsException If the index is out of bounds.
                """)
            .addParameter(int.class, "index")
            .addParameter(primitiveType, "value")
            .returns(mutableType)
            .addStatement("$T.index(index, $L)", CHECK_CLASS, elementCount())
            .addStatement("return setInternal(index, value)")
            .build();
    }

    private MethodSpec generateSetInternal() {
        var builder = MethodSpec.methodBuilder("setInternal")
            .addModifiers(Modifier.PRIVATE)
            .addParameter(int.class, "index")
            .addParameter(primitiveType, "value")
            .returns(mutableType);

        if (type.isByte()) {
            builder.addStatement("array[offset + index] = value");
        } else {
            builder.addStatement("$T.$L(array, offset + $L, value)",
                BYTEARRAYS_CLASS, type.baSetMethodName(ByteOrder.LITTLE_ENDIAN), toByteOffsetUnchecked("index"));
        }
        return builder
            .addStatement("return this")
            .build();
    }

    // endregion

    // region Slice methods

    private MethodSpec generateCompact(ClassName className) {
        return MethodSpec.methodBuilder("compact")
            .addModifiers(Modifier.PUBLIC)
            .returns(className)
            .beginControlFlow("if (offset == 0 && length == array.length)")
            .addStatement("return this")
            .endControlFlow()
            .addStatement("return new $T($T.copyOfRange(array, offset, offset + length), 0, length)", className, Arrays.class)
            .build();
    }

    private MethodSpec generateSlice1(ClassName className) {
        return override("slice")
            .addParameter(int.class, "offset")
            .returns(className)
            .addStatement("return slice(offset, $L - offset)", elementCount())
            .build();
    }

    private MethodSpec generateSlice2(ClassName className) {
        return override("slice")
            .addParameter(int.class, "offset")
            .addParameter(int.class, "length")
            .returns(className)
            .addStatement("$T.fromIndexSize(offset, length, $L)", CHECK_CLASS, elementCount())
            .addStatement("return new $L(array, this.offset + $L, $L)",
                className, toByteOffset("offset"), toByteOffset("length"))
            .build();
    }

    // endregion

    // region Views, conversions, copies

    private MethodSpec generateAsBytes() {
        return override("asBytes")
            .returns(thisType)
            .addStatement("return this")
            .build();
    }

    private MethodSpec generateMutableAsBytes() {
        return override("asBytes")
            .returns(ClassName.get("", "Bytes.Mutable"))
            .addStatement(type.isByte() ? "return this" : "return new Bytes.Mutable(array, offset, length)")
            .build();
    }

    private List<MethodSpec> generateAsTypes(boolean mutable) {
        return Arrays.stream(SliceType.values())
            .filter(t -> !t.isByte())
            .map(t -> generateAsType(t, mutable))
            .toList();
    }

    private MethodSpec generateAsType(SliceType type, boolean mutable) {
        var suffix = mutable ? ".Mutable" : "";
        return method("as" + type.name(), mutable)
            .addJavadoc("""
                Returns the same bytes, seen as little-endian {@code $L} values. No data is copied, and it is only mutable
                if this slice is.
                
                @return A view of the same data.
                @throws IllegalArgumentException If the bytes do not divide evenly into {@code $L} values.
                """, type.primitiveType(), type.primitiveType())
            .returns(ClassName.get("", type.typeName() + suffix))
            .addStatement("return new $L$L(array, offset, length)", type.typeName(), suffix)
            .build();
    }

    private MethodSpec generateAsBuffer() {
        var statement = type.isByte()
            ? CodeBlock.of("return asByteBuffer().slice().asReadOnlyBuffer().order($T.LITTLE_ENDIAN)", ByteOrder.class)
            : CodeBlock.of("return asTypedBuffer().slice().asReadOnlyBuffer()");
        return override("asBuffer")
            .returns(bufferType)
            .addStatement(statement)
            .build();
    }

    private MethodSpec generateAsInputStream() {
        return method("asInputStream")
            .addJavadoc("""
                Returns an input stream that reads straight from this slice, no data is copied.
                
                @return The input stream.
                """)
            .returns(InputStream.class)
            .addStatement("return new $T(array, offset, length)", ByteArrayInputStream.class)
            .build();
    }


    private MethodSpec generateCopyTo() {
        return method("copyTo")
            .addJavadoc("""
                Copies this entire slice into another one.
                
                @param target The slice to copy to.
                @param offset The index in the target to start at.
                @throws IndexOutOfBoundsException If this slice does not fit in the target at that offset.
                """)
            .addParameter(mutableType, "target")
            .addParameter(int.class, "offset")
            .returns(void.class)
            .addStatement("$T.fromIndexSize(offset, length(), target.length())", CHECK_CLASS)
            .addStatement("System.arraycopy(array, this.offset, target.array, target.offset + $L, length)", toByteOffset("offset"))
            .build();
    }

    private MethodSpec generateCopyToArray1() {
        return method("copyTo")
            .addJavadoc("""
                Copies this entire slice to the start of an array. The array can be larger, the remainder is left as is.
                
                @param target The array to copy to.
                @throws IndexOutOfBoundsException If this slice does not fit in the array.
                """)
            .addParameter(arrayType, "target")
            .returns(void.class)
            .addStatement("copyTo(target, 0, $L)", elementCount())
            .build();
    }

    private MethodSpec generateCopyToArray3() {
        var builder = method("copyTo")
            .addJavadoc("""
                Copies the start of this slice into an array. Mind that the offset is the one in the array, use
                {@link #slice(int)} first to start somewhere else in this slice.
                
                @param target The array to copy to.
                @param offset The index in the array to start at.
                @param length The number of elements to copy.
                @throws IndexOutOfBoundsException If either this slice or the array is too small.
                """)
            .addParameter(arrayType, "target")
            .addParameter(int.class, "offset")
            .addParameter(int.class, "length")
            .returns(void.class)
            .addStatement("$T.fromIndexSize(offset, length, target.length)", CHECK_CLASS)
            .addStatement("$T.fromIndexSize(0, length, $L)", CHECK_CLASS, elementCount());

        if (type.isByte()) {
            builder.addStatement("System.arraycopy(array, this.offset, target, offset, length)");
        } else {
            builder.addStatement("asTypedBuffer().get(target, offset, length)");
        }
        return builder.build();
    }

    private MethodSpec generateStream() {
        var streamType = switch (type) {
            case Bytes, Shorts, Ints -> IntStream.class;
            case Longs -> LongStream.class;
            case Floats, Doubles -> DoubleStream.class;
        };

        var streamMethod = switch (type) {
            case Bytes, Shorts, Ints -> "";
            case Longs -> "ToLong";
            case Floats, Doubles -> "ToDouble";
        };

        return method("stream")
            .addJavadoc("""
                Returns a stream of all elements, in order$L.
                
                @return The stream.
                """, wideningDoc())
            .returns(streamType)
            .addStatement("return $T.range(0, $L).map$L(i -> getInternal(i))",
                IntStream.class, elementCount(), streamMethod)
            .build();
    }

    private MethodSpec generateToArray() {
        return method("toArray").returns(arrayType)
            .addJavadoc("""
                Copies this slice into a new array.
                
                @return The new array.
                """)
            .addStatement("$T result = new $T[length()]", arrayType, primitiveType)
            .addStatement("copyTo(result)")
            .addStatement("return result")
            .build();
    }

    private MethodSpec generateToHexStringWithFormat() {
        return method("toHexString")
            .addJavadoc("""
                Formats the bytes as hexadecimal.
                
                @param format The format to use.
                @return The hexadecimal string.
                """)
            .addParameter(HexFormat.class, "format")
            .returns(String.class)
            .addStatement("return format.formatHex(array, offset, offset + length)")
            .build();
    }

    private MethodSpec generateToStringWithCharset() {
        return method("toString")
            .addJavadoc("""
                Decodes the bytes to a string. This never fails, as anything malformed is replaced.
                
                @param charset The charset to decode with.
                @return The decoded string.
                """)
            .addParameter(Charset.class, "charset")
            .returns(String.class)
            .addStatement("return new String(array, offset, length, charset)")
            .build();
    }

    // endregion

    // region Generated Helpers

    private MethodSpec generateAsTypedBuffer() {
        // Package-private (no modifier) rather than private: the nested static
        // Mutable inherits this helper, and private members aren't inherited.
        return MethodSpec.methodBuilder("asTypedBuffer")
            .returns(bufferType)
            .addStatement("return asByteBuffer().as$LBuffer()", type.capitalizedPrimitiveName())
            .build();
    }

    // endregion

    // region Object overrides

    private MethodSpec generateCompareTo() {
        var builder = override("compareTo")
            .addJavadoc("""
                Compares two slices, in the same order as {@link $T#compare($T, $T)}.$L
                
                @param o The slice to compare to.
                @return Negative, zero or positive, if this slice is less than, equal to or greater than the other one.
                """, Arrays.class, arrayType, arrayType, orderingDoc())
            .returns(int.class)
            .addParameter(thisType, "o");

        if (type.isByte()) {
            builder.addStatement("return $T.compare(array, offset, offset + length, o.array, o.offset, o.offset + o.length)", Arrays.class);
        } else {
            builder.addStatement("int prefix = Math.min(length, o.length)");
            builder.addStatement("int mismatch = $T.mismatch(array, offset, offset + prefix, o.array, o.offset, o.offset + prefix)", Arrays.class);
            builder.beginControlFlow("if (mismatch < 0)");
            builder.addStatement("return Integer.compare(length(), o.length())");
            builder.endControlFlow();
            builder.addStatement("int idx = mismatch >>> $L", type.primitiveShift());
            switch (type) {
                case Floats -> {
                    builder.addStatement("int result = $T.compare(getInternal(idx), o.getInternal(idx))", boxedType);
                    builder.beginControlFlow("if (result != 0)");
                    builder.addStatement("return result");
                    builder.endControlFlow();
                    builder.addStatement("return Integer.compare($T.floatToRawIntBits(getInternal(idx)), $T.floatToRawIntBits(o.getInternal(idx)))", Float.class, Float.class);
                }
                case Doubles -> {
                    builder.addStatement("int result = $T.compare(getInternal(idx), o.getInternal(idx))", boxedType);
                    builder.beginControlFlow("if (result != 0)");
                    builder.addStatement("return result");
                    builder.endControlFlow();
                    builder.addStatement("return Long.compare($T.doubleToRawLongBits(getInternal(idx)), $T.doubleToRawLongBits(o.getInternal(idx)))", Double.class, Double.class);
                }
                default -> builder.addStatement("return $T.compare(getInternal(idx), o.getInternal(idx))", boxedType);
            }
        }
        return builder.build();
    }

    // endregion

    // region Mutable methods

    private List<MethodSpec> generateByteOnlyMutators() {
        return Arrays.stream(SliceType.values())
            .filter(t -> !t.isByte())
            .map(this::generateTypedSet)
            .toList();
    }

    private MethodSpec generateTypedSet(SliceType valueType) {
        return method("set" + valueType.capitalizedPrimitiveName())
            .addJavadoc("""
                Writes a little-endian {@code $L}. The offset is in bytes, and does not need to be aligned.
                
                @param offset The offset in bytes.
                @param value The value to write.
                @return This slice, for chaining.
                @throws IndexOutOfBoundsException If the value does not fit in this slice at that offset.
                """, valueType.primitiveType())
            .addParameter(int.class, "offset")
            .addParameter(valueType.primitiveType(), "value")
            .returns(mutableType)
            .addStatement("$T.fromIndexSize(offset, $T.BYTES, this.length)", CHECK_CLASS, valueType.boxedType())
            .addStatement("$T.$L(array, this.offset + offset, value)",
                BYTEARRAYS_CLASS, valueType.baSetMethodName(ByteOrder.LITTLE_ENDIAN))
            .addStatement("return this")
            .build();
    }

    private MethodSpec generateAsReadOnly() {
        return method("asReadOnly")
            .addJavadoc("""
                Returns this slice without the methods to change it. No data is copied, so changes made here still show up
                there.
                
                @return A read-only view of the same data.
                """)
            .returns(thisType)
            .addStatement("return new $T(array, offset, length)", thisType)
            .build();
    }

    private MethodSpec generateAsMutableBuffer() {
        var statement = type.isByte()
            ? CodeBlock.of("return asByteBuffer().slice().order($T.LITTLE_ENDIAN)", ByteOrder.class)
            : CodeBlock.of("return asTypedBuffer().slice()");
        return method("asMutableBuffer")
            .addJavadoc("""
                Returns this slice as a writable, little-endian buffer. No data is copied, so writing to the buffer changes
                this slice.
                
                @return A buffer over the same data.
                """)
            .returns(bufferType)
            .addStatement(statement)
            .build();
    }

    private MethodSpec generateCopyFromArray1() {
        return method("copyFrom")
            .addJavadoc("""
                Copies an entire array to the start of this slice. The slice can be larger, the remainder is left as is.
                
                @param source The array to copy from.
                @return This slice, for chaining.
                @throws IndexOutOfBoundsException If the array does not fit in this slice.
                """)
            .addParameter(arrayType, "source")
            .returns(mutableType)
            .addStatement("return copyFrom(source, 0, source.length)")
            .build();
    }

    private MethodSpec generateCopyFromArray3() {
        var builder = method("copyFrom")
            .addJavadoc("""
                Copies part of an array to the start of this slice. Mind that the offset is the one in the array, use
                {@link #slice(int)} first to start somewhere else in this slice.
                
                @param source The array to copy from.
                @param offset The index in the array to start at.
                @param length The number of elements to copy.
                @return This slice, for chaining.
                @throws IndexOutOfBoundsException If either the array or this slice is too small.
                """)
            .addParameter(arrayType, "source")
            .addParameter(int.class, "offset")
            .addParameter(int.class, "length")
            .returns(mutableType)
            .addStatement("$T.fromIndexSize(offset, length, source.length)", CHECK_CLASS)
            .addStatement("$T.fromIndexSize(0, length, $L)", CHECK_CLASS, elementCount());

        if (type.isByte()) {
            builder.addStatement("System.arraycopy(source, offset, array, this.offset, length)");
        } else {
            builder.addStatement("asTypedBuffer().put(source, offset, length)");
        }
        return builder
            .addStatement("return this")
            .build();
    }

    private MethodSpec generateFill() {
        var builder = method("fill")
            .addJavadoc("""
                Sets every element to the given value.
                
                @param value The value to set.
                @return This slice, for chaining.
                """)
            .addParameter(primitiveType, "value")
            .returns(mutableType);

        if (type.isByte()) {
            builder.addStatement("$T.fill(array, offset, offset + length, value)", Arrays.class);
        } else {
            forEachElement(builder, CodeBlock.of("setInternal(i, value);"));
        }
        return builder.addStatement("return this").build();
    }

    private MethodSpec generateFillFrom() {
        var builder = method("fillFrom")
            .addJavadoc("""
                Reads as much as needed to fill this entire slice.$L
                
                @param reader The reader to read from, starting at its current position.
                @return This slice, for chaining.
                @throws IOException If reading fails, or there is not enough data left.
                """, byteOrderDoc())
            .addParameter(BinaryReader.class, "reader")
            .addException(IOException.class)
            .returns(mutableType);

        if (type.isByte()) {
            builder.addStatement("reader.readBytes(this)");
        } else {
            builder.addStatement("reader.readBytes(new Bytes.Mutable(array, offset, length))")
                .beginControlFlow("if (reader.order() == $T.BIG_ENDIAN)", ByteOrder.class);
            forEachElement(builder, CodeBlock.of(
                "setInternal(i, $T.$L(array, offset + $L));\n",
                BYTEARRAYS_CLASS, type.baGetMethodName(ByteOrder.BIG_ENDIAN), toByteOffsetUnchecked("i")));
            builder.endControlFlow();
        }
        return builder.addStatement("return this").build();
    }

    private MethodSpec generateFillFromInputStream() {
        return method("fillFrom")
            .addJavadoc("""
                Reads as much as needed to fill this entire slice. The stream is not closed.
                
                @param in The stream to read from.
                @return This slice, for chaining.
                @throws IOException If reading fails, or the stream ends too early.
                """)
            .addParameter(InputStream.class, "in")
            .addException(IOException.class)
            .returns(mutableType)
            .addStatement("int read = in.readNBytes(array, offset, length)")
            .beginControlFlow("if (read != length)")
            .addStatement("throw new $T(\"Expected \" + length + \" bytes, got \" + read)", IOException.class)
            .endControlFlow()
            .addStatement("return this")
            .build();
    }

    // endregion

    // region Helpers

    private CodeBlock toByteOffset(String elementExpr) {
        if (type.isByte()) {
            return CodeBlock.of("$L", elementExpr);
        }
        return CodeBlock.of("Math.multiplyExact($L, $T.BYTES)", elementExpr, boxedType);
    }

    private CodeBlock toByteOffsetUnchecked(String elementExpr) {
        if (type.isByte()) {
            return CodeBlock.of("$L", elementExpr);
        }
        return CodeBlock.of("$L * $T.BYTES", elementExpr, boxedType);
    }

    private CodeBlock elementCount() {
        return CodeBlock.of(type.isByte() ? "this.length" : "length()");
    }

    private void forEachElement(MethodSpec.Builder builder, CodeBlock body) {
        builder
            .beginControlFlow("for (int i = 0, len = $L; i < len; i++)", elementCount())
            .addCode(body)
            .endControlFlow();
    }

    private MethodSpec.Builder method(String name) {
        return method(name, false);
    }

    private MethodSpec.Builder override(String name) {
        return method(name, true);
    }

    private MethodSpec.Builder method(String name, boolean overrides) {
        var builder = MethodSpec.methodBuilder(name)
            .addModifiers(Modifier.PUBLIC);

        return overrides
            ? builder.addAnnotation(Override.class)
            : builder;
    }

    private void writeClass(TypeSpec typeSpec) throws IOException {
        JavaFile
            .builder(PACKAGE_NAME, typeSpec)
            .indent("    ")
            .build()
            .writeTo(Path.of("src/main/java"));
    }

    // endregion

    // region Docs

    private String factoryDoc() {
        return type.isByte()
            ? "Wraps existing data without copying it, so later changes to the source show up in the slice."
            : "Copies existing data into a new slice, so later changes to the source have no effect on it.";
    }

    private String equalityDoc() {
        return switch (type) {
            case Bytes, Shorts, Ints, Longs -> "";
            case Floats, Doubles ->
                "\nValues are compared by their raw bits, so {@code 0.0} does not match {@code -0.0}, and NaN only matches\nthe exact same NaN.";
        };
    }

    private String orderingDoc() {
        return switch (type) {
            case Bytes, Shorts, Ints, Longs -> "";
            case Floats, Doubles ->
                "\nThe exception is NaN: different NaNs are ordered by their raw bits, to stay consistent with {@code equals}.";
        };
    }

    private String wideningDoc() {
        return switch (type) {
            case Bytes, Shorts -> ", sign-extended to {@code int}";
            case Floats -> ", widened to {@code double}";
            case Ints, Longs, Doubles -> "";
        };
    }

    private String byteOrderDoc() {
        return type.isByte() ? "" : "\nThe byte order of the reader is respected, so big-endian data is swapped after reading.";
    }

    // endregion

}
