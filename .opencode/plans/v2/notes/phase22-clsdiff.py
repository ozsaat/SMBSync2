#!/usr/bin/env python3
"""Class-file census dumper for the phase21 ldc/invoke/member diff.

Parses .class files directly (no javap display whitespace ambiguity):
- exact constant-pool UTF8 entries (with lengths)
- per-method ldc multisets (int/float/String via #idx)
- invoke-target multisets (invokevirtual/static/special/interface)
- full member surface (fields/methods with descriptors)

Usage: clsdiff.py dump <file.class>       -> JSON census to stdout
       clsdiff.py cmp <old.class> <new.class> -> member+ldc+invoke diff
"""
import sys, struct, json
from collections import Counter

CONST_Utf8, CONST_Int, CONST_Float, CONST_Long, CONST_Double = 1, 3, 4, 5, 6
CONST_Class, CONST_String, CONST_FieldRef, CONST_MethodRef = 7, 8, 9, 10
CONST_InterfaceMethodRef, CONST_NameAndType = 11, 12

def parse(path):
    data = open(path, 'rb').read()
    assert data[:4] == b'\xca\xfe\xba\xbe', 'not a class file: %s' % path
    pos = 8
    cp = {}
    idx = 1
    cp_count = struct.unpack_from('>H', data, pos)[0]
    pos = 10
    while idx < cp_count:
        tag = data[pos]; pos += 1
        if tag == CONST_Utf8:
            n = struct.unpack_from('>H', data, pos)[0]; pos += 2
            cp[idx] = ('utf8', data[pos:pos+n]); pos += n
        elif tag == CONST_Int:
            cp[idx] = ('int', struct.unpack_from('>i', data, pos)[0]); pos += 4
        elif tag == CONST_Float:
            cp[idx] = ('float', struct.unpack_from('>f', data, pos)[0]); pos += 4
        elif tag in (CONST_Long, CONST_Double):
            cp[idx] = ('num8', struct.unpack_from('>q', data, pos)[0]); pos += 8
            idx += 1  # 8-byte constants take two slots
        elif tag == CONST_Class:
            cp[idx] = ('class', struct.unpack_from('>H', data, pos)[0]); pos += 2
        elif tag == CONST_String:
            cp[idx] = ('str', struct.unpack_from('>H', data, pos)[0]); pos += 2
        elif tag in (CONST_FieldRef, CONST_MethodRef, CONST_InterfaceMethodRef):
            kind = {9:'fieldref',10:'methodref',11:'imethodref'}[tag]
            c, n = struct.unpack_from('>HH', data, pos); pos += 4
            cp[idx] = (kind, (c, n))
        elif tag == CONST_NameAndType:
            n, d = struct.unpack_from('>HH', data, pos); pos += 4
            cp[idx] = ('nat', (n, d))
        elif tag == 15:  # MethodHandle
            pos += 3
        elif tag == 16:  # MethodType
            pos += 2
        elif tag == 17:  # Dynamic
            pos += 4
        elif tag == 18:  # InvokeDynamic
            pos += 4
        elif tag == 19:  # Module
            pos += 2
        elif tag == 20:  # Package
            pos += 2
        else:
            raise SystemExit('unknown cp tag %d at %s' % (tag, path))
        idx += 1
    minor, major = struct.unpack_from('>HH', data, 4)
    # access, this, super, interfaces (pos already at access_flags: end of CP)
    acc = struct.unpack_from('>H', data, pos)[0]; pos += 2
    this_cls = struct.unpack_from('>H', data, pos)[0]; pos += 2
    super_cls = struct.unpack_from('>H', data, pos)[0]; pos += 2
    n_if = struct.unpack_from('>H', data, pos)[0]; pos += 2
    ifs = []
    for _ in range(n_if):
        ifs.append(struct.unpack_from('>H', data, pos)[0]); pos += 2
    def u8():
        nonlocal pos
        v = data[pos]; pos += 1; return v
    def u16():
        nonlocal pos
        v = struct.unpack_from('>H', data, pos)[0]; pos += 2; return v
    fields = []
    n_f = u16()
    for _ in range(n_f):
        fa, fn, fd = u16(), u16(), u16()
        n_attr = u16()
        consts = None
        for _ in range(n_attr):
            an = u16(); alen = struct.unpack_from('>I', data, pos)[0]; pos += 4
            if cp[an][0] == 'utf8' and cp[an][1] == b'ConstantValue':
                ci = u16()
                consts = describe_const(ci, cp)
            else:
                pos += alen
        fields.append({'name': utf8_of(cp, fn),
                       'desc': utf8_of(cp, fd),
                       'acc': fa, 'const': consts})
    methods = []
    n_m = u16()
    for _ in range(n_m):
        ma, mn, md = u16(), u16(), u16()
        m = {'name': utf8_of(cp, mn),
             'desc': utf8_of(cp, md), 'acc': ma,
             'ldc': {}, 'invokes': [], 'consts': {}}
        n_attr = u16()
        for _ in range(n_attr):
            an = u16(); alen = struct.unpack_from('>I', data, pos)[0]; pos += 4
            if cp[an][0] == 'utf8' and cp[an][1] == b'Code':
                mstack, mlocals = u16(), u16()
                clen = struct.unpack_from('>I', data, pos)[0]; pos += 4
                code = data[pos:pos+clen]; pos += clen
                cpos = 0
                while cpos < len(code):
                    op = code[cpos]
                    if op in (0x12,):  # ldc
                        ci = code[cpos+1]
                        d = describe_const(ci, cp)
                        key = d[0]
                        m['ldc'][key] = m['ldc'].get(key, Counter())
                        m['ldc'][key][d[1]] += 1
                        cpos += 2
                    elif op == 0x13:  # ldc_w
                        ci = struct.unpack_from('>H', code, cpos+1)[0]
                        d = describe_const(ci, cp)
                        key = d[0]
                        m['ldc'][key] = m['ldc'].get(key, Counter())
                        m['ldc'][key][d[1]] += 1
                        cpos += 3
                    elif op == 0x14:  # ldc2_w (long/double)
                        ci = struct.unpack_from('>H', code, cpos+1)[0]
                        d = describe_const(ci, cp)
                        key = d[0]
                        m['ldc'][key] = m['ldc'].get(key, Counter())
                        m['ldc'][key][d[1]] += 1
                        cpos += 3
                    elif op in (0xb6, 0xb7, 0xb8, 0xb9):  # invocations
                        kind = {0xb6:'virtual',0xb7:'special',0xb8:'static',0xb9:'interface'}[op]
                        ci = struct.unpack_from('>H', code, cpos+1)[0]
                        tgt = describe_ref(ci, cp)
                        m['invokes'].append('%s:%s' % (kind, tgt))
                        cpos += 3
                    elif op == 0xb2:  # getstatic — R-constant resolution feed
                        ci = struct.unpack_from('>H', code, cpos+1)[0]
                        tgt = describe_ref(ci, cp)
                        m.setdefault('gets', []).append(tgt)
                        cpos += 3
                    elif op == 0xc6:
                        cpos += 3
                    elif op in (0xc7,):
                        cpos += 3
                    elif op in (0x99,0x9a,0x9b,0x9c,0x9d,0x9e,0x9f,0xa0,0xa1,0xa2,0xa3,0xa4,0xa5,0xa6,0xa7,0xa8,0xc8,0xc9):
                        cpos += 3  # branch (2-byte offset; jsr/ldc_w variants fine
                    else:
                        cpos += op_len(op, code, cpos)
                # code fully consumed above; exception table + attrs follow:
                n_exc = u16()
                for _ in range(n_exc):
                    pos += 8
                n_ca = u16()
                for _ in range(n_ca):
                    u16(); alen2 = struct.unpack_from('>I', data, pos)[0]; pos += 4
                    pos += alen2
            else:
                pos += alen
        for k in m['ldc']:
            m['ldc'][k] = dict(m['ldc'][k])
        m['invokes'] = dict(Counter(m['invokes']))
        if 'gets' in m:
            m['gets'] = dict(Counter(m['gets']))
        del m['consts']
        methods.append(m)
    return {'major': major, 'access': acc,
            'this': cls_name(this_cls, cp), 'super': cls_name(super_cls, cp),
            'interfaces': [cls_name(i, cp) for i in ifs],
            'fields': fields, 'methods': methods}

