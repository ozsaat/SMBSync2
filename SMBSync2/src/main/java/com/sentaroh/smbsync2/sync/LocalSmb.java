package com.sentaroh.smbsync2.sync;

import com.sentaroh.android.SMBSync2.RemoteAuthInfo;
import com.sentaroh.jcifs.JcifsAuth;
import com.sentaroh.jcifs.JcifsException;
import com.sentaroh.jcifs.JcifsFile;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.MalformedURLException;
import java.net.UnknownHostException;
import java.util.Properties;

import jcifs.CIFSContext;
import jcifs.CIFSException;
import jcifs.Configuration;
import jcifs.config.PropertyConfiguration;
import jcifs.context.BaseContext;
import jcifs.smb.NtlmPasswordAuthentication;
import jcifs.smb.SmbException;
import jcifs.smb.SmbFile;

/** The app's sole SMB handle factory. The compatibility wrapper remains frozen. */
public final class LocalSmb {
    private LocalSmb() {}

    private static Properties options() {
        Properties options = new Properties();
        // No hook to approve a DFS target before jcifs follows it. Require a direct share.
        options.setProperty("jcifs.smb.client.dfs.disabled", "true");
        // A numeric IPv6 literal must never become a NetBIOS name.
        options.setProperty("jcifs.resolveOrder", "DNS");
        return options;
    }

    public static JcifsAuth auth(int level, String domain, String user, String password,
                                 boolean signing, boolean negotiate, String timeout) {
        Properties options = options();
        // SMB1 historically used the four-argument constructor (all library defaults).
        boolean legacy = level == JcifsAuth.JCIFS_FILE_SMB1;
        if (!legacy && timeout != null) options.setProperty("jcifs.smb.client.responseTimeout", timeout);
        return new JcifsAuth(level, domain, user, password, legacy || signing, !legacy && negotiate, options);
    }

    public static JcifsAuth auth(RemoteAuthInfo info, String timeout) {
        return auth(Integer.parseInt(info.smb_smb_protocol), info.smb_domain_name, info.smb_user_name,
                info.smb_user_password, info.smb_ipc_signing_enforced, info.smb_use_smb2_negotiation, timeout);
    }

    public static JcifsFile file(String url, JcifsAuth auth) throws MalformedURLException, JcifsException {
        LocalNetworkAddressGuard.Endpoint endpoint = LocalNetworkAddressGuard.parseUrl(url);
        if (endpoint == null || auth == null || auth.getSmb214Auth() == null
                || !auth.getSmb214Auth().getConfig().isDfsDisabled()) throw new MalformedURLException();
        JcifsFile file = new JcifsFile(url, auth);
        verify(endpoint, file.getSmb214File());
        return file;
    }

    // In 2.1.39 getAddress populates the locator cache without opening a transport.
    // InetAddress.equals alone ignores the IPv6 interface.
    private static void verify(LocalNetworkAddressGuard.Endpoint endpoint, SmbFile file)
            throws MalformedURLException {
        try {
            InetAddress expected = endpoint.address();
            InetAddress actual = file.getLocator().getAddress().toInetAddress();
            if (expected.equals(actual) && (!(expected instanceof Inet6Address)
                    || ((Inet6Address) expected).getScopeId() == ((Inet6Address) actual).getScopeId())) return;
        } catch (CIFSException | UnknownHostException invalid) {
            // Never include the URL or a library exception payload in diagnostics.
        }
        throw new MalformedURLException();
    }

    // JcifsAuth's explicit min/max constructor cannot take a Properties bag.
    // Apply the same configuration and NTLM credentials for discovery only.
    public static Configuration scanConfig(String min, String max) throws CIFSException {
        Properties options = options();
        options.setProperty("jcifs.smb.client.minVersion", min);
        options.setProperty("jcifs.smb.client.maxVersion", max);
        return new PropertyConfiguration(options);
    }

    static SmbFile server(LocalNetworkAddressGuard.Endpoint endpoint, CIFSContext context)
            throws MalformedURLException {
        if (context == null || !context.getConfig().isDfsDisabled()) throw new MalformedURLException();
        SmbFile file = new SmbFile(endpoint.url + "/", new ShareContext(context, endpoint));
        verify(endpoint, file);
        return file;
    }

    static String[] scan(LocalNetworkAddressGuard.Endpoint endpoint, CIFSContext context)
            throws MalformedURLException, SmbException {
        try (SmbFile file = server(endpoint, context)) {
            return file.list();
        }
    }

    public static String[] scan(LocalNetworkAddressGuard.Endpoint endpoint, String min, String max,
                                String domain, String user, String password)
            throws MalformedURLException, JcifsException {
        try {
            BaseContext base = new BaseContext(scanConfig(min, max));
            try {
                CIFSContext context = base.withCredentials(new NtlmPasswordAuthentication(base, domain, user, password));
                return scan(endpoint, context);
            } finally {
                base.close();
            }
        } catch (SmbException e) {
            throw new JcifsException(e, e.getNtStatus(), e.getCause());
        } catch (CIFSException e) {
            throw new JcifsException(e, -1, e.getCause());
        }
    }
}
