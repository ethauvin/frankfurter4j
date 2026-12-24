/*
 * ReadmeTest.java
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

import net.thauvin.erik.frankfurter.config.RateConfig;
import net.thauvin.erik.frankfurter.config.RatesConfig;
import net.thauvin.erik.frankfurter.models.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings({"PMD.AvoidDuplicateLiterals", "PMD.SystemPrintln"})
class ReadmeTest {

    @Test
    void allCurrencies() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var currencies = client.getAllCurrencies();

        var c = assertInstanceOf(Currencies.class, currencies);
        // Andorran Peseta ended in 2002
        assertTrue(c.find("ADP").isPresent());
    }

    @Test
    void currencies() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var currencies = client.getCurrencies();

        var c = assertInstanceOf(Currencies.class, currencies);
        assertFalse(c.isEmpty());

        var usd = c.find(CurrencyCode.USD);
        assertTrue(usd.isPresent());
        assertEquals("United States Dollar", usd.get().name());
    }

    @Test
    void currency() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var currency = client.getCurrency(CurrencyCode.EUR);

        var eur = assertInstanceOf(Currency.class, currency);
        assertEquals("Euro", eur.name());
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void currencyFormat() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var rate = client.getRate(CurrencyCode.USD, CurrencyCode.GBP);

        var r = assertInstanceOf(Rate.class, rate);
        var amount = BigDecimal.valueOf(12);
        var usd = CurrencyFormatter.format(amount, CurrencyCode.USD);
        var gbp = CurrencyFormatter.format(r.exchangeRate().multiply(amount), CurrencyCode.GBP);
        assertEquals("$12.00", usd);
        assertTrue(gbp.startsWith("£"));
    }

    @Test
    void error() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var rate = client.getRate("FOO", "BAR");

        var error = assertInstanceOf(ErrorResponse.class, rate);
        System.out.println(error.status() + ": " + error.message());
        assertEquals(422, error.status());
        assertEquals("invalid currency: FOO,BAR", error.message());
    }

    @Test
    void examples() throws IOException, InterruptedException {
        var client = new Frankfurter();

        var latestRates = client.getRates();
        var latest = assertInstanceOf(ExchangeRates.class, latestRates);

        var pound = latest.find(CurrencyCode.GBP); // or latest.find("GBP")
        pound.ifPresent(rate ->
                System.out.println("1 EUR: " + rate.exchangeRate() + " GBP"));
        assertTrue(pound.isPresent());
        assertTrue(pound.get().exchangeRate().signum() > 0);

        var rate = client.getRate(CurrencyCode.USD, CurrencyCode.EUR);
        var dollar = assertInstanceOf(Rate.class, rate);
        System.out.println("1 USD: " + dollar.exchangeRate() + " EUR");
        assertTrue(dollar.exchangeRate().signum() > 0);
    }

    @Test
    void filterByProvider() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var filtered = client.getRates(
                new RatesConfig.Builder()
                        .providers("ECB", "BAM")
                        .build()
        );

        var rates = assertInstanceOf(ExchangeRates.class, filtered);
        assertFalse(rates.isEmpty());
        assertTrue(rates.size() > 10);
    }

    @Test
    void filterByProviderWithDatasetKey() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var filtered = client.getRates(
                new RatesConfig.Builder()
                        .providers("NBP.B")
                        .base(CurrencyCode.PLN)
                        .quotes(CurrencyCode.ARS, CurrencyCode.NGN)
                        .build()
        );

        var rates = assertInstanceOf(ExchangeRates.class, filtered);
        assertFalse(rates.isEmpty());
        assertTrue(rates.find(CurrencyCode.ARS).isPresent());
        assertTrue(rates.find(CurrencyCode.NGN).isPresent());
    }

    @Test
    void grouping() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var group = client.getRates(
                new RatesConfig.Builder()
                        .from(LocalDate.of(2024, 1, 1))
                        .group(Group.MONTH)
                        .build()
        );

        var rates = assertInstanceOf(ExchangeRates.class, group);
        assertTrue(rates.size() > 50);
    }

    @Test
    void historicalRates() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var historicalRates = client.getRates(
                new RatesConfig.Builder()
                        .date(LocalDate.parse("1999-01-04"))
                        .build()
        );

        var rates = assertInstanceOf(ExchangeRates.class, historicalRates);
        assertTrue(rates.find(CurrencyCode.GBP).isPresent());
    }

    @Test
    void providerAttribution() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var filtered = client.getExpandedRates(
                new RatesConfig.Builder()
                        .providers("ECB", "BAM")
                        .build()
        );

        var rates = assertInstanceOf(ExchangeRates.class, filtered, "expanded rates result");

        var usd = rates.find(CurrencyCode.USD);
        assertTrue(usd.isPresent(), "USD rate");

        var providers = usd.get().providers();
        assertFalse(providers.isEmpty(), "USD providers");
        assertEquals(Set.of("ECB", "BAM"),
                providers.stream().map(ProviderRate::key).collect(Collectors.toSet()));

        for (var p : providers) {
            System.out.println(p.key() + ": " + p.rate());
            assertTrue(p.rate().compareTo(BigDecimal.ZERO) > 0, p.key() + " rate");
        }
    }

    @Test
    void providers() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var p = client.getProviders();

        var providers = assertInstanceOf(Providers.class, p);
        assertFalse(providers.isEmpty());
        assertTrue(providers.size() > 10);

        var ecb = providers.find("ECB");
        assertTrue(ecb.isPresent());
        assertEquals("European Central Bank", ecb.get().name());
        assertEquals("EU", ecb.get().countryCode());
        assertEquals("reference rate", ecb.get().rateType());
        assertEquals("EUR", ecb.get().pivotCurrency());
        assertEquals("daily", ecb.get().publishCadence());
        assertEquals("daily", ecb.get().frequency());
        assertNotNull(ecb.get().publishesMissed());
        assertFalse(ecb.get().currencies().isEmpty());
        assertNotNull(ecb.get().unknownCurrencies());
    }

    @Test
    void rate() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var rate = client.getRate(CurrencyCode.USD, CurrencyCode.EUR);

        var eur = assertInstanceOf(Rate.class, rate);
        assertTrue(eur.exchangeRate().signum() > 0);

        rate = client.getRate(
                new RateConfig.Builder()
                        .base(CurrencyCode.USD)
                        .quote(CurrencyCode.EUR)
                        .date(LocalDate.of(2026, 1, 1))
                        .build()
        );

        var dated = assertInstanceOf(Rate.class, rate);
        assertTrue(dated.exchangeRate().signum() > 0);

        rate = client.getRate(
                new RateConfig.Builder()
                        .base(CurrencyCode.USD)
                        .quote(CurrencyCode.EUR)
                        .providers("ECB")
                        .build()
        );

        var filtered = assertInstanceOf(Rate.class, rate);
        assertTrue(filtered.exchangeRate().signum() > 0);
    }

    @Test
    void rates() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var latestRates = client.getRates();

        var rates = assertInstanceOf(ExchangeRates.class, latestRates);
        var gbp = rates.find(CurrencyCode.GBP).orElse(null);
        assertNotNull(gbp);
    }

    @Test
    void ratesWithQuotes() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var latestResult = client.getRates(
                new RatesConfig.Builder()
                        .base(CurrencyCode.USD)
                        .quotes(CurrencyCode.EUR, CurrencyCode.GBP)
                        .build()
        );

        var latest = assertInstanceOf(ExchangeRates.class, latestResult);
        assertTrue(latest.find(CurrencyCode.GBP).isPresent());
        assertTrue(latest.find(CurrencyCode.EUR).isPresent());
        assertFalse(latest.find(CurrencyCode.USD).isPresent());
    }

    @Test
    void timeSeries() throws IOException, InterruptedException {
        var client = new Frankfurter();
        var timeSeries = client.getRates(
                new RatesConfig.Builder()
                        .from(LocalDate.parse("2024-01-01"))
                        .to(LocalDate.parse("2024-01-10"))
                        .quotes(CurrencyCode.USD)
                        .build()
        );

        var rates = assertInstanceOf(ExchangeRates.class, timeSeries);
        assertFalse(rates.isEmpty());
        assertTrue(rates.size() > 5);
    }
}
