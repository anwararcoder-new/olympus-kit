import os, re, shutil, subprocess, sys, xml.etree.ElementTree as ET
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mutants import M
repo, out = sys.argv[1], sys.argv[2]; only = sys.argv[3:]
# private temporary directory of the test JVM, as in test.sh (files of other processes in the
# shared temporary directory cannot reach the watch of the tests)
import tempfile
tmp = tempfile.mkdtemp(prefix='mutation-tmp.')
done = set()
if os.path.exists(out):
    done = {l.split('\t')[1] for l in open(out) if l.strip()}
for fam, mid, desc, edits in M:
    if (only and mid not in only) or mid in done: continue
    saved = {}
    try:
        for f, a, b in edits:
            p = os.path.join(repo, f)
            if p not in saved: saved[p] = open(p, encoding='utf-8').read()
            s = open(p, encoding='utf-8').read()
            assert a in s, (mid, f, a[:40])
            open(p, 'w', encoding='utf-8').write(s.replace(a, b, 1))
        rd = os.path.join(repo, 'basex-core/target/surefire-reports')
        shutil.rmtree(rd, ignore_errors=True)
        r = subprocess.run(['mvn','-o','-B','-q','-ntp','-pl','basex-core','test',
            '-Dsurefire.failIfNoSpecifiedTests=false','-Dtest=MainMemDatabaseef072fTest',
            '-DargLine=-Dorg.basex.segmentthreshold=64 -Djava.io.tmpdir=' + tmp], cwd=repo, capture_output=True, text=True, timeout=1500)
        xmlp = os.path.join(rd, 'TEST-org.basex.core.MainMemDatabaseef072fTest.xml')
        died, passed = [], []
        if not os.path.exists(xmlp):
            died = ['BUILD:' + ((re.findall(r'ERROR.*?\.java.*', r.stdout) or ['no report'])[0][:120])]
        else:
            for c in ET.parse(xmlp).iter('testcase'):
                bad = c.find('failure') is not None or c.find('error') is not None
                (died if bad else passed).append(c.get('name'))
        line = f"{fam}\t{mid}\t{desc}\tdied={','.join(sorted(died)) or '-'}\tpassed={len(passed)}"
        print(line, flush=True)
        with open(out, 'a') as fo: fo.write(line + '\n')
    finally:
        for p, s in saved.items(): open(p, 'w', encoding='utf-8').write(s)
shutil.rmtree(tmp, ignore_errors=True)
