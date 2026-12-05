package com.sentaroh.android.Utilities;

import java.io.UnsupportedEncodingException;

/**
 * Clean-room port of the Utilities-1.0.19 aar's Base64Compat
 * (bytecode-recovered semantics, phase17 Stage A' leaf): the Android
 * platform's classic Base64 implementation vendored into the aar so
 * pre-API-8 era behaviour is stable. The Encoder/Decoder/Coder nested
 * trio is the AOSP algorithm; flags (NO_WRAP etc.) are the AOSP
 * constants. Behaviour frozen by the phase14 Base64CompatTest oracle
 * (differential vs java.util.Base64 incl. NO_WRAP, CRLF, URL_SAFE).
 *
 * The private ctor + final-class shape mirrors the original (a
 * static-only utility with all-public entry points; class is NOT final
 * in the aar — kept non-final).
 */
public class Base64Compat {
    public static final int DEFAULT = 0;
    public static final int NO_PADDING = 1;
    public static final int NO_WRAP = 2;
    public static final int CRLF = 4;
    public static final int URL_SAFE = 8;
    public static final int NO_CLOSE = 16;

    public static byte[] decode(String str, int flags) {
        return Base64Compat.decode(str.getBytes(), flags);
    }

    public static byte[] decode(byte[] input, int flags) {
        return Base64Compat.decode(input, 0, input.length, flags);
    }

    public static byte[] decode(byte[] input, int offset, int len, int flags) {
        Decoder decoder = new Decoder(flags, new byte[len * 3 / 4]);
        if (!decoder.process(input, offset, len, true)) {
            throw new IllegalArgumentException("bad base-64");
        }
        if (decoder.op == decoder.output.length) {
            return decoder.output;
        }
        byte[] temp = new byte[decoder.op];
        System.arraycopy(decoder.output, 0, temp, 0, decoder.op);
        return temp;
    }

    public static String encodeToString(byte[] input, int flags) {
        try {
            return new String(Base64Compat.encode(input, flags), "US-ASCII");
        } catch (UnsupportedEncodingException e) {
            throw new AssertionError(e);
        }
    }

    public static String encodeToString(byte[] input, int offset, int len, int flags) {
        try {
            return new String(Base64Compat.encode(input, offset, len, flags), "US-ASCII");
        } catch (UnsupportedEncodingException e) {
            throw new AssertionError(e);
        }
    }

    public static byte[] encode(byte[] input, int flags) {
        return Base64Compat.encode(input, 0, input.length, flags);
    }

    public static byte[] encode(byte[] input, int offset, int len, int flags) {
        Encoder encoder = new Encoder(flags, null);
        int output_len = len / 3 * 4;
        if (encoder.do_padding) {
            if (len % 3 > 0) {
                output_len += 4;
            }
        } else {
            switch (len % 3) {
                case 0: {
                    break;
                }
                case 1: {
                    output_len += 2;
                    break;
                }
                case 2: {
                    output_len += 3;
                }
            }
        }
        if (encoder.do_newline && len > 0) {
            output_len += ((len - 1) / 57 + 1) * (encoder.do_cr ? 2 : 1);
        }
        encoder.output = new byte[output_len];
        encoder.process(input, offset, len, true);
        assert (encoder.op == output_len);
        return encoder.output;
    }

    private Base64Compat() {
    }

