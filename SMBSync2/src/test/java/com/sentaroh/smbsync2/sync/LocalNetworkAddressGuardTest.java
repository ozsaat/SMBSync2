package com.sentaroh.smbsync2.sync;

import static org.junit.Assert.*;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.sentaroh.jcifs.JcifsAuth;
import com.sentaroh.android.SMBSync2.CommonUtilities;

import jcifs.CIFSContext;
import jcifs.SmbTransportPool;
import jcifs.context.CIFSContextWrapper;
import jcifs.smb.SmbFile;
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
        assertTrue(allowed("127.0.0.1"));
        assertTrue(allowed("10.0.0.5"));
        assertTrue(allowed("172.16.0.5"));
        assertTrue(allowed("172.31.255.254"));
        assertTrue(allowed("192.168.1.20"));
        assertTrue(allowed("169.254.1.2"));
        assertTrue(allowed("::1"));
        assertTrue(allowed("fe80::1"));
        assertTrue(allowed("fd00::1"));
        assertTrue(allowed("fc00::1"));
        assertTrue(allowed("fe80::1%wlan0"));
        assertTrue(allowed("[fd12:3456::1]"));
        assertTrue(allowed("0.0.0.0"));
        assertTrue(allowed("::ffff:192.168.1.5"));
        assertTrue(allowed("localhost"));
    }

    @Test
    public void rejectsPublicAndMalformedLiterals() {
        assertFalse(allowed("8.8.8.8"));
        assertFalse(allowed("172.15.0.1"));
        assertFalse(allowed("172.32.0.1"));
        assertFalse(allowed("192.169.0.1"));
        assertFalse(allowed("100.64.0.1"));
        assertFalse(allowed("224.0.0.1"));
        assertFalse(allowed("2001:4860:4860::8888"));
        assertFalse(allowed("::ffff:8.8.8.8"));
        assertFalse(allowed("fe80:::1"));
        assertFalse(allowed("999.1.1.1"));
        assertFalse(allowed("1.2.3"));
        assertFalse(allowed(""));
        assertFalse(allowed(null));
    }

    @Test
    public void hostnameAnswersMustAllBeLocal() throws Exception {
        assertTrue(allowed("nas",
                resolver(addr("192.168.1.5"))));
        assertTrue(allowed("nas",
                resolver(addr("fd00::5"))));
        assertFalse(allowed("nas",
                resolver(addr("8.8.8.8"))));
        assertFalse(allowed("nas",
                resolver(addr("192.168.1.5"), addr("8.8.8.8"))));
    }

    @Test
    public void unresolvedIsNotAuthorization() {
        LocalNetworkAddressGuard.HostResolver unresolved = new LocalNetworkAddressGuard.HostResolver() {
            @Override
            public InetAddress[] resolve(String host) throws UnknownHostException {
                throw new UnknownHostException(host);
            }
        };
        assertFalse(allowed("nas", unresolved));
        assertFalse(allowed("nas", resolver()));
    }

    @Test
    public void parsesSmbUrlsAndRejectsPublicHosts() {
        assertTrue(allowedUrl("smb://192.168.1.5/share"));
        assertTrue(allowedUrl("SMB://192.168.1.5:445/share"));
        assertFalse(allowedUrl("smb://nas/share/dir"));
        assertTrue(allowedUrl("smb://[fd00::5]:445/share"));
        assertTrue(allowedUrl("smb://[fe80::1%25wlan0]/share"));
        assertFalse(allowedUrl("smb://user:pass@192.168.1.5/share"));
        assertFalse(allowedUrl("smb://8.8.8.8/share"));
        assertFalse(allowedUrl("smb://[2001:4860:4860::8888]/share"));
        assertFalse(allowedUrl("smb://[fd00::5/share"));
        assertFalse(allowedUrl("http://192.168.1.5/share"));
        assertFalse(allowedUrl("notaurl"));
        for (String tail : new String[]{":", ":0", ":65536", ":445:22", ":445@nas", "/?address=8.8.8.8",
                "/share/?server=example", "/share#x", "/foo\\bar"}) {
            assertFalse(tail, allowedUrl("smb://192.168.1.5" + tail));
        }
    }

    private final List<InetSocketAddress> probes = new ArrayList<>();
    private final LocalNetworkAddressGuard.HostResolver unknown = host -> { throw new UnknownHostException(); };

    private LocalNetworkAddressGuard guard(LocalNetworkAddressGuard.HostResolver dns,
                                           LocalNetworkAddressGuard.HostResolver fallback) {
        return new LocalNetworkAddressGuard(dns, fallback, probes::add);
    }

    private boolean allowedUrl(String url) {
        return LocalNetworkAddressGuard.parseUrl(url) != null;
    }

    private boolean allowed(String host) {
        return LocalNetworkAddressGuard.LAN.select(host, "") != null;
    }

    private boolean allowed(String host, LocalNetworkAddressGuard.HostResolver dns) {
        return guard(dns, unknown).select(host, "") != null;
    }

    @Test
    public void onlyUnknownNamesMayFallBackAndAllAnswersMustPassBeforeAnyProbe() throws Exception {
        InetAddress local = addr("192.168.0.5"), outside = addr("203.0.113.4");
        for (LocalNetworkAddressGuard.HostResolver bad : new LocalNetworkAddressGuard.HostResolver[]{
                resolver(outside), resolver(local, outside), resolver(outside, local),
                resolver(local, null), resolver(), resolver((InetAddress[]) null)}) {
            assertNull(guard(bad, resolver(local)).reachable("nas", "", 445, 139));
            assertNull(guard(unknown, bad).reachable("nas", "", 139, 445));
        }
        assertNull(guard(unknown, unknown).reachable("nas", "", 445));
        assertTrue(probes.isEmpty());
        LocalNetworkAddressGuard.Endpoint endpoint = guard(unknown, resolver(local, addr("fd00::1")))
                .reachable("nas", "15465", 445, 139);
        assertEquals("smb://192.168.0.5:15465", endpoint.url);
        assertEquals(1, probes.size());
        assertEquals(new InetSocketAddress(local, 15465), probes.get(0));
    }

    @Test
    public void changedAnswerCannotRedirectProbeOrActualJcifsLocator() throws Exception {
        AtomicInteger lookups = new AtomicInteger();
        InetAddress local = addr("10.1.2.3"), outside = addr("203.0.113.2");
        LocalNetworkAddressGuard lan = guard(host -> new InetAddress[]{
                lookups.incrementAndGet() == 1 ? local : outside}, unknown);
        LocalNetworkAddressGuard.Endpoint selected = lan.reachable("nas", "", 445, 139);
        JcifsAuth auth = LocalSmb.auth(5, null, null, null, true, false, "12345");
        for (String path : new String[]{"", "/", "/share/dir/"}) {
            assertEquals(local, LocalSmb.file(selected.url + path, auth).getSmb214File()
                    .getLocator().getAddress().toInetAddress());
        }
        assertEquals(1, lookups.get());
        assertNull(lan.reachable("nas", "", 445));
        assertEquals(1, probes.size());
        assertEquals(new InetSocketAddress(local, 445), probes.get(0));
    }

    @Test
    public void malformedInputNeverEntersResolutionOrTransport() throws Exception {
        LocalNetworkAddressGuard.HostResolver fail = host -> { throw new AssertionError(host); };
        LocalNetworkAddressGuard lan = guard(fail, fail);
        for (String host : new String[]{"", " ", "nas/share", "nas@local", "nas?server=x", "nas:445",
                "[nas]", "nas%", "a..b", "1234", "1.2.3", "1.2.3.256", "[::1]junk", "fe80::1%",
                "fe80::1%a%b", "[fe80::1%a/]", "fd00::1%bad", "::ffff:203.0.113.1"}) {
            assertNull(host, lan.reachable(host, "", 445));
        }
        for (String port : new String[]{"-1", "0", "65536", "445?address=x", "+445", "445:139"}) {
            assertNull(port, lan.reachable("nas", port, 445));
        }
        assertTrue(probes.isEmpty());
    }

    @Test
    public void linkLocalScopeSurvivesPinningAndLiteralNeverUsesNameFallback() throws Exception {
        LocalNetworkAddressGuard lan = guard(unknown, unknown);
        assertTrue(lan.select("fe80::1", "").url.endsWith("%wlan0]"));
        assertTrue(lan.select("[fe80::1%eth0]", "445").url.endsWith("%eth0]:445"));
        LocalNetworkAddressGuard.Endpoint scoped = lan.reachable("fe80::1%7", "", 445);
        assertTrue(scoped.url.endsWith("%7]"));
        assertEquals(7, ((Inet6Address) probes.get(0).getAddress()).getScopeId());
        InetAddress actual = LocalSmb.file(scoped.url + "/share/", LocalSmb.auth(5, null, null, null, true, false, null))
                .getSmb214File().getLocator().getAddress().toInetAddress();
        assertEquals(7, ((Inet6Address) actual).getScopeId());
        assertEquals("smb://192.168.1.5", lan.select("::ffff:192.168.1.5", "").url);
        assertEquals(addr("::1"), LocalSmb.file(lan.select("::1", "").url + "/share/",
                LocalSmb.auth(5, null, null, null, true, false, null))
                .getSmb214File().getLocator().getAddress().toInetAddress());
    }

    @Test
    public void finalFileGateRejectsUnpinnedHostsOverridesAndReferralEnabledContexts() throws Exception {
        JcifsAuth auth = LocalSmb.auth(5, null, null, null, true, false, null);
        for (String url : new String[]{"smb://nas/share", "smb://203.0.113.1/",
                "smb://10.0.0.2/share/?address=203.0.113.1", "smb://10.0.0.2/share/?server=nas"}) {
            assertThrows(java.net.MalformedURLException.class, () -> LocalSmb.file(url, auth));
        }
        assertThrows(java.net.MalformedURLException.class, () -> LocalSmb.file("smb://10.0.0.2/share",
                new JcifsAuth(5, null, null, null)));
    }

    @Test
    public void scanOnlyProbesCanonicalLocalIpv4AndKeepsPortOrder() {
        LocalNetworkAddressGuard.HostResolver fail = host -> { throw new AssertionError(host); };
        LocalNetworkAddressGuard lan = new LocalNetworkAddressGuard(fail, fail, address -> {
            probes.add(address);
            return address.getPort() == 139;
        });
        for (String host : new String[]{"nas", "10.0.0.1:445", "203.0.113.1", "010.0.0.1", "10.2.1.257"}) {
            assertNull(lan.scanTarget(host, ""));
        }
        assertTrue(probes.isEmpty());
        assertEquals("10.0.0.1", lan.scanTarget("10.0.0.1", "").host);
        assertEquals(2, probes.size());
        assertEquals(445, probes.get(0).getPort());
        assertEquals(139, probes.get(1).getPort());
    }

    @Test
    public void editorClassifiesLiteralsWithoutResolvingServerNames() {
        assertFalse(CommonUtilities.isIpAddressV4("localhost"));
        assertFalse(CommonUtilities.isIpAddressV6("localhost"));
        assertTrue(CommonUtilities.isIpAddressV4("192.168.2.2"));
        assertTrue(CommonUtilities.isIpAddressV6("fd00::2"));
    }

    @Test
    public void connectPassesOnlyPinnedLiteralToJcifsTransportPool() throws Exception {
        LocalNetworkAddressGuard lan = guard(unknown, resolver(addr("192.168.0.6")));
        LocalNetworkAddressGuard.Endpoint endpoint = lan.select("nas", "15465");
        JcifsAuth auth = LocalSmb.auth(5, null, null, null, true, true, null);
        String path = LocalSmb.file(endpoint.url + "/share/", auth).getPath();
        try (SmbFile file = new SmbFile(path, recording(auth.getSmb214Auth()))) {
            assertThrows(StopBeforeSocket.class, file::connect);
        }
        assertEquals(java.util.Collections.singletonList("192.168.0.6:15465"), calls);
    }

    @Test
    public void scanUsesCheckedCustomPortForProbeAndDialectListing() throws Exception {
        LocalNetworkAddressGuard lan = guard(unknown, unknown);
        LocalNetworkAddressGuard.Endpoint endpoint = lan.scanTarget("192.168.0.6", "15465");
        assertEquals(java.util.Collections.singletonList(new InetSocketAddress(addr("192.168.0.6"), 15465)), probes);
        CIFSContext context = new jcifs.context.BaseContext(LocalSmb.scanConfig("SMB300", "SMB311"));
        assertThrows(StopBeforeSocket.class, () -> LocalSmb.scan(endpoint, recording(context)));
        assertEquals(java.util.Collections.singletonList("192.168.0.6:15465"), calls);
    }

    @Test
    public void shareRpcCannotLoseThePortOrChangeServers() throws Exception {
        LocalNetworkAddressGuard.Endpoint endpoint = guard(unknown, unknown).select("192.168.0.6", "15465");
        CIFSContext context = new ShareContext(recording(LocalSmb.auth(5, null, null, null, true, false, null)
                .getSmb214Auth()), endpoint);
        assertThrows(java.io.IOException.class, () -> context.getTransportPool()
                .getSmbTransport(context, "203.0.113.1", 445, false, true));
        assertTrue(calls.isEmpty());
        assertThrows(StopBeforeSocket.class, () -> context.getTransportPool()
                .getSmbTransport(context, endpoint.host, 445, false, true));
        assertEquals(java.util.Collections.singletonList("192.168.0.6:15465"), calls);
    }

    @Test
    public void shareRpcCannotChangeInterfaceCase() {
        LocalNetworkAddressGuard.Endpoint endpoint = guard(unknown, unknown).select("fe80::1%eth0", "15465");
        CIFSContext context = new ShareContext(recording(LocalSmb.auth(5, null, null, null, true, false, null)
                .getSmb214Auth()), endpoint);
        assertThrows(java.io.IOException.class, () -> context.getTransportPool()
                .getSmbTransport(context, endpoint.host.replace("eth0", "ETH0"), 445, false, true));
        assertTrue(calls.isEmpty());
    }

    private final List<String> calls = new ArrayList<>();
    private static class StopBeforeSocket extends Error {}

    private CIFSContext recording(CIFSContext context) {
        return new CIFSContextWrapper(context) {
            @Override public SmbTransportPool getTransportPool() {
                return (SmbTransportPool) java.lang.reflect.Proxy.newProxyInstance(
                        SmbTransportPool.class.getClassLoader(), new Class<?>[]{SmbTransportPool.class},
                        (proxy, method, args) -> {
                            assertEquals("getSmbTransport", method.getName());
                            calls.add(args[1] + ":" + args[2]);
                            throw new StopBeforeSocket();
                        });
            }
        };
    }
}
