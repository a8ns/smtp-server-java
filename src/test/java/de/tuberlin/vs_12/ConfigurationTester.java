package de.tuberlin.vs_12;

import org.junit.Test;
import static org.junit.Assert.*;

public class ConfigurationTester {

    @Test
    public void testAddressValidator() {
        assertEquals(Configuration.isValidEmailAddress("abc@def.edu"), true);
        assertEquals(Configuration.isValidEmailAddress("abc@aaa.def.edu"), true);
        assertEquals(Configuration.isValidEmailAddress("45353@def.edu"), true);
        assertEquals(Configuration.isValidEmailAddress("@def.edu"), false);
        assertEquals(Configuration.isValidEmailAddress("test@invalid"), false);
        assertEquals(Configuration.isValidEmailAddress("test@invalid.aaaaa.aaaa"), false);
        assertEquals(Configuration.isValidEmailAddress("aaa@aaa.a"), false);
        assertEquals(Configuration.isValidEmailAddress("aaa.aa"), false);
        assertEquals(Configuration.isValidEmailAddress("aaa@.a"), false);
        assertEquals(Configuration.isValidEmailAddress("aaa.a@"), false);
    }

    @Test
    public void testValidRecipient() {
        assertEquals(Configuration.isValidRecipient("abc@def.edu"), true);
        assertEquals(Configuration.isValidRecipient("ghi@jkl.com"), true);
        assertEquals(Configuration.isValidRecipient("nmo@pqr.gov"), true);
        assertEquals(Configuration.isValidRecipient("stu@vwx.de"), true);
        assertEquals(Configuration.isValidRecipient("aaa@aaa.aa"), false);
        assertEquals(Configuration.isValidRecipient("abc@def.ed"), false);
        assertEquals(Configuration.isValidRecipient("bc@def.edu"), false);
    }
}