    static class Encoder
            extends Coder {
        public static final int LINE_GROUPS = 19;
        private static final byte[] ENCODE = new byte[]{
                65, 66, 67, 68, 69, 70, 71, 72, 73, 74, 75, 76, 77, 78, 79, 80, 81, 82, 83, 84, 85,
                86, 87, 88, 89, 90, 97, 98, 99, 100, 101, 102, 103, 104, 105, 106, 107, 108, 109,
                110, 111, 112, 113, 114, 115, 116, 117, 118, 119, 120, 121, 122, 48, 49, 50, 51,
                52, 53, 54, 55, 56, 57, 43, 47};
        private static final byte[] ENCODE_WEBSAFE = new byte[]{
                65, 66, 67, 68, 69, 70, 71, 72, 73, 74, 75, 76, 77, 78, 79, 80, 81, 82, 83, 84, 85,
                86, 87, 88, 89, 90, 97, 98, 99, 100, 101, 102, 103, 104, 105, 106, 107, 108, 109,
                110, 111, 112, 113, 114, 115, 116, 117, 118, 119, 120, 121, 122, 48, 49, 50, 51,
                52, 53, 54, 55, 56, 57, 45, 95};
        private final byte[] tail;
        int tailLen;
        private int count;
        public final boolean do_padding;
        public final boolean do_newline;
        public final boolean do_cr;
        private final byte[] alphabet;

        public Encoder(int flags, byte[] output) {
            this.output = output;
            this.do_padding = (flags & NO_PADDING) == 0;
            this.do_newline = (flags & NO_WRAP) == 0;
            this.do_cr = (flags & CRLF) != 0;
            this.alphabet = (flags & URL_SAFE) == 0 ? ENCODE : ENCODE_WEBSAFE;
            this.tail = new byte[2];
            this.tailLen = 0;
            this.count = this.do_newline ? LINE_GROUPS : -1;
        }

        @Override
        public int maxOutputSize(int len) {
            return len * 8 / 5 + 10;
        }

        @Override
        public boolean process(byte[] input, int offset, int len, boolean finish) {
            byte[] alphabet = this.alphabet;
            byte[] output = this.output;
            int op = 0;
            int count = this.count;
            int p = offset;
            len += offset;
            int v = -1;
            switch (this.tailLen) {
                case 0: {
                    break;
                }
                case 1: {
                    if (p + 2 > len) break;
                    v = (this.tail[0] & 0xff) << 16 | (input[p++] & 0xff) << 8 | input[p++] & 0xff;
                    this.tailLen = 0;
                    break;
                }
                case 2: {
                    if (p + 1 > len) break;
                    v = (this.tail[0] & 0xff) << 16 | (this.tail[1] & 0xff) << 8 | input[p++] & 0xff;
                    this.tailLen = 0;
                }
            }
            if (v != -1) {
                output[op++] = alphabet[v >> 18 & 0x3f];
                output[op++] = alphabet[v >> 12 & 0x3f];
                output[op++] = alphabet[v >> 6 & 0x3f];
                output[op++] = alphabet[v & 0x3f];
                if (--count == 0) {
                    if (this.do_cr) {
                        output[op++] = '\r';
                    }
                    output[op++] = '\n';
                    count = LINE_GROUPS;
                }
            }
            while (p + 3 <= len) {
                v = (input[p] & 0xff) << 16 | (input[p + 1] & 0xff) << 8 | input[p + 2] & 0xff;
                output[op] = alphabet[v >> 18 & 0x3f];
                output[op + 1] = alphabet[v >> 12 & 0x3f];
                output[op + 2] = alphabet[v >> 6 & 0x3f];
                output[op + 3] = alphabet[v & 0x3f];
                p += 3;
                op += 4;
                if (--count != 0) continue;
                if (this.do_cr) {
                    output[op++] = '\r';
                }
                output[op++] = '\n';
                count = LINE_GROUPS;
            }
            if (finish) {
                if (p - this.tailLen == len - 1) {
                    int t = 0;
                    v = ((this.tailLen > 0 ? this.tail[t++] : input[p++]) & 0xff) << 4;
                    this.tailLen -= t;
                    output[op++] = alphabet[v >> 6 & 0x3f];
                    output[op++] = alphabet[v & 0x3f];
                    if (this.do_padding) {
                        output[op++] = '=';
                        output[op++] = '=';
                    }
                    if (this.do_newline) {
                        if (this.do_cr) {
                            output[op++] = '\r';
                        }
                        output[op++] = '\n';
                    }
                } else if (p - this.tailLen == len - 2) {
                    int t = 0;
                    v = ((this.tailLen > 1 ? this.tail[t++] : input[p++]) & 0xff) << 10
                            | ((this.tailLen > 0 ? this.tail[t++] : input[p++]) & 0xff) << 2;
                    this.tailLen -= t;
                    output[op++] = alphabet[v >> 12 & 0x3f];
                    output[op++] = alphabet[v >> 6 & 0x3f];
                    output[op++] = alphabet[v & 0x3f];
                    if (this.do_padding) {
                        output[op++] = '=';
                    }
                    if (this.do_newline) {
                        if (this.do_cr) {
                            output[op++] = '\r';
                        }
                        output[op++] = '\n';
                    }
                } else if (this.do_newline && op > 0 && count != LINE_GROUPS) {
                    if (this.do_cr) {
                        output[op++] = '\r';
                    }
                    output[op++] = '\n';
                }
                assert (this.tailLen == 0);
                assert (p == len);
            } else if (p == len - 1) {
                this.tail[this.tailLen++] = input[p];
            } else if (p == len - 2) {
                this.tail[this.tailLen++] = input[p];
                this.tail[this.tailLen++] = input[p + 1];
            }
            this.op = op;
            this.count = count;
            return true;
        }
    }