def utf8_of(cp, i):
    t, v = cp[i]
    assert t == 'utf8', 'expected utf8 got %r' % (t,)
    return v.decode('utf-8', 'replace')

def cls_name(i, cp):
    if not i: return None
    t, ni = cp[i]
    assert t == 'class', 'expected class got %r' % (t,)
    return utf8_of(cp, ni)

def describe_const(ci, cp):
    t, v = cp[ci]
    if t == 'str':
        raw = cp[v][1]
        try:
            s = raw.decode('utf-8')
        except UnicodeDecodeError:
            s = repr(raw)
        return ('String', s)
    if t == 'int':
        return ('int', v)
    if t == 'float':
        return ('float', v)
    if t == 'num8':
        return ('long/double', v)
    if t == 'class':
        return ('Class', utf8_of(cp, v))
    raise SystemExit('ldc of weird const %r' % (t,))

def describe_ref(ci, cp):
    t, (c, nt) = cp[ci]
    cn = cls_name(c, cp)
    assert cp[nt][0] == 'nat', 'expected nat got %r' % (cp[nt][0],)
    nn, nd = cp[nt][1]
    name = utf8_of(cp, nn)
    desc = utf8_of(cp, nd)
    return '%s.%s%s' % (cn, name, desc)

# canonical JVM opcode lengths (-1 = computed specially below)
def op_len(op, code, cpos):
    table = {
        0x00:1,0x01:1,0x02:1,0x03:1,0x04:1,0x05:1,0x06:1,0x07:1,0x08:1,
        0x09:1,0x0a:1,0x0b:1,0x0c:1,0x0d:1,0x0e:1,0x0f:1,
        0x10:2,0x11:3,0x12:2,0x13:3,0x14:3,
        0x15:2,0x16:2,0x17:2,0x18:2,0x19:2,
        0x1a:1,0x1b:1,0x1c:1,0x1d:1,0x1e:1,0x1f:1,0x20:1,0x21:1,0x22:1,
        0x23:1,0x24:1,0x25:1,0x26:1,0x27:1,0x28:1,0x29:1,0x2a:1,0x2b:1,
        0x2c:1,0x2d:1,0x2e:1,0x2f:1,0x30:1,0x31:1,0x32:1,0x33:1,0x34:1,
        0x35:1,0x36:2,0x37:2,0x38:2,0x39:2,0x3a:2,0x3b:1,0x3c:1,0x3d:1,
        0x3e:1,0x3f:1,0x40:1,0x41:1,0x42:1,0x43:1,0x44:1,0x45:1,0x46:1,
        0x47:1,0x48:1,0x49:1,0x4a:1,0x4b:1,0x4c:1,0x4d:1,0x4e:1,0x4f:1,
        0x50:1,0x51:1,0x52:1,0x53:1,0x54:1,0x55:1,0x56:1,
        0x57:1,0x58:1,0x59:1,0x5a:1,0x5b:1,0x5c:1,0x5d:1,0x5e:1,0x5f:1,
        0x60:1,0x61:1,0x62:1,0x63:1,0x64:1,0x65:1,0x66:1,
        0x67:1,0x68:1,0x69:1,0x6a:1,0x6b:1,0x6c:1,0x6d:1,0x6e:1,0x6f:1,
        0x70:1,0x71:1,0x72:1,0x73:1,0x74:1,0x75:1,0x76:1,0x77:1,0x78:1,
        0x79:1,0x7a:1,0x7b:1,0x7c:1,0x7d:1,0x7e:1,0x7f:1,0x80:1,0x81:1,
        0x82:1,0x83:1,0x84:3,0x85:1,0x86:1,0x87:1,0x88:1,0x89:1,0x8a:1,
        0x8b:1,0x8c:1,0x8d:1,0x8e:1,0x8f:1,0x90:1,0x91:1,0x92:1,0x93:1,
        0x94:1,0x95:1,0x96:1,0x97:1,0x98:1,
        0x99:3,0x9a:3,0x9b:3,0x9c:3,0x9d:3,0x9e:3,0x9f:3,0xa0:3,
        0xa1:3,0xa2:3,0xa3:3,0xa4:3,0xa5:3,0xa6:3,0xa7:3,0xa8:3,
        0xc6:3,0xc7:3,0xc8:5,0xc9:5,
        0xa9:1,0xaa:-1,0xab:-1,0xac:1,0xad:1,0xae:1,0xaf:1,0xb0:1,0xb1:1,
        0xb2:3,0xb3:3,0xb4:3,0xb5:3,0xba:5,
        0xbb:3,0xbc:2,0xbd:3,0xbe:1,0xbf:1,0xc0:3,0xc1:3,
        0xc2:1,0xc3:1,0xc4:0,0xc5:4,0xca:1,0xfe:1,0xff:1,
    }
    v = table.get(op, None)
    if v is None:
        raise SystemExit('unknown opcode 0x%02x in code at %d' % (op, cpos))
    if op == 0xaa:  # tableswitch: pad to 4-align, then 12 + 4*(hi-lo+1)
        p = cpos + 1
        p += (4 - (p % 4)) % 4
        lo, hi = struct.unpack_from('>ii', code, p + 4)
        return (p + 12 + 4 * (hi - lo + 1)) - cpos
    if op == 0xab:  # lookupswitch: pad, then 8 + 8*n
        p = cpos + 1
        p += (4 - (p % 4)) % 4
        n = struct.unpack_from('>i', code, p + 4)[0]
        return (p + 8 + 8 * n) - cpos
    if op == 0xc4:  # wide
        wop = code[cpos + 1]
        return 4 if wop == 0x84 else 6  # wide iinc: 6; others: 4
    return v

