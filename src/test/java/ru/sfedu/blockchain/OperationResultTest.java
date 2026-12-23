package ru.sfedu.blockchain;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OperationResultTest {

    @Test
    public void testSuccess() {
        OperationResult<String> result = OperationResult.success("data");

        assertTrue(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.SUCCESS, result.getStatus());
        assertEquals("data", result.getData().get());
        assertEquals("Operation completed successfully", result.getMessage());
    }

    @Test
    public void testSuccessWithMessage() {
        OperationResult<Integer> result = OperationResult.success(1, "ok");

        assertEquals(OperationResult.ResultStatus.SUCCESS, result.getStatus());
        assertEquals("ok", result.getMessage());
    }

    @Test
    public void testSuccessWithNullData() {
        OperationResult<Void> result = OperationResult.success(null);

        assertTrue(result.isSuccess());
        assertFalse(result.getData().isPresent());
    }

    @Test
    public void testNotFound() {
        OperationResult<String> result = OperationResult.notFound("missing");

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.NOT_FOUND, result.getStatus());
        assertFalse(result.getData().isPresent());
        assertEquals("missing", result.getMessage());
    }

    @Test
    public void testError() {
        OperationResult<String> result = OperationResult.error("boom");

        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertEquals("boom", result.getMessage());
        assertFalse(result.getData().isPresent());
        assertFalse(result.isSuccess());
    }

    @Test
    public void testNullMessagesBecomeEmpty() {
        assertEquals("", OperationResult.success("data", null).getMessage());
        assertEquals("", OperationResult.notFound(null).getMessage());
        assertEquals("", OperationResult.error(null).getMessage());
    }

    @Test
    public void testToStringContainsFields() {
        OperationResult<String> result = OperationResult.success("payload", "done");

        String text = result.toString();

        assertTrue(text.contains("SUCCESS"));
        assertTrue(text.contains("done"));
        assertTrue(text.contains("payload"));
    }
}
