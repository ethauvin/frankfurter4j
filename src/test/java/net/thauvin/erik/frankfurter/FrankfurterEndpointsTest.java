/*
 * FrankfurterEndpointsTest.java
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

package net.thauvin.erik.frankfurter;

import net.thauvin.erik.frankfurter.internal.JsonParsers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FrankfurterEndpointsTest {

    @Test
    @DisplayName("parses single rate JSON")
    void parsesSingleRate() {
        var json = """
                {
                  "date": "2024-01-01",
                  "base": "USD",
                  "quote": "EUR",
                  "rate": 0.92
                }
                """;

        var r = JsonParsers.parseSingleRate(json);

        assertEquals(LocalDate.parse("2024-01-01"), r.date());
        assertEquals("USD", r.base());
        assertEquals("EUR", r.quote());
        assertEquals(BigDecimal.valueOf(0.92), r.exchangeRate());
    }

    @Nested
    @DisplayName("parseError()")
    class ParseErrorTests {

        @Test
        @DisplayName("falls back to raw message on parse failure")
        void fallback() {
            var e = JsonParsers.parseError("not-json", 500);

            assertEquals(500, e.status());
            assertEquals("not-json", e.message());
        }

        @Test
        @DisplayName("parses valid error JSON")
        void parsesError() {
            var json = "{\"status\":400,\"message\":\"Bad request\"}";
            var e = JsonParsers.parseError(json, 400);

            assertEquals(400, e.status());
            assertEquals("Bad request", e.message());
        }
    }
}
