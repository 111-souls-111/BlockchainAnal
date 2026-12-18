package ru.sfedu.blockchain;

import org.junit.Test;
import ru.sfedu.blockchain.cli.CliProvider;
import ru.sfedu.blockchain.cli.CliUsageException;

import static org.junit.Assert.assertEquals;

public class CliProviderTest {

    @Test
    public void testParseAllProviders() {
        assertEquals(CliProvider.CSV, CliProvider.parse("csv"));
        assertEquals(CliProvider.XML, CliProvider.parse("XML"));
        assertEquals(CliProvider.DB, CliProvider.parse("db"));
        assertEquals(CliProvider.DB, CliProvider.parse("postgres"));
        assertEquals(CliProvider.DB, CliProvider.parse("h2"));
        assertEquals(CliProvider.ETH, CliProvider.parse("ethereum"));
        assertEquals(CliProvider.SERVICE, CliProvider.parse("blockchain"));
        assertEquals(CliProvider.HISTORY, CliProvider.parse("mongo"));
        assertEquals(CliProvider.HISTORY, CliProvider.parse(" History "));
    }

    @Test(expected = CliUsageException.class)
    public void testParseNullNegative() {
        CliProvider.parse(null);
    }

    @Test(expected = CliUsageException.class)
    public void testParseBlankNegative() {
        CliProvider.parse("  ");
    }

    @Test(expected = CliUsageException.class)
    public void testParseUnknownNegative() {
        CliProvider.parse("unknown");
    }
}
