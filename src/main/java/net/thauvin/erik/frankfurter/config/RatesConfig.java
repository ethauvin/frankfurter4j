/*
 * RatesConfig.java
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

package net.thauvin.erik.frankfurter.config;

import com.uwyn.urlencoder.UrlEncoder;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import net.thauvin.erik.frankfurter.internal.Validation;
import net.thauvin.erik.frankfurter.models.CurrencyCode;
import net.thauvin.erik.frankfurter.models.Group;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Immutable configuration for constructing Frankfurter {@code /rates} queries.
 *
 * <p>Use {@code new RatesConfig.Builder()} to create instances. All parameters are optional.</p>
 *
 * @author <a href="https://erik.thauvin.net/">Erik C. Thauvin</a>
 * @apiNote This class is thread-safe. All state is immutable.
 * @since 1.0
 */
@NullMarked
@SuppressWarnings("EXS_EXCEPTION_SOFTENING_NO_CONSTRAINTS")
public final class RatesConfig {

    private final Map<String, String> params;

    private RatesConfig(Map<String, String> params) {
        this.params = params; // already unmodifiable from Map.copyOf
    }

    /**
     * Returns a hash code value for this configuration.
     *
     * <p>The hash code is computed from the parameters map. It is consistent with
     * {@link #equals(Object)}: equal objects have equal hash codes.</p>
     *
     * @return a hash code value for this object
     */
    @Override
    public int hashCode() {
        return params.hashCode();
    }

