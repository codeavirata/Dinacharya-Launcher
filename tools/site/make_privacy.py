#!/usr/bin/env python3
"""Builds server/public/privacy/index.html from docs/privacy.html, so the policy has one source and the website's copy cannot drift.

    python3 tools/site/make_privacy.py          # writes the page
    python3 tools/site/make_privacy.py --check  # exits 1 when the page is not what the policy would produce

The words of the policy are copied as they are; only the shell around them (header, colours) is the website's.
"""
import os, re, sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
SRC = os.path.join(ROOT, 'docs/privacy.html')
OUT = os.path.join(ROOT, 'server/public/privacy/index.html')

SHELL = '''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title>Dinacharya Minimalist Launcher privacy policy</title>
<meta name="description" content="What Dinacharya Minimalist Launcher does with information, in plain words. Your routine and reports stay on your phone.">
<meta name="theme-color" content="#0B1F1D">
<link rel="icon" href="../assets/img/logo.svg" type="image/svg+xml">
<link rel="stylesheet" href="../assets/doc.css">
</head>
<body>
<header class="top">
  <div class="top-in">
    <a class="brand" href="../" aria-label="Dinacharya Minimalist Launcher, home"><img src="../assets/img/logo.svg" alt="" width="34" height="34"><span>Dinacharya</span></a>
    <a class="back" href="../">Back to the app page</a>
  </div>
</header>
<main>
%s
</main>
</body>
</html>
'''


def build():
    src = open(SRC, encoding='utf-8').read()
    m = re.search(r'<main>\s*(.*?)\s*</main>', src, re.S)
    if not m:
        sys.exit('no <main> in docs/privacy.html')
    body = m.group(1)
    body = re.sub(r'(<table>.*?</table>)', r'<div class="table-wrap">\1</div>', body, flags=re.S)
    return SHELL % body


def main():
    page = build()
    if '--check' in sys.argv:
        have = open(OUT, encoding='utf-8').read() if os.path.exists(OUT) else ''
        if have != page:
            print('server/public/privacy/index.html is not what docs/privacy.html produces: run tools/site/make_privacy.py')
            sys.exit(1)
        print('privacy page matches the policy')
        return
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    open(OUT, 'w', encoding='utf-8').write(page)
    print('wrote', os.path.relpath(OUT, ROOT), len(page), 'bytes')


if __name__ == '__main__':
    main()
