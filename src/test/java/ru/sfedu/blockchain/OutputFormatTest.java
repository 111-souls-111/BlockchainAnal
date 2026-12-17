package ru.sfedu.blockchain;

import org.junit.Test;
import ru.sfedu.blockchain.cli.CliUsageException;
import ru.sfedu.blockchain.cli.OutputFormat;

import static org.junit.Assert.assertEquals;

public class OutputFormatTest {

    @Test
    public void testParsePositive() {
        assertEquals(OutputFormat.TABLE, OutputFormat.parse("table"));
        assertEquals(OutputFormat.TABLE, OutputFormat.parse("TABLE"));
        assertEquals(OutputFormat.TABLE, OutputFormat.parse(" table "));
        assertEquals(OutputFormat.TABLE, OutputFormat.parse(null));
        assertEquals(OutputFormat.TABLE, OutputFormat.parse(""));
        assertEquals(OutputFormat.JSON, OutputFormat.parse("json"));
        assertEquals(OutputFormat.JSON, OutputFormat.parse("Json"));
    }

    @Test(expected = CliUsageException.class)
    public void testParseUnknownFormatNegative() {
        OutputFormat.parse("yaml");
    }
}
