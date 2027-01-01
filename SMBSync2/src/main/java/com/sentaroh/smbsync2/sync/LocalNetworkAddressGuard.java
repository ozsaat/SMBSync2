package com.sentaroh.smbsync2.sync;

import java.io.IOException;
import java.net.ConnectException;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jcifs.Address;
import jcifs.CIFSException;
import jcifs.config.PropertyConfiguration;
import jcifs.context.BaseContext;

/** Select once per operation. Only numeric endpoints leave this boundary. */
public final class LocalNetworkAddressGuard {
    interface HostResolver {
        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    interface Probe {
        boolean connect(InetSocketAddress address);
    }

    public static final LocalNetworkAddressGuard LAN = new LocalNetworkAddressGuard(
            InetAddress::getAllByName, LocalNetworkAddressGuard::fallback, address -> {
                try (Socket socket = new Socket()) {
                    socket.connect(address, 3500);
                    return true;
                } catch (IOException | SecurityException e) {
                    return false;
                }
            });

    private final HostResolver dns, localNames;
    private final Probe probe;

    LocalNetworkAddressGuard(HostResolver dns, HostResolver localNames, Probe probe) {
        this.dns = dns;
        this.localNames = localNames;
        this.probe = probe;
    }

    // JcifsUtil.getSmbHostIpAddressByHostName retains only answer zero.
    // Use the same resolver settings without credentials and inspect the entire result.
    private static InetAddress[] fallback(String host) throws UnknownHostException {
        try {
            Properties settings = new Properties(System.getProperties());
            // DNS already failed. Do not resolve it independently again inside jcifs.
            settings.setProperty("jcifs.resolveOrder", settings.getProperty("jcifs.netbios.wins", "").isEmpty()
                    ? "LMHOSTS,BCAST" : "LMHOSTS,WINS,BCAST");
            BaseContext context = new BaseContext(new PropertyConfiguration(settings));
            try {
                Address[] answers = context.getNameServiceClient().getAllByName(host, false);
                InetAddress[] result = new InetAddress[answers.length];
                for (int i = 0; i < answers.length; i++) result[i] = answers[i].toInetAddress();
                return result;
            } finally {
                context.close();
            }
        } catch (CIFSException e) {
            throw new UnknownHostException();
        }
    }

    public static final class Endpoint {
        public final String host;
        public final String url;
        public final int port;
        private final String numeric;

        private Endpoint(InetAddress ip, String scope, String port) {
            String address = ip.getHostAddress();
            if (ip instanceof Inet6Address && ip.isLinkLocalAddress() && !address.contains("%")) {
                address += scope.isEmpty() ? "%wlan0" : scope;
            }
            this.port = port.isEmpty() ? 0 : Integer.parseInt(port);
            numeric = address;
            host = ip instanceof Inet6Address ? "[" + address + "]" : address;
            url = "smb://" + host + (port.isEmpty() ? "" : ":" + port);
        }

        InetAddress address() throws UnknownHostException {
            // Parse only the numeric literal, including the interface for link-local IPv6.
            return InetAddress.getByName(numeric);
        }
    }

