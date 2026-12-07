package com.sentaroh.android.Utilities;

import android.annotation.SuppressLint;
import android.content.Context;

import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;

import com.sentaroh.android.Utilities.Slf4jCompat.Logger;
import com.sentaroh.android.Utilities.Slf4jCompat.LoggerFactory;

import java.util.ArrayList;

/**
 * Source port of the Utilities-1.0.19 aar's NsdSmbNameResolution
 * (phase22 Stage F stray cluster). Recovered from the pre-strip aar
 * bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md).
 *
 * The NSD/mDNS SMB-service resolver: browse "_smb._tcp." and wait on
 * the manager's monitor for a resolve/timeout, or collect the
 * discovered names. No app call site today — ported because
 * MISSION_V2 names it and the FQCN must survive into app-owned
 * source before the aar dies at phase24.
 *
 * Upstream quirks FROZEN verbatim:
 * - SMB_SERVICE_TYPE = "_smb._tcp." — the trailing dot is the mDNS
 *   fully-qualified service type (dropping it browses a wrong,
 *   unqualified name; the oracle pins the dot);
 * - NsdManager.PROTOCOL_DNS_SD arrives as the raw literal 1 in
 *   discoverServices (WrongConstant-suppressed shape);
 * - the "servicediscovery" service string is a raw literal
 *   (Context.NSD_SERVICE_NAME substitution is a phase32-scale
 *   modernisation, not this port);
 * - monolithic synchronized(mNsdManager) wait(timeout) + notify
 *   handshake from EVERY listener branch (lost/started-stopped/
 *   resolved/failed) — a naive "cleanup" would deadlock-resolve
 *   differently; keep the shipped wait/notify contract;
 * - message-shape family pinned in the census (Query/List debug
 *   lines, "%s/%d" trace formats).
 *
 * Device-gated behaviour (real NSD only): T1 smoke exercises
 * construction; mDNS resolution against real shares is a
 * T3-UNVERIFIED row without hardware.
 */
public class NsdSmbNameResolution {
    private static Logger log = LoggerFactory.getLogger(NsdSmbNameResolution.class);
    static final String SMB_SERVICE_TYPE = "_smb._tcp.";
    private NsdManager mNsdManager = null;
    private String mQueryName = "";
    private String mQueryResult = "";
    private ArrayList<String> mNsdServiceList = new ArrayList<String>();
    NsdManager.DiscoveryListener discoveryListener = new NsdManager.DiscoveryListener() {
        public void setResolutionParameter(NsdManager manager, String name) {
            NsdSmbNameResolution.this.mNsdManager = manager;
            NsdSmbNameResolution.this.mQueryName = name;
        }

        public void onStopDiscoveryFailed(String serviceType, int errorCode) {
            log.trace(String.format("Failed to stop discovery serviceType=%s, errorCode=%d", serviceType, errorCode));
        }

        public void onStartDiscoveryFailed(String serviceType, int errorCode) {
            log.trace(String.format("Failed to start discovery serviceType=%s, errorCode=%d", serviceType, errorCode));
        }

        public void onServiceLost(NsdServiceInfo serviceInfo) {
            log.trace(String.format("Service lost serviceInfo=%s", serviceInfo));
            synchronized (NsdSmbNameResolution.this.mNsdManager) {
                NsdSmbNameResolution.this.mNsdManager.notify();
            }
        }

        public void onServiceFound(NsdServiceInfo serviceInfo) {
            NsdSmbNameResolution.this.mNsdServiceList.add(serviceInfo.getServiceName());
            log.trace(String.format("Service found serviceInfo=%s", serviceInfo));
            if (serviceInfo.getServiceName().equals(NsdSmbNameResolution.this.mQueryName)) {
                NsdSmbNameResolution.this.mNsdManager.resolveService(serviceInfo, new NsdManager.ResolveListener() {
                    public void onServiceResolved(NsdServiceInfo serviceInfo) {
                        log.trace(String.format("Service resolved serviceInfo=%s", serviceInfo));
                        NsdSmbNameResolution.this.mQueryResult = serviceInfo.getHost().getHostAddress();
                        synchronized (NsdSmbNameResolution.this.mNsdManager) {
                            NsdSmbNameResolution.this.mNsdManager.notify();
                        }
                    }

                    public void onResolveFailed(NsdServiceInfo serviceInfo, int errorCode) {
                        log.trace(String.format("Failed to resolve serviceInfo=%s, errorCode=%d", serviceInfo, errorCode));
                        synchronized (NsdSmbNameResolution.this.mNsdManager) {
                            NsdSmbNameResolution.this.mNsdManager.notify();
                        }
                    }
                });
            }
        }

        public void onDiscoveryStopped(String serviceType) {
            log.trace(String.format("Discovery stopped serviceType=%s", serviceType));
            synchronized (NsdSmbNameResolution.this.mNsdManager) {
                NsdSmbNameResolution.this.mNsdManager.notify();
            }
        }

        public void onDiscoveryStarted(String serviceType) {
            log.trace(String.format("Discovery started serviceType=%s", serviceType));
        }
    };

    public NsdSmbNameResolution(Context c) {
        // NSD_SERVICE ("servicediscovery") substitution inlines to
        // the identical ldc (phase21 LAYOUT_INFLATER precedent)
        this.mNsdManager = (NsdManager) c.getSystemService(Context.NSD_SERVICE);
    }

    public String query(String query_name, int time_out) {
        this.mQueryName = query_name;
        log.debug("Query Start for Name=" + query_name);
        this.startDiscovery();
        synchronized (this.mNsdManager) {
            try {
                this.mNsdManager.wait(time_out);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            this.stopDiscovery();
        }
        log.debug("Query result=" + this.mQueryResult + ", Name=" + query_name);
        return this.mQueryResult;
    }

    public ArrayList<String> list(int time_out) {
        this.mQueryName = "";
        log.debug("List Start");
        this.startDiscovery();
        synchronized (this.mNsdManager) {
            try {
                this.mNsdManager.wait(time_out);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            this.stopDiscovery();
        }
        log.debug("List ended, count=" + this.mNsdServiceList.size());
        return this.mNsdServiceList;
    }

    // raw 1 = NsdManager.PROTOCOL_DNS_SD — verbatim aar bytecode-literal
    // (phase18/phase20 WrongConstant family)
    @SuppressLint("WrongConstant")
    private void startDiscovery() {
        this.mNsdManager.discoverServices(SMB_SERVICE_TYPE, 1, this.discoveryListener);
    }

    private void stopDiscovery() {
        this.mNsdManager.stopServiceDiscovery(this.discoveryListener);
    }
}
