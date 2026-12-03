#!/usr/bin/env python3
"""Fail if a plugin jar uses server-API members that a given Minecraft version doesn't have.

Usage: api-scan.py <plugin.jar> <classpath file> <label> [allowlist]

The classpath file lists the server-API jars for one Minecraft version, separated by the platform's path
separator (the output of `mvn dependency:build-classpath`, see api-classpath.sh). Every field and method the
plugin jar references in org.bukkit, io.papermc, net.kyori and the like is looked up in those jars, through
superclasses and interfaces. A reference that isn't there would throw NoSuchMethodError, NoSuchFieldError or
NoClassDefFoundError on that version the first time it runs.

Not every such reference is a bug: some are only reached after a runtime version check. Those are accepted
in two ways:
  - whole classes that are only loaded on versions that have what they use (GATED below), and
  - single references listed in the allowlist file, each with the reason it is safe.
Anything else fails the scan (exit 1).
"""
import os
import struct
import sys
import zipfile
from collections import defaultdict

API_PREFIXES = ('org/bukkit/', 'io/papermc/', 'com/destroystokyo/', 'net/kyori/', 'net/md_5/bungee/', 'org/spigotmc/')

# Classes that are only loaded on servers that have what they reference (checked at runtime before use).
GATED = (
    # XSeries checks the server version itself before touching version-specific API.
    'com/hazebyte/libs/xseries/',
    'com/hazebyte/libs/slikey/effectlib/util/versions/ParticleDisplay_',
    'com/hazebyte/libs/slikey/effectlib/util/versions/ColorParser_',
    'com/hazebyte/crate/cratereloaded/provider/holographic/fancy/',
    'com/hazebyte/libs/aikar/acf/ACFPaperScheduler',
    'com/hazebyte/libs/aikar/acf/BukkitCommandContexts_1_12',
    'com/hazebyte/libs/aikar/acf/ProxyCommandMap',
    'com/hazebyte/crate/cratereloaded/util/item/HeadTexture$PaperProfiles',
    'com/hazebyte/crate/cratereloaded/compat/PotionCompat$PotionDataApi',
    'com/hazebyte/crate/cratereloaded/compat/PotionCompat$LegacyPotions',
    'com/hazebyte/crate/cratereloaded/listener/inventory/ShulkerBoxListener',
    # Only loaded when MiniMessage is on the server (MiniMessageText checks for it first).
    'com/hazebyte/crate/cratereloaded/compat/MiniMessageText$Adventure',
    # Only loaded on Folia (Scheduler checks for it first).
    'com/hazebyte/crate/cratereloaded/compat/Scheduler$Folia',
    'com/hazebyte/libs/aikar/acf/ACFFoliaScheduler',
)

# Methods API types inherit from JDK supertypes. API constants are never inherited from the JDK, so fields
# found nowhere in the API are missing.
JDK_METHODS = {
    'java/lang/Object': {'hashCode', 'equals', 'toString', 'getClass', 'clone', 'notify', 'notifyAll', 'wait',
                         'finalize'},
    'java/lang/Enum': {'name', 'ordinal', 'compareTo', 'getDeclaringClass', 'valueOf', 'describeConstable',
                       'hashCode', 'equals', 'toString', 'getClass'},
    'java/lang/Comparable': {'compareTo'},
    'java/lang/Iterable': {'iterator', 'forEach', 'spliterator'},
    'java/lang/Cloneable': set(),
    'java/io/Serializable': set(),
}


def parse(data):
    """Returns (name, super, interfaces, is_interface, methods{(n,d)}, fields{(n,d)}, refs[(kind, owner, n, d)])."""
    pos = 10
    count = struct.unpack('>H', data[8:10])[0]
    cp = [None] * count
    i = 1
    while i < count:
        tag = data[pos]
        if tag == 1:
            ln = struct.unpack('>H', data[pos + 1:pos + 3])[0]
            cp[i] = ('utf8', data[pos + 3:pos + 3 + ln].decode('utf-8', 'replace'))
            pos += 3 + ln
        elif tag in (3, 4):
            pos += 5
        elif tag in (5, 6):
            pos += 9
            i += 1
        elif tag == 7:
            cp[i] = ('class', struct.unpack('>H', data[pos + 1:pos + 3])[0])
            pos += 3
        elif tag in (8, 16, 19, 20):
            pos += 3
        elif tag in (9, 10, 11):
            a, b = struct.unpack('>HH', data[pos + 1:pos + 5])
            cp[i] = ({9: 'field', 10: 'method', 11: 'imethod'}[tag], a, b)
            pos += 5
        elif tag == 12:
            a, b = struct.unpack('>HH', data[pos + 1:pos + 5])
            cp[i] = ('nat', a, b)
            pos += 5
        elif tag == 15:
            pos += 4
        elif tag in (17, 18):
            pos += 5
        else:
            raise ValueError('bad constant pool tag %d' % tag)
        i += 1

    def utf(idx):
        return cp[idx][1]

    def cls(idx):
        return utf(cp[idx][1])

    access, this, sup = struct.unpack('>HHH', data[pos:pos + 6])
    pos += 6
    n_if = struct.unpack('>H', data[pos:pos + 2])[0]
    pos += 2
    ifaces = [cls(struct.unpack('>H', data[pos + 2 * k:pos + 2 * k + 2])[0]) for k in range(n_if)]
    pos += 2 * n_if

    def members():
        nonlocal pos
        out = set()
        n = struct.unpack('>H', data[pos:pos + 2])[0]
        pos += 2
        for _ in range(n):
            _, ni, di, ac = struct.unpack('>HHHH', data[pos:pos + 8])
            pos += 8
            out.add((utf(ni), utf(di)))
            for _ in range(ac):
                ln = struct.unpack('>I', data[pos + 2:pos + 6])[0]
                pos += 6 + ln
        return out

    fields = members()
    methods = members()
    refs = []
    for entry in cp:
        if entry and entry[0] in ('field', 'method', 'imethod'):
            nat = cp[entry[2]]
            refs.append((entry[0], cls(entry[1]), utf(nat[1]), utf(nat[2])))
    return cls(this), (cls(sup) if sup else None), ifaces, bool(access & 0x0200), methods, fields, refs


