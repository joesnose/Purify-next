package com.android.purify;
import org.junit.Test;
import static org.junit.Assert.*;
import java.nio.charset.StandardCharsets;
public class PurifyTest {
 @Test public void replacesHost(){byte[] data="mobileads.google.com".getBytes(StandardCharsets.US_ASCII);assertEquals(1,Purify.replace(data));assertEquals("aaaaaaaaaaaaaaaaaaaa",new String(data,StandardCharsets.US_ASCII));}
}
