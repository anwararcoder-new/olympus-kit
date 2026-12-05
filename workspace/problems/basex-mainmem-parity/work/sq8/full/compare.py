# Compares surefire report directories: python3 -I compare.py <solution.reports> <base.reports>
import glob, sys, xml.etree.ElementTree as ET
def load(d):
    r = {}
    for f in glob.glob(d + '/TEST-*.xml'):
        t = ET.parse(f).getroot()
        cases = {}
        for c in t.iter('testcase'):
            st = 'pass'
            if c.find('failure') is not None: st = 'fail'
            elif c.find('error') is not None: st = 'error'
            elif c.find('skipped') is not None: st = 'skip'
            cases[c.get('classname') + '#' + c.get('name')] = st
        r[t.get('name')] = cases
    return r
s, b = load(sys.argv[1]), load(sys.argv[2])
print('classes sol', len(s), 'base', len(b))
print('only in base:', sorted(set(b) - set(s)))
print('only in sol:', sorted(set(s) - set(b)))
n = 0
for cls in sorted(set(s) | set(b)):
    sc, bc = s.get(cls, {}), b.get(cls, {})
    for k in sorted(set(sc) | set(bc)):
        if k in sc and k in bc: n += 1
        if sc.get(k) != bc.get(k):
            print('DIFF', k, 'sol=', sc.get(k), 'base=', bc.get(k))
print('cases in both:', n, 'total sol:', sum(len(c) for c in s.values()))
bad = [(k, v) for c in s.values() for k, v in c.items() if v in ('fail', 'error')]
print('solution failures:', bad)
print('solution skips:', [k for c in s.values() for k, v in c.items() if v == 'skip'])
