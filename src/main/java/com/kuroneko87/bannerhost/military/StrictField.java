// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.mojang.serialization.*;

import java.util.List;
import java.util.stream.Stream;

/**
 * An optional field that reports a malformed value. In the DataFixerUpper of Minecraft 1.20.1,
 * Codec.optionalFieldOf silently uses the default instead, so broken data would look valid.
 */
final class StrictField<A> extends MapCodec<A> {
    private final String name;
    private final Codec<A> codec;
    private final A fallback;

    private StrictField(String name, Codec<A> codec, A fallback) { this.name = name; this.codec = codec; this.fallback = fallback; }

    static <A> MapCodec<A> of(Codec<A> codec, String name, A fallback) { return new StrictField<>(name, codec, fallback); }

    static Codec<String> oneOf(String... allowed) {
        var set = List.of(allowed);
        return Codec.STRING.comapFlatMap(s -> set.contains(s) ? DataResult.success(s) : DataResult.error(() -> "'" + s + "' is not one of " + set), s -> s);
    }

    @Override public <T> DataResult<A> decode(DynamicOps<T> ops, MapLike<T> in) {
        T v = in.get(name);
        return v == null ? DataResult.success(fallback) : codec.parse(ops, v).mapError(e -> name + ": " + e);
    }
    @Override public <T> RecordBuilder<T> encode(A a, DynamicOps<T> ops, RecordBuilder<T> out) {
        return a.equals(fallback) ? out : out.add(name, codec.encodeStart(ops, a));
    }
    @Override public <T> Stream<T> keys(DynamicOps<T> ops) { return Stream.of(ops.createString(name)); }
}