    public static boolean isLocalAddress(InetAddress address) {
        if (address == null) return false;
        if (address.isAnyLocalAddress() || address.isLoopbackAddress()
                || address.isLinkLocalAddress() || address.isSiteLocalAddress()) return true;
        byte[] bytes = address.getAddress();
        return bytes.length == 16 && (bytes[0] & 0xfe) == 0xfc;
    }

    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}_-]+(?:\\.[\\p{L}\\p{N}_-]+)*\\.?");
    private static final Pattern IPV4 = Pattern.compile("[0-9]{1,3}(?:\\.[0-9]{1,3}){3}");
    private static final Pattern IPV6 = Pattern.compile("([a-fA-F0-9:.]+)(%[a-zA-Z0-9_.-]+)?");
    private static final Pattern URL = Pattern.compile(
            "(?i)smb://(\\[[^\\]]+\\]|[0-9.]+)(?::([0-9]{1,5}))?(?:/[^?#\\\\\\p{Cntrl}]*)?");

    public static boolean validPort(String port) {
        if (port == null) return false;
        if (port.isEmpty()) return true;
        if (!port.matches("[0-9]{1,5}")) return false;
        int value = Integer.parseInt(port);
        return value > 0 && value <= 65535;
    }

    public Endpoint select(String host, String port) {
        if (host == null || host.isEmpty() || host.length() > 255 || !validPort(port)) return null;
        if (host.contains(":") || host.matches("[0-9.]+")) return literal(host, port);
        if (!NAME.matcher(host).matches()) return null;
        try {
            InetAddress[] answers;
            try {
                answers = dns.resolve(host);
            } catch (UnknownHostException missing) {
                answers = localNames.resolve(host);
            }
            if (answers == null || answers.length == 0) return null;
            for (InetAddress answer : answers) if (!isLocalAddress(answer)) return null;
            return new Endpoint(answers[0], "", port);
        } catch (UnknownHostException | SecurityException e) {
            return null;
        }
    }

    private static Endpoint literal(String host, String port) {
        InetAddress ip = literalAddress(host);
        if (!isLocalAddress(ip)) return null;
        int zone = host.indexOf('%');
        String scope = zone < 0 ? "" : host.substring(zone, host.endsWith("]") ? host.length() - 1 : host.length());
        return new Endpoint(ip, scope, port);
    }

    // The editor needs only the address family. Do not resolve names on the UI thread.
    public static InetAddress literalAddress(String host) {
        if (host == null || host.length() > 255) return null;
        try {
            if (host.contains(":")) {
                if (host.startsWith("[") && host.endsWith("]")) host = host.substring(1, host.length() - 1);
                Matcher match = IPV6.matcher(host);
                if (!match.matches() || !match.group(1).contains(":")) return null;
                InetAddress ip = InetAddress.getByName(match.group(1));
                if (match.group(2) != null && (!(ip instanceof Inet6Address) || !ip.isLinkLocalAddress())) return null;
                return ip;
            } else {
                if (!IPV4.matcher(host).matches()) return null;
                String[] parts = host.split("\\.");
                byte[] bytes = new byte[4];
                for (int i = 0; i < bytes.length; i++) {
                    int value = Integer.parseInt(parts[i]);
                    if (value > 255) return null;
                    bytes[i] = (byte) value;
                }
                return InetAddress.getByAddress(bytes);
            }
        } catch (UnknownHostException e) {
            return null;
        }
    }

    // jcifs interprets ?address and ?server independently of the URL host.
    static Endpoint parseUrl(String url) {
        if (url == null) return null;
        Matcher m = URL.matcher(url);
        if (!m.matches()) return null;
        String port = m.group(2) == null ? "" : m.group(2);
        return validPort(port) ? literal(m.group(1), port) : null;
    }

    public Endpoint scanTarget(String address, String port) {
        if (address == null || !IPV4.matcher(address).matches() || !validPort(port)) return null;
        Endpoint endpoint = literal(address, port);
        if (endpoint == null || !endpoint.host.equals(address)) return null;
        try {
            return probe(endpoint, port, 445, 139);
        } catch (ConnectException unavailable) {
            return null;
        }
    }

    public Endpoint reachable(String host, String port, int... defaults) throws ConnectException {
        Endpoint endpoint = select(host, port);
        return endpoint == null ? null : probe(endpoint, port, defaults);
    }

    private Endpoint probe(Endpoint endpoint, String port, int... defaults) throws ConnectException {
        int[] ports = port.isEmpty() ? defaults : new int[]{Integer.parseInt(port)};
        try {
            InetAddress address = endpoint.address();
            for (int candidate : ports) {
                if (probe.connect(new InetSocketAddress(address, candidate))) return endpoint;
            }
        } catch (UnknownHostException invalidScope) {
            return null;
        }
        throw new ConnectException();
    }
}