    static class Decoder
            extends Coder {
        private static final int[] DECODE = new int[]{
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, 62, -1, -1, -1, 63,
                52, 53, 54, 55, 56, 57, 58, 59, 60, 61, -1, -1, -1, -2, -1, -1,
                -1, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14,
                15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, -1, -1, -1, -1, -1,
                -1, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 40,
                41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
        };
        private static final int[] DECODE_WEBSAFE = new int[]{
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, 62, -1, -1,
                52, 53, 54, 55, 56, 57, 58, 59, 60, 61, -1, -1, -1, -2, -1, -1,
                -1, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14,
                15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, -1, -1, -1, -1, 63,
                -1, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 40,
                41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
                -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
        };
        private static final int SKIP = -1;
        private static final int EQUALS = -2;
        private int state;
        private int value;
        private final int[] alphabet;

        public Decoder(int flags, byte[] output) {
            this.output = output;
            this.alphabet = (flags & URL_SAFE) == 0 ? DECODE : DECODE_WEBSAFE;
            this.state = 0;
            this.value = 0;
        }

        @Override
        public int maxOutputSize(int len) {
            return len * 3 / 4 + 10;
        }

        @Override
        public boolean process(byte[] input, int offset, int len, boolean finish) {
            if (this.state == 6) {
                return false;
            }
            int p = offset;
            len += offset;
            int state = this.state;
            int value = this.value;
            int op = 0;
            byte[] output = this.output;
            int[] alphabet = this.alphabet;
            while (p < len) {
                if (state == 0) {
                    while (p + 4 <= len
                            && (value = alphabet[input[p] & 0xff] << 18
                            | alphabet[input[p + 1] & 0xff] << 12
                            | alphabet[input[p + 2] & 0xff] << 6
                            | alphabet[input[p + 3] & 0xff]) >= 0) {
                        output[op + 2] = (byte) value;
                        output[op + 1] = (byte) (value >> 8);
                        output[op] = (byte) (value >> 16);
                        op += 3;
                        p += 4;
                    }
                    if (p >= len) break;
                }
                int d = alphabet[input[p++] & 0xff];
                switch (state) {
                    case 0: {
                        if (d >= 0) {
                            value = d;
                            ++state;
                            break;
                        } else if (d == SKIP) {
                            break;
                        } else if (d == EQUALS) {
                            this.state = 6;
                            return false;
                        }
                        break;
                    }
                    case 1: {
                        if (d >= 0) {
                            value = value << 6 | d;
                            ++state;
                            break;
                        } else if (d == SKIP) {
                            break;
                        } else if (d == EQUALS) {
                            this.state = 6;
                            return false;
                        }
                        break;
                    }
                    case 2: {
                        if (d >= 0) {
                            value = value << 6 | d;
                            ++state;
                            break;
                        } else if (d == EQUALS) {
                            output[op++] = (byte) (value >> 4);
                            state = 4;
                            break;
                        } else if (d == SKIP) {
                            break;
                        } else if (d == -1) {
                            this.state = 6;
                            return false;
                        }
                        break;
                    }
                    case 3: {
                        if (d >= 0) {
                            value = value << 6 | d;
                            output[op + 2] = (byte) value;
                            output[op + 1] = (byte) (value >> 8);
                            output[op] = (byte) (value >> 16);
                            op += 3;
                            state = 0;
                            break;
                        } else if (d == EQUALS) {
                            output[op + 1] = (byte) (value >> 2);
                            output[op] = (byte) (value >> 10);
                            op += 2;
                            state = 5;
                            break;
                        } else if (d == SKIP) {
                            break;
                        } else if (d == -1) {
                            this.state = 6;
                            return false;
                        }
                        break;
                    }
                    case 4: {
                        if (d == EQUALS) {
                            ++state;
                            break;
                        } else if (d == SKIP) {
                            break;
                        }
                        this.state = 6;
                        return false;
                    }
                    case 5: {
                        if (d == SKIP) {
                            break;
                        }
                        this.state = 6;
                        return false;
                    }
                }
            }
            if (!finish) {
                this.state = state;
                this.value = value;
                this.op = op;
                return true;
            }
            switch (state) {
                case 0: {
                    break;
                }
                case 1: {
                    this.state = 6;
                    return false;
                }
                case 2: {
                    output[op++] = (byte) (value >> 4);
                    break;
                }
                case 3: {
                    output[op++] = (byte) (value >> 10);
                    output[op++] = (byte) (value >> 2);
                    break;
                }
                case 4: {
                    this.state = 6;
                    return false;
                }
            }
            this.state = state;
            this.op = op;
            return true;
        }
    }

    static abstract class Coder {
        public byte[] output;
        public int op;

        Coder() {
        }

        public abstract boolean process(byte[] var1, int var2, int var3, boolean var4);

        public abstract int maxOutputSize(int var1);
    }
}