    /**
     * Compares this configuration to the specified object for equality.
     *
     * <p>Two {@code RatesConfig} instances are equal if they have the same parameters.</p>
     *
     * @param o the object to compare with
     * @return {@code true} if the objects are equal, {@code false} otherwise
     */
    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof RatesConfig that && params.equals(that.params);
    }

    @Override
    public String toString() {
        return "RatesConfig" + params;
    }

    /**
     * Applies this configuration to the given base URI.
     *
     * <p>Constructs a URI for the {@code /rates} endpoint with optional query parameters.</p>
     *
     * @param baseUri the base API endpoint, e.g. {@code https://api.frankfurter.app/}
     * @return a new URI with the query parameters appended
     * @throws NullPointerException     if {@code baseUri} is {@code null}
     * @throws IllegalArgumentException if the URI cannot be built
     */
    @SuppressFBWarnings("EXS_EXCEPTION_SOFTENING_NO_CONSTRAINTS")
    public URI applyTo(URI baseUri) {
        Objects.requireNonNull(baseUri, Validation.formatNullMessage("baseUri"));

        if (params.isEmpty()) {
            return baseUri;
        }

        var sb = new StringBuilder();
        var query = baseUri.getRawQuery();
        var first = query == null || query.isEmpty();

        if (!first) {
            sb.append(query);
        }

        for (var e : params.entrySet()) {
            if (!first) {
                sb.append('&');
            }
            first = false;

            sb.append(UrlEncoder.encode(e.getKey()))
                    .append('=')
                    .append(e.getValue()); // values already encoded in build()
        }

        var uri = new StringBuilder();

        if (baseUri.getScheme() != null) {
            uri.append(baseUri.getScheme()).append(':');
        }
        if (baseUri.getRawAuthority() != null) {
            uri.append("//").append(baseUri.getRawAuthority());
        }
        if (baseUri.getRawPath() != null) {
            uri.append(baseUri.getRawPath());
        }

        uri.append('?').append(sb);

        if (baseUri.getRawFragment() != null) {
            uri.append('#').append(baseUri.getRawFragment());
        }

        try {
            return new URI(uri.toString());
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Failed to build URI for RatesConfig", e);
        }
    }

    /**
     * Builder for creating {@link RatesConfig} instances.
     *
     * <p>All setter methods return {@code this} for method chaining. Call {@link #build()}
     * to create the immutable configuration.</p>
     */
    public static final class Builder {

        private static final String PARAM_NAME_QUOTES = "quotes";

        private @Nullable String base;
        private @Nullable LocalDate date;
        private @Nullable LocalDate from;
        private @Nullable Group group;
        private String[] providers = new String[0];
        private String[] quotes = new String[0];
        private @Nullable LocalDate to;

        /**
         * Sets the base currency. Optional.
         *
         * <p>If not set, the Frankfurter API defaults to {@code EUR}.</p>
         *
         * @param base the base currency
         * @return this builder
         * @throws NullPointerException if {@code base} is {@code null}
         */
        public Builder base(CurrencyCode base) {
            this.base = Objects.requireNonNull(base, Validation.formatNullMessage("base")).getCode();
            return this;
        }

        /**
         * Sets the base currency. Optional.
         *
         * <p>If not set, the Frankfurter API defaults to {@code EUR}.</p>
         *
         * @param base 3-letter ISO 4217 currency code, e.g. "USD"
         * @return this builder
         * @throws NullPointerException     if {@code base} is {@code null}
         * @throws IllegalArgumentException if blank or not 3 letters
         */
        public Builder base(String base) {
            this.base = Validation.requireIsoCurrency("base", base);
            return this;
        }

        /**
         * Builds and returns an immutable configuration.
         *
         * @return the immutable config
         * @throws IllegalArgumentException if date is combined with from/to,
         *                                  or if to is before from
         * @throws IllegalStateException    if group is set without a date or date range
         */
        public RatesConfig build() {
            if (date != null && (from != null || to != null)) {
                throw new IllegalArgumentException("date is mutually exclusive with from and to");
            }
            if (from != null && to != null && to.isBefore(from)) {
                throw new IllegalArgumentException("to must be on or after from");
            }
            if (group != null && from == null && to == null && date == null) {
                throw new IllegalStateException("group requires a date or date range");
            }

            var params = new LinkedHashMap<String, String>();

            if (base != null) {
                params.put("base", base); // ISO codes are URL-safe, no encode needed
            }
            if (quotes.length > 0) {
                // Encode each quote, then join with literal comma
                var encodedQuotes = Arrays.stream(quotes)
                        .map(UrlEncoder::encode)
                        .collect(Collectors.joining(","));
                params.put(PARAM_NAME_QUOTES, encodedQuotes);
            }
            if (date != null) {
                params.put("date", date.toString()); // yyyy-MM-dd is URL-safe
            }
            if (from != null) {
                params.put("from", from.toString()); // yyyy-MM-dd is URL-safe
            }
            if (to != null) {
                params.put("to", to.toString()); // yyyy-MM-dd is URL-safe
            }
            if (group != null) {
                params.put("group", group.value()); // enum values are URL-safe
            }
            if (providers.length > 0) {
                // Encode each provider, then join with literal comma
                var encodedProviders = Arrays.stream(providers)
                        .map(UrlEncoder::encode)
                        .collect(Collectors.joining(","));
                params.put("providers", encodedProviders);
            }

            return new RatesConfig(Map.copyOf(params));
        }

        /**
         * Sets a single date for the rate query.
         *
         * @param date the date to query, must not be before 1994-01-04
         * @return this builder
         * @throws NullPointerException     if {@code date} is {@code null}
         * @throws IllegalArgumentException if date is earlier than the minimum supported
         */
        public Builder date(LocalDate date) {
            this.date = Validation.requireSupportedDate("date", date);
            return this;
        }

        /**
         * Sets the start of a date range query.
         *
         * @param from the start date, must not be before 1994-01-04
         * @return this builder
         * @throws NullPointerException     if {@code from} is {@code null}
         * @throws IllegalArgumentException if date is earlier than the minimum supported
         */
        public Builder from(LocalDate from) {
            this.from = Validation.requireSupportedDate("from", from);
            return this;
        }

        /**
         * Sets the grouping period.
         *
         * @param group the grouping, e.g. DAY, MONTH, YEAR
         * @return this builder
         * @throws NullPointerException if {@code group} is {@code null}
         */
        public Builder group(Group group) {
            this.group = Objects.requireNonNull(group, Validation.formatNullMessage("group"));
            return this;
        }

        /**
         * Sets one or more providers.
         *
         * <p>Blank entries are ignored. Duplicates are removed.</p>
         *
         * @param providers provider IDs, e.g. "ECB", "BANXICO"
         * @return this builder
         * @throws NullPointerException if array or any element is {@code null}
         */
        public Builder providers(String... providers) {
            this.providers = Validation.requireNonBlankDistinct("providers", providers);
            return this;
        }

        /**
         * Sets one or more quote currencies.
         *
         * <p>Blank entries are ignored. Duplicates are removed.</p>
         *
         * @param quotes 3-letter ISO 4217 currency codes, e.g. "USD", "GBP"
         * @return this builder
         * @throws NullPointerException     if array or any element is {@code null}
         * @throws IllegalArgumentException if any quote is not 3 letters
         */
        public Builder quotes(String... quotes) {
            this.quotes = Validation.requireIsoCurrencyArray(PARAM_NAME_QUOTES, quotes);
            return this;
        }

        /**
         * Sets one or more quote currencies.
         *
         * <p>Blank entries are ignored. Duplicates are removed.</p>
         *
         * @param quotes the quote currencies
         * @return this builder
         * @throws NullPointerException if array or any element is {@code null}
         */
        public Builder quotes(CurrencyCode... quotes) {
            this.quotes = Arrays.stream(quotes)
                    .map(Objects::requireNonNull)
                    .map(CurrencyCode::getCode)
                    .toArray(String[]::new);
            this.quotes = Validation.requireIsoCurrencyArray(PARAM_NAME_QUOTES, this.quotes);
            return this;
        }

        /**
         * Sets the end of a date range query.
         *
         * @param to the end date, must not be before 1994-01-04
         * @return this builder
         * @throws NullPointerException     if {@code to} is {@code null}
         * @throws IllegalArgumentException if date is earlier than the minimum supported
         */
        public Builder to(LocalDate to) {
            this.to = Validation.requireSupportedDate("to", to);
            return this;
        }
    }
}