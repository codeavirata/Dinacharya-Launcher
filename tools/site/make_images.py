#!/usr/bin/env python3
"""Turns the pictures from the emulator run (branch shots-out of the app's repository) into the small WebP files the website uses.

    python3 tools/site/make_images.py PICTURES_DIR [--only-missing]

PICTURES_DIR is a checkout of shots-out (folders 00-first-run, site-a-graphite-en, site-b-paper-en, d-other-screens ...). Every picture
becomes server/public/assets/img/shots/<name>.webp, 600 x 1333, and the script then checks that every picture the pages ask for is there.
The pictures are taken from the real app on an emulator (app/src/shots, branch shots-run); nothing in them is drawn by hand.
"""
import os, re, sys, glob
from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'server/public/assets/img/shots')
SIZE = (600, 1333)

# final name -> (folder, picture name in that folder)
A, B, D, F = 'site-a-graphite-en', 'site-b-paper-en', 'd-other-screens', '00-first-run'
MAP = {
    'alarm-slot': (D, 'alarm-slot'), 'alarm-wake': (D, 'alarm-wake'), 'alarm-bedtime': (D, 'alarm-bedtime'),
    'alarm-reask': (D, 'alarm-reask'), 'alarm-plan-ask': (D, 'alarm-plan-ask'),
    'routine-exam': (A, 'routine-exam'), 'routine-templates': (A, 'routine-templates'), '02-routine': (A, '02-routine'),
    'routine-slot-open': (A, 'routine-slot-open'), 'routine-share': (A, 'routine-share'),
    'home-screen': (D, 'home-screen'), 'home-screen-apps': (D, 'home-screen-apps'), '01-home': (A, '01-home'),
    'home-finish': (A, 'home-finish'), 'home-break': (A, 'home-break'), 'home-adjust-time': (A, 'home-adjust-time'),
    'home-change-plan': (A, 'home-change-plan'), 'home-todo': (A, 'home-todo'), 'home-day-off': (A, 'home-day-off'),
    'pause': (D, 'pause'), 'pause-strict': (D, 'pause-strict'), 'lock-timed': (D, 'lock-timed'), 'lock-type': (D, 'lock-type'),
    'lock-strict': (D, 'lock-strict'),
    'focus-settings-pauses': (D, 'focus-settings-pauses'), 'focus-settings-locks': (D, 'focus-settings-locks'),
    'focus-settings-quiet': (D, 'focus-settings-quiet'), 'focus-settings-use': (D, 'focus-settings-use'),
    '03-insights': (A, '03-insights'), 'insights-new-goal': (A, 'insights-new-goal'), 'performance': (A, 'performance'),
    'report-yesterday': (D, 'report-yesterday'), 'settings-language': (A, 'settings-language'), '04-backup': (A, '04-backup'),
    'invite': (D, 'invite'), 'setup-picked': (F, 'setup-picked'), 'tour-2': (F, 'tour-2'),
    'look-dark': (A, '01-home'), 'look-light': (B, '01-home'),
}


def find(src, folder, name):
    pat = re.compile(r'^%s-\d{3}-%s\.png$' % (re.escape(folder), re.escape(name)))
    for f in sorted(os.listdir(os.path.join(src, folder))):
        if pat.match(f):
            return os.path.join(src, folder, f)
    # the first-run pictures are named run-NNN-name in some folders: allow any prefix
    pat2 = re.compile(r'^.*-\d{3}-%s\.png$' % re.escape(name))
    for f in sorted(os.listdir(os.path.join(src, folder))):
        if pat2.match(f):
            return os.path.join(src, folder, f)
    return None


def main():
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(2)
    src = sys.argv[1]
    only_missing = '--only-missing' in sys.argv
    os.makedirs(OUT, exist_ok=True)
    missing = []
    for final, (folder, name) in sorted(MAP.items()):
        dst = os.path.join(OUT, final + '.webp')
        if only_missing and os.path.exists(dst):
            continue
        f = find(src, folder, name)
        if not f:
            missing.append('%s (%s / %s)' % (final, folder, name))
            continue
        im = Image.open(f).convert('RGB')
        if im.size != (1080, 2400):
            print('note: %s is %s, not 1080x2400' % (f, im.size))
        im = im.resize(SIZE, Image.LANCZOS)
        im.save(dst, 'WEBP', quality=80, method=6)
    total = sum(os.path.getsize(p) for p in glob.glob(OUT + '/*.webp'))
    print('wrote %d pictures, %.1f MB' % (len(glob.glob(OUT + '/*.webp')), total / 1e6))
    if missing:
        print('NOT FOUND in the run:')
        for m in missing:
            print('  ', m)
    # every picture a page asks for must exist
    need = set()
    for page in glob.glob(os.path.join(ROOT, 'server/public/**/*.html'), recursive=True):
        txt = open(page, encoding='utf-8').read()
        need.update(re.findall(r'assets/img/shots/([A-Za-z0-9_-]+)\.webp', txt))
    js = open(os.path.join(ROOT, 'server/public/assets/site.js'), encoding='utf-8').read()
    need.update(re.findall(r'assets/img/shots/([A-Za-z0-9_-]+)\.webp', js))
    gone = sorted(n for n in need if not os.path.exists(os.path.join(OUT, n + '.webp')))
    if gone:
        print('PAGES ASK FOR PICTURES THAT DO NOT EXIST:', ', '.join(gone))
        sys.exit(1)
    print('every picture the pages ask for exists (%d)' % len(need))


if __name__ == '__main__':
    main()
