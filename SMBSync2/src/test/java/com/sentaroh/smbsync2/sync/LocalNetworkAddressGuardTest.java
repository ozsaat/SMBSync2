package com.sentaroh.smbsync2.sync;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.net.InetAddress;
import java.net.UnknownHostException;

import org.junit.Test;

public class LocalNetworkAddressGuardTest {

    private static LocalNetworkAddressGuard.HostResolver resolver(final InetAddress... addresses) {
        return new LocalNetworkAddressGuard.HostResolver() {
            @Override
            public InetAddress[] resolve(String host) {
                return addresses;
            }
        };
    }

    private static InetAddress addr(String literal) throws Exception {
        return InetAddress.getByName(literal);
    }

    @Test
    public void acceptsLoopbackPrivateLinkLocalAndUla() {
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("127.0.0.1"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("10.0.0.5"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("172.16.0.5"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("172.31.255.254"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("192.168.1.20"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("169.254.1.2"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("::1"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("fe80::1"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("fd00::1"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("fc00::1"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("fe80::1%wlan0"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("[fd12:3456::1]"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("0.0.0.0"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("::ffff:192.168.1.5"));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("localhost"));
    }

    @Test
    public void rejectsPublicAndMalformedLiterals() {
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("8.8.8.8"));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("172.15.0.1"));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("172.32.0.1"));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("192.169.0.1"));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("100.64.0.1"));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("224.0.0.1"));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("2001:4860:4860::8888"));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("::ffff:8.8.8.8"));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("fe80:::1"));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("999.1.1.1"));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("1.2.3"));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed(""));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed(null));
    }

    @Test
    public void hostnameAnswersMustAllBeLocal() throws Exception {
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("nas",
                resolver(addr("192.168.1.5"))));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("nas",
                resolver(addr("fd00::5"))));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("nas",
                resolver(addr("8.8.8.8"))));
        assertFalse(LocalNetworkAddressGuard.isHostAllowed("nas",
                resolver(addr("192.168.1.5"), addr("8.8.8.8"))));
    }

    @Test
    public void acceptsUnknownHostnameForNetbiosAndLocalResolution() {
        LocalNetworkAddressGuard.HostResolver unresolved = new LocalNetworkAddressGuard.HostResolver() {
            @Override
            public InetAddress[] resolve(String host) throws UnknownHostException {
                throw new UnknownHostException(host);
            }
        };
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("nas", unresolved));
        assertTrue(LocalNetworkAddressGuard.isHostAllowed("definitely-not-resolvable.invalid"));
    }

    @Test
    public void parsesSmbUrlsAndRejectsPublicHosts() {
        assertTrue(LocalNetworkAddressGuard.isSmbUrlAllowed("smb://192.168.1.5/share"));
        assertTrue(LocalNetworkAddressGuard.isSmbUrlAllowed("SMB://192.168.1.5:445/share"));
        assertTrue(LocalNetworkAddressGuard.isSmbUrlAllowed("smb://nas/share/dir"));
        assertTrue(LocalNetworkAddressGuard.isSmbUrlAllowed("smb://[fd00::5]:445/share"));
        assertTrue(LocalNetworkAddressGuard.isSmbUrlAllowed("smb://[fe80::1%25wlan0]/share"));
        assertTrue(LocalNetworkAddressGuard.isSmbUrlAllowed("smb://user:pass@192.168.1.5/share"));
        assertFalse(LocalNetworkAddressGuard.isSmbUrlAllowed("smb://8.8.8.8/share"));
        assertFalse(LocalNetworkAddressGuard.isSmbUrlAllowed("smb://[2001:4860:4860::8888]/share"));
        assertFalse(LocalNetworkAddressGuard.isSmbUrlAllowed("smb://[fd00::5/share"));
        assertFalse(LocalNetworkAddressGuard.isSmbUrlAllowed("http://192.168.1.5/share"));
        assertFalse(LocalNetworkAddressGuard.isSmbUrlAllowed("notaurl"));
    }
}
