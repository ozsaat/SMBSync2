package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.*;

import com.sentaroh.jcifs.JcifsException;
import com.sentaroh.smbsync2.sync.DiagnosticPrivacy;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.SocketTimeoutException;
import net.lingala.zip4j.exception.ZipException;
import org.junit.Test;

public class DiagnosticPrivacyTest {
    private static final String USER = "SyntheticUser64";
    private static final String PASS = "SyntheticPass64";
    private static final String ZIP = "SyntheticZip64";
    private static final String ECHO = "smb://" + USER + ":" + PASS + "@server/\n" + ZIP;

    private static void privateText(String text) {
        for (String secret : new String[]{USER, PASS, ZIP}) assertFalse(text.contains(secret));
    }

    @Test public void startNeverDependsOnEditorSecurityPreferences() {
        RemoteAuthInfo auth = new RemoteAuthInfo();
        auth.smb_user_name = USER;
        auth.smb_user_password = PASS;
        for (boolean reset : new boolean[]{false, true}) {
            for (String hash : new String[]{"", "configured"}) {
                GlobalParameters gp = new GlobalParameters();
                gp.settingSecurityReinitSmbAccountPasswordValue = reset;
                gp.settingSecurityApplicationPasswordHashValue = hash;
                gp.settingDebugLevel = 3;
                SyncTaskUtil util = new SyncTaskUtil(null, null, null, null, gp, null);
                String line = util.logonStart("", "10.0.2.2", "445", auth);
                privateText(line);
                assertTrue(line.contains("Test logon started"));
                assertTrue(line.endsWith("user=????????"));
                assertEquals(USER, auth.smb_user_name);
                assertEquals(PASS, auth.smb_user_password);
            }
        }
        assertNull(DiagnosticPrivacy.user(null));
        assertEquals("", DiagnosticPrivacy.user(""));
        assertEquals("????????", DiagnosticPrivacy.user("a"));
    }

    @Test public void smbFailuresRetainStatusAndProtocolHintWithoutFreeText() {
        JcifsException denied = new JcifsException(new IOException(ECHO), 0xc000006d,
                new IOException(ECHO, new SocketTimeoutException(ECHO)));
        String message = DiagnosticPrivacy.failure(new IOException(ECHO, denied));
        privateText(message);
        assertTrue(message, message.contains("0xc000006d"));
        assertTrue(message, message.contains("SocketTimeoutException"));
        assertTrue(DiagnosticPrivacy.failure(new JcifsException(new IOException(ECHO), 0xc0000022, null))
                .contains("0xc0000022"));
        String protocol = DiagnosticPrivacy.failure(new JcifsException(
                ECHO + " This client is not compatible with the server " + ECHO));
        privateText(protocol);
        assertTrue(SyncTaskUtil.isJcifsErrorChangeProtocolRequired(protocol));
    }

    @Test public void zipAndUnexpectedErrorsExposeOnlyCategories() {
        String zip = DiagnosticPrivacy.failure(new ZipException(ECHO, ZipException.Type.WRONG_PASSWORD));
        privateText(zip);
        assertTrue(zip, zip.contains("WRONG_PASSWORD"));
        for (Throwable error : new Throwable[]{new MalformedURLException(ECHO),
                new IllegalArgumentException(ECHO), new IOException(ECHO), new JcifsException(ECHO)}) {
            error.addSuppressed(new IOException(ECHO));
            String message = DiagnosticPrivacy.failure(error);
            privateText(message);
            assertTrue(message.contains(error.getClass().getSimpleName()));
        }
    }
}
