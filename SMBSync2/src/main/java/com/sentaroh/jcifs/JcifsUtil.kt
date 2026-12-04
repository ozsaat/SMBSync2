package com.sentaroh.jcifs

import jcifs.CIFSException
import jcifs.config.PropertyConfiguration
import jcifs.context.BaseContext
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.UnknownHostException

/**
 * Clean-room reimplementation of the former binary-only JcifsUtil-1.0.9
 * (com.sentaroh.jcifs) on the single org.codelibs:jcifs 2.1.39 backend.
 * Public surface identical (recovered from the JcifsFile-1.0.9 jar via
 * javap); per-level name-resolution dispatch collapses to one
 * name-service client (dialect selection is negotiated on the wire per
 * connection, name resolution is protocol-independent).
 *
 * phase15: converted Java → Kotlin. Object declaration + @JvmStatic
 * keeps the Java caller syntax `JcifsUtil.xxx(...)` byte-identical
 * (zero `new JcifsUtil()` sites exist repo-wide — verified by grep
 * before the swap; the upstream implicit public no-arg ctor therefore
 * disappears). Behaviour is pinned by JcifsUtilTest (recovered-format
 * + IP-validator tables): load-bearing pins below.
 *
 * phase15-review nullability triage (three-lens consensus, security
 * BLOCKING): every String param that production callers can legally
 * pass null to is `String?` — Kotlin non-null params mint
 * Intrinsics.checkNotNullParameter boundary NPEs the Java surface
 * never had. `un` is null for guest-auth profiles (SyncTaskUtil
 * stores empty usernames as null; ReadSmbFilelist passes
 * mRemoteUserNameForLog=null into the catch-handler call sites) —
 * pinned by analyzeNtStatus_nullUserNameRendersUserNull (red-first:
 * NPE reproduced pre-fix). `hn`/`address` keep `String?` for strict
 * surface parity: the name-resolver trio absorbed every failure via
 * their catch (Exception) arms and returned false/""/null gracefully,
 * and isIpAddressAndPortConnected(null) probed the LOOPBACK (Java's
 * InetSocketAddress(null,port) resolves via getByName(null)) — a
 * quirky-but-real upstream behaviour the boundary check would have
 * replaced with an NPE one statement earlier.
 *
 * Triaged as NON-nullable deliberately (written triage, review-
 * consensus): `in_addr`/`wu`/`e` — Java NPE'd IN THE BODY on null
 * (substring(0,indexOf)/getMessage fired uncaught; no internal catch
 * would absorb it), so the Kotlin boundary check fires one statement
 * earlier with the same observable NPE propagation to every caller;
 * zero callers pass null at any of these sites.
 */
object JcifsUtil {
    private val log: Logger = LoggerFactory.getLogger(JcifsUtil::class.java)

    @JvmStatic
    fun isNetbiosAddress(
        smb_level: Int,
        hn: String?,
    ): Boolean {
        var result = false
        try {
            val bc = BaseContext(PropertyConfiguration(System.getProperties()))
            val na = bc.nameServiceClient.getNbtByName(hn)
            result = na.isActive(bc)
        } catch (e: UnknownHostException) {
            log.error("isNbtAddressActive UnknownHostException", e)
        } catch (e: CIFSException) {
            log.error("isNbtAddressActive CIFSException", e)
        } catch (e: Exception) {
            log.error("isNbtAddressActive Exception", e)
        }
        return result
    }

    @JvmStatic
    fun isValidIpAddress(in_addr: String): Boolean {
        var result = false
        var stripAddr = in_addr
        if (in_addr.indexOf(":") >= 0) {
            stripAddr = in_addr.substring(0, in_addr.indexOf(":"))
        }
        // java.util.regex.Pattern.split, NOT Kotlin's split: Kotlin's
        // split keeps TRAILING empty components where Java's regex
        // split(limit=0) discards them — "1.2.3.4." must stay a 4-part
        // (valid) address exactly as upstream behaved.
        val addr =
            java.util.regex.Pattern
                .compile("\\.")
                .split(stripAddr)
        if (addr.size == 4) {
            var error = false
            for (i in 0..3) {
                try {
                    // Integer.parseInt explicitly (not .toInt()): the
                    // grammar quirk accepting "+5" is a PINNED oracle row
                    val num = Integer.parseInt(addr[i])
                    if (num < 0 || num > 255) {
                        error = true
                        break
                    }
                    if (i > 2 && addr[i].startsWith("0")) {
                        error = true
                        break
                    }
                } catch (e: NumberFormatException) {
                    error = true
                    break
                }
            }
            if (!error) {
                result = true
            }
        }
        return result
    }

