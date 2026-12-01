package com.sentaroh.jcifs;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.UnknownHostException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jcifs.CIFSException;
import jcifs.NetbiosAddress;
import jcifs.config.PropertyConfiguration;
import jcifs.context.BaseContext;

/**
 * Clean-room reimplementation of the former binary-only JcifsUtil-1.0.9
 * (com.sentaroh.jcifs) on the single org.codelibs:jcifs 2.1.39 backend.
 * Public surface identical (recovered from the JcifsFile-1.0.9 jar via
 * javap); per-level name-resolution dispatch collapses to one
 * name-service client (dialect selection is negotiated on the wire per
 * connection, name resolution is protocol-independent).
 */
public class JcifsUtil {
    private static final Logger log = LoggerFactory.getLogger(JcifsUtil.class);

    public static final boolean isNetbiosAddress(int smb_level, String hn) {
        boolean result = false;
        try {
            BaseContext bc = new BaseContext(new PropertyConfiguration(System.getProperties()));
            NetbiosAddress na = bc.getNameServiceClient().getNbtByName(hn);
            result = na.isActive(bc);
        } catch (UnknownHostException e) {
            log.error("isNbtAddressActive UnknownHostException", e);
        } catch (CIFSException e) {
            log.error("isNbtAddressActive CIFSException", e);
        } catch (Exception e) {
            log.error("isNbtAddressActive Exception", e);
        }
        return result;
    }

    public static final boolean isValidIpAddress(String in_addr) {
        boolean result = false;
        String strip_addr = in_addr;
        if (in_addr.indexOf(":") >= 0) {
            strip_addr = in_addr.substring(0, in_addr.indexOf(":"));
        }
        String[] addr = strip_addr.split("\\.");
        if (addr.length == 4) {
            boolean error = false;
            for (int i = 0; i < 4; i++) {
                try {
                    int num = Integer.parseInt(addr[i]);
                    if (num < 0 || num > 255) {
                        error = true;
                        break;
                    }
                    if (i > 2 && addr[i].startsWith("0")) {
                        error = true;
                        break;
                    }
                } catch (NumberFormatException e) {
                    error = true;
                    break;
                }
            }
            if (!error) {
                result = true;
            }
        }
        return result;
    }

    public static final String getSmbHostIpAddressByHostName(int smb_level, String hn) {
        String ipAddress = null;
        try {
            BaseContext bc = new BaseContext(new PropertyConfiguration(System.getProperties()));
            ipAddress = bc.getNameServiceClient().getByName(hn).getHostAddress();
        } catch (UnknownHostException e) {
            log.error("getSmbHostIpAddressByHostName UnknownHostException", e);
        } catch (CIFSException e) {
            log.error("getSmbHostIpAddressByHostName CIFSException", e);
        } catch (Exception e) {
            log.error("getSmbHostIpAddressByHostName Exception", e);
        }
        return ipAddress;
    }

    public static final boolean isIpAddressAndPortConnected(String address, int port, int timeout) {
        boolean reachable = false;
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(address, port), timeout);
            reachable = true;
        } catch (IOException e) {
            reachable = false;
        } finally {
            try {
                socket.close();
            } catch (IOException e) {
            }
        }
        return reachable;
    }

    public static final String getSmbHostNameByAddress(int smb_level, String address) {
        String srv_name = "";
        try {
            BaseContext bc = new BaseContext(new PropertyConfiguration(System.getProperties()));
            NetbiosAddress[] uax = bc.getNameServiceClient().getNbtAllByAddress(address);
            if (uax != null) {
                for (int i = 0; i < uax.length; i++) {
                    NetbiosAddress ua = uax[i];
                    String hn = ua.firstCalledName();
                    if (ua.getNameType() == 32) {
                        srv_name = hn;
                        break;
                    }
                }
            }
        } catch (UnknownHostException e) {
            log.error("getSmbHostNameByAddress UnknownHostException", e);
        } catch (Exception e) {
            log.error("getSmbHostNameByAddress Exception", e);
        }
        return srv_name;
    }

    /**
     * Recovered from the former binary facade's bytecode (the app renders
     * user-facing logon-error text from these fields; the format below is
     * byte-for-byte the old wrapper's). [0] human message, [1] host,
     * [2] share, [3] path; the path field strips successive "host/" and
     * "share/" prefixes exactly as the old wrapper did.
     */
    public static final String[] analyzeNtStatusCode(JcifsException e, String wu, String un) {
        String[] result = new String[4];
        String all_dir = wu.replace("smb://", "");
        String host = all_dir;
        String share = "";
        String path = "";
        if (all_dir.indexOf("/") >= 0) {
            host = all_dir.substring(0, all_dir.indexOf("/"));
            String s8 = all_dir.replace(host + "/", "");
            if (s8.indexOf("/") >= 0) {
                share = s8.substring(0, s8.indexOf("/"));
                path = s8.replace(share + "/", "");
            }
        }
        result[1] = host;
        result[2] = share;
        result[3] = path;
        String msg = e.getMessage();
        result[0] = msg + "\nUser=" + un + String.format(", NT Status 0x%h", e.getNtStatus())
                + "\nshare=" + share + ", path=" + path;
        return result;
    }
}
