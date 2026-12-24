package ru.sfedu.blockchain;

import org.junit.Test;
import ru.sfedu.blockchain.cli.CliArguments;
import ru.sfedu.blockchain.cli.CliUsageException;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CliArgumentsTest {

    @Test
    public void testParseOptionsAndPositionals() {
        CliArguments arguments = CliArguments.parse(new String[]{
                "--provider", "csv", "-c", "create", "--args", "a=1",
                "--arg", "b=2", "extra"});

        assertEquals("csv", arguments.require("provider"));
        assertEquals("create", arguments.optional("command").get());
        assertEquals(Arrays.asList("a=1"), arguments.values("args"));
        assertEquals(Arrays.asList("b=2"), arguments.values("arg"));
        assertEquals(Arrays.asList("extra"), arguments.positionals());
    }

    @Test
    public void testParseFlagsAndAliases() {
        CliArguments arguments = CliArguments.parse(new String[]{
                "--help", "-v", "--verbose", "-p=csv", "--follow=false",
                "-f", "json"});

        assertTrue(arguments.flag("help"));
        assertTrue(arguments.flag("verbose"));
        assertFalse(arguments.flag("follow"));
        assertEquals("csv", arguments.optional("provider").get());
        assertEquals("json", arguments.optional("format").get());
    }

    @Test
    public void testParseHistoryOptions() {
        CliArguments arguments = CliArguments.parse(new String[]{
                "--provider", "history", "--command", "list",
                "--history", "--actor", "alice", "--status", "SUCCESS"});

        assertTrue(arguments.flag("history"));
        assertEquals("alice", arguments.optional("actor").get());
        assertEquals("SUCCESS", arguments.optional("status").get());
    }

    @Test
    public void testParseDetectFlag() {
        CliArguments arguments = CliArguments.parse(new String[]{
                "--provider", "service", "--command", "anomalies", "--detect"});

        assertTrue(arguments.has("detect"));
        assertTrue(arguments.flag("detect"));
    }

    @Test(expected = CliUsageException.class)
    public void testParseUnknownOption() {
        CliArguments.parse(new String[]{"--unknown", "value"});
    }

    @Test(expected = CliUsageException.class)
    public void testParseEmptyOption() {
        CliArguments.parse(new String[]{"--"});
    }

    @Test(expected = CliUsageException.class)
    public void testRequireMissingOption() {
        CliArguments.parse(new String[]{"--provider", "csv"}).require("entity");
    }

    @Test(expected = CliUsageException.class)
    public void testRequireLongInvalidValue() {
        CliArguments.parse(new String[]{"--id", "abc"}).requireLong("id");
    }

    @Test(expected = CliUsageException.class)
    public void testRequirePositiveIntZero() {
        CliArguments.parse(new String[]{"--top", "0"}).requirePositiveInt("top");
    }

    @Test
    public void testHasAndOptionalLongPositive() {
        CliArguments arguments = CliArguments.parse(new String[]{
                "--from", "19000000", "--help", "--verbose=false"});

        assertTrue(arguments.has("from"));
        assertFalse(arguments.has("to"));
        assertEquals(19000000L, arguments.optionalLong("from").getAsLong());
        assertFalse(arguments.optionalLong("to").isPresent());
        assertTrue(arguments.flag("help"));
        assertFalse(arguments.flag("verbose"));
    }

    @Test
    public void testOptionalLongInvalidNegative() {
        CliArguments arguments = CliArguments.parse(new String[]{"--id", "not-number"});

        try {
            arguments.optionalLong("id");
            throw new AssertionError("Expected CliUsageException for optionalLong");
        } catch (CliUsageException expected) {
            assertTrue(expected.getMessage().contains("must be an integer"));
        }
    }

    @Test
    public void testOptionalAliasFallsBack() {
        CliArguments arguments = CliArguments.parse(new String[]{"--number", "42"});

        assertEquals("42", arguments.optional("missing", "number").get());
        assertFalse(arguments.optional("missing", "other").isPresent());
    }
}