    @JvmStatic
    fun getSmbHostIpAddressByHostName(
        smb_level: Int,
        hn: String?,
    ): String? {
        var ipAddress: String? = null
        try {
            val bc = BaseContext(PropertyConfiguration(System.getProperties()))
            ipAddress = bc.nameServiceClient.getByName(hn).hostAddress
        } catch (e: UnknownHostException) {
            log.error("getSmbHostIpAddressByHostName UnknownHostException", e)
        } catch (e: CIFSException) {
            log.error("getSmbHostIpAddressByHostName CIFSException", e)
        } catch (e: Exception) {
            log.error("getSmbHostIpAddressByHostName Exception", e)
        }
        return ipAddress
    }

    @JvmStatic
    fun isIpAddressAndPortConnected(
        address: String?,
        port: Int,
        timeout: Int,
    ): Boolean {
        var reachable = false
        val socket = Socket()
        try {
            socket.connect(InetSocketAddress(address, port), timeout)
            reachable = true
        } catch (e: IOException) {
            reachable = false
        } finally {
            try {
                socket.close()
            } catch (e: IOException) {
                // swallowed exactly as upstream does
            }
        }
        return reachable
    }

    @JvmStatic
    fun getSmbHostNameByAddress(
        smb_level: Int,
        address: String?,
    ): String {
        var srvName = ""
        try {
            val bc = BaseContext(PropertyConfiguration(System.getProperties()))
            val uax = bc.nameServiceClient.getNbtAllByAddress(address)
            if (uax != null) {
                for (ua in uax) {
                    val hn = ua.firstCalledName()
                    if (ua.nameType == 32) {
                        srvName = hn
                        break
                    }
                }
            }
        } catch (e: UnknownHostException) {
            log.error("getSmbHostNameByAddress UnknownHostException", e)
        } catch (e: Exception) {
            log.error("getSmbHostNameByAddress Exception", e)
        }
        return srvName
    }

    /**
     * Recovered from the former binary facade's bytecode (the app renders
     * user-facing logon-error text from these fields; the format below is
     * byte-for-byte the old wrapper's). [0] human message, [1] host,
     * [2] share, [3] path; the path field strips successive "host/" and
     * "share/" prefixes exactly as the old wrapper did.
     *
     * Kotlin pin notes: split stays java.util.regex.Pattern-based
     * (Java's regex split strips trailing empties; Kotlin's split keeps
     * them — a naive conversion flips "1.2.3.4." from valid to
     * invalid); String.replace is literal-all-occurrences in BOTH
     * languages (the NAS-eats-host oracle pins that); the "%h" format
     * keeps java.lang.String.format semantics (hashCode of the boxed
     * Int == its value, negative renders 0xffffffff).
     */
    @JvmStatic
    fun analyzeNtStatusCode(
        e: JcifsException,
        wu: String,
        un: String?,
    ): Array<String> {
        val result = arrayOf("", "", "", "")
        val allDir = wu.replace("smb://", "")
        var host: String = allDir
        var share = ""
        var path = ""
        if (allDir.indexOf("/") >= 0) {
            host = allDir.substring(0, allDir.indexOf("/"))
            val s8 = allDir.replace("$host/", "")
            if (s8.indexOf("/") >= 0) {
                share = s8.substring(0, s8.indexOf("/"))
                path = s8.replace("$share/", "")
            }
        }
        result[1] = host
        result[2] = share
        result[3] = path
        val msg = e.message
        result[0] = msg + "\nUser=" + un + ", NT Status 0x%h".format(e.getNtStatus()) +
            "\nshare=" + share + ", path=" + path
        return result
    }
}
