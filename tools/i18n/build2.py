#!/usr/bin/env python3
"""
Builds the language files of the eight languages added after the first six (fr it ru de es id pt ar) from work2/<code>.tsv.

  python3 tools/i18n/build2.py              checks and builds every language that has a work file
  python3 tools/i18n/build2.py --check      only checks (no files written); prints what is missing or wrong

new_en.tsv        "id TAB English" for every text (escapes as in the language files: \\n is a new line)
work2/<code>.tsv  "id TAB translation" ({1} {2} marks and \\n kept exactly; digits 0-9 in every language, also Arabic)
The language file gets every pair, then the same pairs without the marks at their ends (as build.py does for the first six).
This does not touch the first six languages' files.
"""
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import build as b1   # strip_edges, MARK, esc helpers

ASSETS = b1.ASSETS
LANGS = ['fr', 'it', 'ru', 'de', 'es', 'id', 'pt', 'ar']
DIG = {}
for zero in (0x0660, 0x06F0):   # Arabic-Indic and Persian digits
    for d in range(10):
        DIG[chr(zero + d)] = str(d)


def latin(s):
    return ''.join(DIG.get(c, c) for c in s)


def typo(code, t):
    """Language typography: French puts a non-breaking space before ? ! : ; and inside « »."""
    if code == 'fr':
        t = re.sub(r' ([?!:;»])', '\u00a0\\1', t)
        t = t.replace('« ', '«\u00a0')
    return t


def read_pairs(path):
    out = {}
    if not os.path.exists(path):
        return out
    for line in open(path, encoding='utf-8'):
        line = line.rstrip('\n')
        if not line or line.startswith('#') or '\t' not in line:
            continue
        i, t = line.split('\t', 1)
        out[int(i)] = t
    return out


def check_and_build(code, en, write):
    work = read_pairs(os.path.join(HERE, 'work2', code + '.tsv'))
    problems = []
    rows = []
    seen = {}
    for i in sorted(en):
        if i not in work:
            problems.append('missing id %d' % i)
            continue
        tr = typo(code, latin(work[i]).strip())
        e = en[i]
        if not tr:
            problems.append('empty id %d' % i)
            continue
        if sorted(b1.MARK.findall(e)) != sorted(b1.MARK.findall(tr)):
            problems.append('marks differ id %d: %r -> %r' % (i, e[:50], tr[:50]))
            continue
        if e.count('\\n') != tr.count('\\n'):
            problems.append('line breaks differ id %d: %r' % (i, e[:50]))
            continue
        if '\t' in tr or tr.startswith('#'):
            problems.append('bad character id %d' % i)
            continue
        k = e.strip()
        if k in seen and seen[k] != tr:
            problems.append('same English, two translations id %d' % i)
            continue
        if k in seen:
            continue
        seen[k] = tr
        rows.append((k, tr))
    extra = []
    for k, tr in list(rows):
        raw = k.replace('\\n', '\n')
        k2 = b1.esc(b1.strip_edges(raw))
        t2 = b1.strip_edges(tr.replace('\\n', '\n')).replace('\n', '\\n')
        if k2 and t2 and k2 != k and k2 not in seen and not k2.startswith('#'):
            seen[k2] = t2
            extra.append((k2, t2))
    if write and not problems:
        path = os.path.join(ASSETS, code + '.tsv')
        with open(path, 'w', encoding='utf-8', newline='\n') as f:
            f.write('# Dinacharya, language file "%s": English text TAB translation. Built by tools/i18n/build2.py\n' % code)
            for k, t in rows:
                f.write('%s\t%s\n' % (k, t))
            f.write('# the same texts without the marks at their ends\n')
            for k, t in extra:
                f.write('%s\t%s\n' % (k, t))
    return len(work), len(rows), len(extra), problems


def main():
    en = read_pairs(os.path.join(HERE, 'new_en.tsv'))
    only = [a for a in sys.argv[1:] if not a.startswith('--')]
    bad = 0
    for code in (only or LANGS):
        if not os.path.exists(os.path.join(HERE, 'work2', code + '.tsv')):
            continue
        n, r, e, problems = check_and_build(code, en, '--check' not in sys.argv)
        miss = sum(1 for p in problems if p.startswith('missing'))
        other = [p for p in problems if not p.startswith('missing')]
        print('%s: %d of %d translated, %d problems%s' % (code, n, len(en), len(other), ('' if '--check' in sys.argv else (' (built %d + %d)' % (r, e) if not problems else ' (not built: %d missing)' % miss))))
        for p in other[:20]:
            print('   PROBLEM', p)
        bad += len(other)
    sys.exit(1 if bad else 0)


if __name__ == '__main__':
    main()