def load_api(classpath_file):
    api = {}
    jars = [j.strip() for j in open(classpath_file).read().strip().split(os.pathsep)]
    for jar in jars:
        if not jar.endswith('.jar'):
            continue
        with zipfile.ZipFile(jar) as z:
            for n in z.namelist():
                if n.endswith('.class') and n.startswith(API_PREFIXES):
                    name, sup, ifaces, is_if, methods, fields, _ = parse(z.read(n))
                    api.setdefault(name, (sup, ifaces, is_if, methods, fields))
    if not api:
        sys.exit('no server-API classes found in ' + classpath_file)
    return api


def resolves(api, owner, name, desc, field, seen=None):
    """True if found, False if missing, None if the chain reaches a JDK type this script doesn't know."""
    seen = seen or set()
    if owner in seen:
        return False
    seen.add(owner)
    if owner not in api:
        if owner.startswith(API_PREFIXES) or field:
            return False
        known = JDK_METHODS.get(owner)
        if known is None:
            return None
        return name in known or name in JDK_METHODS['java/lang/Object']
    sup, ifaces, _, methods, fields = api[owner]
    if (name, desc) in (fields if field else methods):
        return True
    unknown = False
    for parent in ([sup] if sup else []) + ifaces:
        r = resolves(api, parent, name, desc, field, seen)
        if r:
            return True
        if r is None:
            unknown = True
    return None if unknown else False


def is_gated(src):
    if src.startswith(GATED):
        return True
    # javac's enum switch tables (Outer$1): each constant lookup is wrapped in try/catch NoSuchFieldError.
    return src.count('$') == 1 and src.rsplit('$', 1)[1].isdigit()


def load_allowlist(path):
    """Lines of 'owner member' (member = name+descriptor, or empty for a missing class) # reason."""
    allowed = set()
    if not path:
        return allowed
    for line in open(path):
        line = line.split('#', 1)[0].strip()
        if line:
            parts = line.split()
            allowed.add((parts[0], parts[1] if len(parts) > 1 else ''))
    return allowed


def scan(plugin, api):
    problems = defaultdict(set)
    with zipfile.ZipFile(plugin) as z:
        for n in z.namelist():
            if not n.endswith('.class') or n.startswith('META-INF/'):
                continue
            src, _, _, _, _, _, refs = parse(z.read(n))
            if is_gated(src):
                continue
            for kind, owner, name, desc in refs:
                if not owner.startswith(API_PREFIXES):
                    continue
                if owner not in api:
                    problems[('missing class', owner, '')].add(src)
                    continue
                is_if = api[owner][2]
                if kind == 'method' and is_if:
                    problems[('class became interface', owner, name + desc)].add(src)
                elif kind == 'imethod' and not is_if:
                    problems[('interface became class', owner, name + desc)].add(src)
                if name in ('<init>', '<clinit>') and kind != 'field':
                    found = (name, desc) in api[owner][3]
                else:
                    found = resolves(api, owner, name, desc, kind == 'field')
                if found is False:
                    problems[('missing ' + ('field' if kind == 'field' else 'method'), owner, name + desc)].add(src)
                elif found is None:
                    problems[('unverified (inherits from an unlisted JDK type)', owner, name + desc)].add(src)
    return problems


def main():
    if len(sys.argv) < 4:
        sys.exit(__doc__)
    plugin, cp_file, label = sys.argv[1:4]
    allowed = load_allowlist(sys.argv[4] if len(sys.argv) > 4 else None)
    problems = scan(plugin, load_api(cp_file))
    failing = {k: v for k, v in problems.items() if (k[1], k[2]) not in allowed}
    print('%s: %d references to API this version lacks, %d of them allowlisted'
          % (label, len(problems), len(problems) - len(failing)))
    for (what, owner, member), srcs in sorted(failing.items()):
        print('  FAIL %s: %s %s' % (what, owner, member))
        for s in sorted(srcs)[:4]:
            print('        from', s)
    if failing:
        print('Guard each reference with a version check (and gate or allowlist it), or stop using it.')
        return 1
    print('OK: every unguarded API reference exists on ' + label)
    return 0


if __name__ == '__main__':
    sys.exit(main())
