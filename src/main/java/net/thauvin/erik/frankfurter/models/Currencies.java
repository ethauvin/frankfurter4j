/*
 * Currencies.java
 *
 * Copyright (c) 2025-2026 Erik C. Thauvin (erik@thauvin.net)
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 *   Redistributions of source code must retain the above copyright notice, this
 *   list of conditions and the following disclaimer.
 *
 *   Redistributions in binary form must reproduce the above copyright notice,
 *   this list of conditions and the following disclaimer in the documentation
 *   and/or other materials provided with the distribution.
 *
 *   Neither the name of this project nor the names of its contributors may be
 *   used to endorse or promote products derived from this software without
 *   specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
 * CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
 * OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package net.thauvin.erik.frankfurter.models;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.thauvin.erik.frankfurter.internal.LocalDateAdapter;
import net.thauvin.erik.frankfurter.internal.Validation;
import org.jspecify.annotations.NullMarked;

import java.util.*;

/**
 * Represents the set of currencies returned by the Frankfurter API.
 */
@NullMarked
@SuppressWarnings("ClassCanBeRecord")
public final class Currencies implements CurrenciesResult {

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(java.time.LocalDate.class, new LocalDateAdapter())
            .create();

    private final List<Currency> list;

    /**
     * Creates a new immutable container for the given list of currencies.
     *
     * @param currencies the list of currency entries
     * @throws NullPointerException if currencies is {@code null} or contains null elements
     */
    public Currencies(Collection<Currency> currencies) {
        Validation.requireAllNonNull("currencies", currencies);
        this.list = List.copyOf(currencies);
    }

    /**
     * Returns a hash code value for this object.
     *
     * @return a hash code value derived from the backing list
     */
    @Override
    public int hashCode() {
        return list.hashCode();
    }

    /**
     * Compares the specified object with this container for equality.
     *
     * @param o the reference object with which to compare
     * @return {@code true} if the specified object is equal to this one; {@code false} otherwise
     */
    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof Currencies that && list.equals(that.list);
    }

    /**
     * Returns a string representation of this container.
     *
     * @return a string containing the class name and the currency list entries
     */
    @Override
    public String toString() {
        return "Currencies" + list;
    }

    /**
     * Parses a JSON array of currency entries into a {@link Currencies} instance.
     *
     * @param json the JSON response
     * @return the parsed currencies
     * @throws NullPointerException     if {@code json} is {@code null}
     * @throws IllegalArgumentException if {@code json} is malformed or contains null elements
     */
    @SuppressFBWarnings("EXS_EXCEPTION_SOFTENING_NO_CONSTRAINTS")
    public static Currencies fromJson(String json) {
        Objects.requireNonNull(json, Validation.formatNullMessage("json"));
        try {
            var type = new TypeToken<List<Currency>>() {
            }.getType();
            List<Currency> parsed = GSON.fromJson(json, type);
            if (parsed == null) {
                return new Currencies(List.of());
            }
            if (parsed.contains(null)) {
                throw new IllegalArgumentException("Invalid currencies JSON: contains null element");
            }
            return new Currencies(parsed);
        } catch (JsonSyntaxException e) {
            throw new IllegalArgumentException("Invalid currencies JSON: " + e.getMessage(), e);
        }
    }

    /**
     * Returns all ISO codes in this set.
     *
     * @return an unmodifiable list of distinct ISO 4217 codes
     */
    public List<String> codes() {
        return list.stream()
                .map(Currency::isoCode)
                .distinct()
                .toList();
    }

    /**
     * Finds a currency by its {@link CurrencyCode}.
     *
     * @param code the currency code
     * @return an optional containing the matching currency
     * @throws NullPointerException if code is {@code null}
     * @apiNote Use {@link #find(String)} for codes not in {@link CurrencyCode}
     */
    public Optional<Currency> find(CurrencyCode code) {
        Objects.requireNonNull(code, Validation.formatNullMessage("code"));
        return find(code.getCode());
    }

    /**
     * Finds a currency by its ISO code.
     *
     * @param iso the ISO 4217 currency code
     * @return an optional containing the matching currency
     * @throws NullPointerException if iso is {@code null}
     */
    public Optional<Currency> find(String iso) {
        Objects.requireNonNull(iso, Validation.formatNullMessage("iso"));
        var normalized = iso.toUpperCase(Locale.ROOT);
        return list.stream()
                .filter(c -> c.isoCode().equals(normalized))
                .findFirst();
    }

    /**
     * Returns {@code true} if the list is empty.
     *
     * @return {@code true} if this container contains no currencies; {@code false} otherwise
     */
    public boolean isEmpty() {
        return list.isEmpty();
    }

    /**
     * Returns all distinct quote currencies as {@link CurrencyCode}, filtering out unknown codes.
     *
     * @return an unmodifiable list of known currency codes
     */
    public List<CurrencyCode> knownCodes() {
        return list.stream()
                .map(Currency::isoCode)
                .distinct()
                .map(CurrencyCode::fromCode)
                .flatMap(Optional::stream)
                .toList();
    }

    /**
     * Returns all currency entries.
     *
     * @return an unmodifiable list of currencies
     */
    public List<Currency> list() {
        return list;
    }

    /**
     * Searches currencies by name substring.
     *
     * @param name the substring to match
     * @return the list of matching currencies if any
     * @throws NullPointerException if name is {@code null}
     */
    public List<Currency> searchByName(String name) {
        Objects.requireNonNull(name, Validation.formatNullMessage("name"));
        if (name.isEmpty()) {
            return List.of();
        }

        var n = name.toLowerCase(Locale.ROOT);
        return list.stream()
                .filter(c -> c.name().toLowerCase(Locale.ROOT).contains(n))
                .toList();
    }

    /**
     * Returns the number of currencies.
     *
     * @return the total count of currency elements in this container
     */
    public int size() {
        return list.size();
    }

    /**
     * Defines the scope of currencies.
     */
    public enum Scope {

        /**
         * The default.
         */
        DEFAULT,

        /**
         * Include legacy currencies as well.
         */
        ALL
    }
}