def main():
    if sys.argv[1] == 'dump':
        print(json.dumps(parse(sys.argv[2]), indent=1, sort_keys=True))
    elif sys.argv[1] == 'cmp':
        old, new = parse(sys.argv[2]), parse(sys.argv[3])
        RVALS = {}
        if len(sys.argv) > 4:
            for line in open(sys.argv[4]):
                p = line.split()
                if len(p) == 4:
                    RVALS[(p[1], p[2])] = int(p[3], 16)
        report = {'this': old['this'], 'divergences': []}
        divs = report['divergences']
        if old['this'] != new['this']:
            divs.append('this-class: %s -> %s' % (old['this'], new['this']))
        # jetifier's androidx relocation of support-library FRAGMENTS put
        # Fragment/FragmentManager/FragmentActivity/DialogFragment (and
        # their getSupportFragmentManager results) under androidx/app/
        # in the RELOCATED aar, while compiling against real androidx
        # emits androidx/fragment/app/. Normalize the family both ways.
        def androidxFam(s):
            if s is None:
                return s
            s = s.replace('android/support/v4/', 'androidx/')
            for fam in ('FragmentManager', 'FragmentTransaction', 'Fragment',
                        'DialogFragment', 'FragmentActivity'):
                s = s.replace('androidx/app/' + fam, 'androidx/fragment/app/' + fam)
            # jetifier's old core relocation put FileProvider at
            # androidx/content/; canonical androidx is androidx/core/content/
            s = s.replace('androidx/content/FileProvider', 'androidx/core/content/FileProvider')
            # phase22 families: jetifier relocates support/v4/view widgets
            # to their canonical androidx homes — the naive
            # support/v4/ -> androidx/ mapping above yields
            # androidx/view/ViewPager etc., the real table sends
            # them to androidx/viewpager/widget/ (and the interpolator
            # to androidx/interpolator/view/animation/).
            for fam in ('ViewPager', 'PagerAdapter',
                        'ViewPager$OnPageChangeListener',
                        'ViewPager$SimpleOnPageChangeListener',
                        'ViewPager$SavedState'):
                s = s.replace('androidx/view/' + fam,
                             'androidx/viewpager/widget/' + fam)
            s = s.replace('androidx/view/animation/FastOutSlowInInterpolator',
                         'androidx/interpolator/view/animation/FastOutSlowInInterpolator')
            s = s.replace('androidx/view/animation/LinearInterpolator',
                         'androidx/interpolator/view/animation/LinearInterpolator')
            return s
        # normalize parents: android/support/v4 -> androidx (expected rewrite)
        def norm_parent(p):
            return androidxFam(p) if p else p
        if norm_parent(old['super']) != norm_parent(new['super']):
            divs.append('super: %s -> %s' % (old['super'], new['super']))
        if sorted(norm_parent(x) for x in old['interfaces']) != sorted(norm_parent(x) for x in new['interfaces']):
            divs.append('interfaces: %s -> %s' % (old['interfaces'], new['interfaces']))
        ofields = sorted((f['name'], androidxFam(f['desc']), f['const']) for f in old['fields'])
        nfields = sorted((f['name'], androidxFam(f['desc']), f['const']) for f in new['fields'])
        if ofields != nfields:
            for x in ofields:
                if x not in nfields:
                    divs.append('field missing in new: %r' % (x,))
            for x in nfields:
                if x not in ofields:
                    divs.append('field added in new: %r' % (x,))
        # R constants: ECJ-era aar loads library R fields via getstatic
        # (non-final R), javac against final app R inlines as ldc-int.
        # Equivalence = (getstatic R-field multiset, resolved) vs
        # (ldc-int multiset) — implemented in the walk as pairing.
        ometh = {(m['name'], androidxFam(m['desc'])): m for m in old['methods']}
        nmeth = {(m['name'], androidxFam(m['desc'])): m for m in new['methods']}
        for k in sorted(set(ometh) - set(nmeth)):
            divs.append('method missing in new: %s%s' % k)
        for k in sorted(set(nmeth) - set(ometh)):
            divs.append('method added in new: %s%s' % k)
        def norm_ref(r):
            r = androidxFam(r)
            return r
        for k in sorted(set(ometh) & set(nmeth)):
            o, n = ometh[k], nmeth[k]
            for kind in sorted(set(o['ldc']) | set(n['ldc'])):
                oc, nc = o['ldc'].get(kind, {}), n['ldc'].get(kind, {})
                if kind == 'String':
                    # strings compared by python-str; report by repr to expose ws
                    if oc != nc:
                        allk = set(oc) | set(nc)
                        for s in sorted(allk):
                            if oc.get(s, 0) != nc.get(s, 0):
                                divs.append('%s%s ldc-%s: old=%dx%r new=%dx%r'
                                            % (k[0], k[1], kind, oc.get(s,0), s, nc.get(s,0), s))
                elif kind == 'int':
                    # R-constant form equivalence: ECJ-era aar emitted
                    # getstatic R$id.xxx for library-symbol ids; javac
                    # against the final app R inlines as ldc-int with
                    # the SAME numeric value. Resolve the old side's
                    # R-$-field getstatics through R.txt and fold them
                    # into the old ldc-int multiset before comparing.
                    olds = Counter(oc)
                    news = Counter(nc)
                    ogets = Counter(o.get('gets', {}))
                    for t, c in ogets.items():
                        # t like com/sentaroh/android/Utilities/R$id.log_saveI
                        # (describe_ref = Class.name + desc, desc 'I')
                        if '/R$' in t:
                            tail = t.rsplit('.', 1)[-1]
                            fld = tail[:-1] if tail.endswith('I') else tail
                            typ = t.split('/R$')[-1].split('.')[0]
                            val = RVALS.get((typ, fld))
                            if val is not None:
                                olds[val] = olds.get(val, 0) + c
                    if olds != news:
                        divs.append('%s%s ldc-int: old=%r new=%r'
                                    % (k[0], k[1], dict(olds), dict(news)))
                elif oc != nc:
                    # phase22: Class-kind ldcs participate in the same
                    # androidx relocation family as invokes (e.g.
                    # support/v4/view/ViewPager literal ->
                    # androidx/viewpager/widget/ViewPager)
                    if kind == 'Class':
                        oc2 = {androidxFam(t): c for t, c in oc.items()}
                        nc2 = {androidxFam(t): c for t, c in nc.items()}
                        if oc2 != nc2:
                            divs.append('%s%s ldc-%s: old=%r new=%r' % (k[0], k[1], kind, oc, nc))
                    else:
                        divs.append('%s%s ldc-%s: old=%r new=%r' % (k[0], k[1], kind, oc, nc))
            oinv = Counter({norm_ref(t): c for t, c in o['invokes'].items()})
            ninv = Counter({norm_ref(t): c for t, c in n['invokes'].items()})
            if oinv != ninv:
                allt = set(oinv) | set(ninv)
                for t in sorted(allt):
                    if oinv.get(t, 0) != ninv.get(t, 0):
                        divs.append('%s%s invoke: old=%dx[%s] new=%dx[%s]'
                                    % (k[0], k[1], oinv.get(t,0), t, ninv.get(t,0), t))
        print(json.dumps(report, indent=1))

main()
