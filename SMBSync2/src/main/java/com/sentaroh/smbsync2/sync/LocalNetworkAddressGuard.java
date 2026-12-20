package com.sentaroh.smbsync2.sync;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * phase51 local-only boundary for SMB destinations. Literal loopback,
 * RFC1918/site-local, link-local, any-local, IPv4-mapped local and IPv6
 * ULA (fc00::/7) addresses are accepted; public literals are rejected.
 *
 * DECISION (plan phase51): host names are resolved through the system
 * resolver when possible and ALL answers must be local; an unresolved
 * host name fails open so NetBIOS/.local-only names keep using the
 * existing jcifs/NetBIOS resolution path. Callers pass the resolved IP
 * address to the SMB client everywhere the app resolves a host name
 * itself; URL/address paths that still carry a hostname are checked here
 * before the socket/client is created.
 */
public final class LocalNetworkAddressGuard {

    interface HostResolver {
        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    private static final HostResolver SYSTEM_RESOLVER = new HostResolver() {
        @Override
        public InetAddress[] resolve(String host) throws UnknownHostException {
            return InetAddress.getAllByName(host);
        }
    };

    private LocalNetworkAddressGuard() {
    }

    public static boolean isLocalAddress(InetAddress address) {
        if (address == null) return false;
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()) {
            return true;
        }
        byte[] bytes = address.getAddress();
        if (bytes.length == 16) {
            int first = bytes[0] & 0xff;
            return (first & 0xfe) == 0xfc;
        }
        return false;
    }

    public static boolean isHostAllowed(String host) {
        return isHostAllowed(host, SYSTEM_RESOLVER);
    }

    static boolean isHostAllowed(String host, HostResolver resolver) {
        if (host == null) return false;
        String h = host.trim();
        if (h.startsWith("[") && h.endsWith("]")) {
            h = h.substring(1, h.length() - 1);
        }
        if (h.isEmpty()) return false;
        if (isAddressLiteral(h)) {
            InetAddress literal = parseLiteral(h);
            return literal != null && isLocalAddress(literal);
        }
        try {
            InetAddress[] resolved = resolver.resolve(h);
            if (resolved == null || resolved.length == 0) return true;
            for (InetAddress address : resolved) {
                if (!isLocalAddress(address)) return false;
            }
            return true;
        } catch (UnknownHostException e) {
            return true;
        }
    }

    public static boolean isSmbUrlAllowed(String url) {
        if (url == null) return false;
        String lower = url.trim().toLowerCase();
        if (!lower.startsWith("smb://")) return false;
        String authority = url.trim().substring(6);
        int slash = authority.indexOf('/');
        if (slash >= 0) authority = authority.substring(0, slash);
        int at = authority.lastIndexOf('@');
        if (at >= 0) authority = authority.substring(at + 1);
        String host;
        if (authority.startsWith("[")) {
            int close = authority.indexOf(']');
            if (close < 0) return false;
            host = authority.substring(0, close + 1);
        } else {
            int colon = authority.lastIndexOf(':');
            host = colon >= 0 ? authority.substring(0, colon) : authority;
        }
        return isHostAllowed(host);
    }

    private static boolean isAddressLiteral(String host) {
        if (host.indexOf(':') >= 0) return true;
        boolean sawDot = false;
        for (int i = 0; i < host.length(); i++) {
            char c = host.charAt(i);
            if (c == '.') {
                sawDot = true;
            } else if (c < '0' || c > '9') {
                return false;
            }
        }
        return sawDot;
    }

    private static InetAddress parseLiteral(String host) {
        String h = host;
        if (h.indexOf(':') >= 0) {
            int pct = h.indexOf('%');
            if (pct >= 0) h = h.substring(0, pct);
            if (!h.matches("[0-9a-fA-F:.]+")) return null;
            try {
                return InetAddress.getByName(h);
            } catch (UnknownHostException e) {
                return null;
            }
        }
        String[] parts = h.split("\\.", -1);
        if (parts.length != 4) return null;
        byte[] bytes = new byte[4];
        for (int i = 0; i < 4; i++) {
            if (parts[i].isEmpty() || parts[i].length() > 3) return null;
            int value = 0;
            for (int j = 0; j < parts[i].length(); j++) {
                value = value * 10 + (parts[i].charAt(j) - '0');
            }
            if (value > 255) return null;
            bytes[i] = (byte) value;
        }
        try {
            return InetAddress.getByAddress(bytes);
        } catch (UnknownHostException e) {
            return null;
        }
    }
}
