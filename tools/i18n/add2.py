#!/usr/bin/env python3
"""add2.py <code> : reads lines "id|translation" from stdin and appends them as "id TAB translation" to work2/<code>.tsv (skips ids already there)."""
import os, sys
code = sys.argv[1]
path = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'work2', code + '.tsv')
have = set()
if os.path.exists(path):
    for l in open(path, encoding='utf-8'):
        if '\t' in l:
            have.add(int(l.split('\t', 1)[0]))
n = 0
with open(path, 'a', encoding='utf-8', newline='\n') as f:
    for line in sys.stdin:
        line = line.rstrip('\n')
        if not line.strip():
            continue
        i, t = line.split('|', 1)
        i = int(i)
        if i in have:
            print('skip duplicate id', i)
            continue
        f.write('%d\t%s\n' % (i, t))
        have.add(i)
        n += 1
print(code, 'added', n, 'total', len(have))
