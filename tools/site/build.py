#!/usr/bin/env python3
"""Builds the website's pages, for both places it lives, from one source.

    python3 tools/site/build.py          # writes the pages
    python3 tools/site/build.py --check  # exits 1 when a page is not what the source produces

Sources:  tools/site/src/home.html        the home page (with {{A}} for the assets folder, {{PRIVACY}} for the privacy page)
          tools/site/src/privacy-body.html the privacy policy, word for word: the one text of the policy
          server/public/assets/            the style, the script, the fonts and the pictures (one copy; docs/assets is made from it)
Writes:   Cloudflare (server/public):  index.html, privacy/index.html, 404.html
          GitHub Pages (docs):         index.html, privacy.html, assets/ (a copy of the files the pages use)
The privacy page keeps its address in both places: /privacy/ on Cloudflare, privacy.html on GitHub Pages (the Play Store points at it).
"""
import os, re, shutil, sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
SRC = os.path.join(ROOT, 'tools/site/src')
PUB = os.path.join(ROOT, 'server/public')
DOCS = os.path.join(ROOT, 'docs')

HOME = open(os.path.join(SRC, 'home.html'), encoding='utf-8').read()
POLICY = open(os.path.join(SRC, 'privacy-body.html'), encoding='utf-8').read().strip()

HEAD = re.search(r'<header class="head".*?</header>', HOME, re.S).group(0)
FOOT = re.search(r'<footer class="foot">.*?</footer>', HOME, re.S).group(0)
PLAY_ID = 'https://play.google.com/store/apps/details?id=app.dinacharya.launcher'


def fill(t, a, home, privacy):
    return t.replace('{{A}}', a).replace('{{HOME}}', home).replace('{{PRIVACY}}', privacy)


def inner(t, home):
    """The header and the footer of another page: their section links lead back to the home page."""
    t = t.replace('href="#top"', 'href="%s"' % (home or '#top'))
    if home:
        t = re.sub(r'href="#([a-z-]+)"', lambda m: 'href="%s#%s"' % (home, m.group(1)), t)
    return t


def page(title, desc, body, a, home, privacy, extra_head=''):
    return '''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title>%s</title>
<meta name="description" content="%s">
<meta name="theme-color" content="#FAF7F2">
%s<link rel="icon" href="{{A}}img/logo.svg" type="image/svg+xml">
<link rel="stylesheet" href="{{A}}site.css">
</head>
<body>
<a class="skip" href="#main">Skip to the content</a>

%s

%s

%s

<script src="{{A}}site.js"></script>
</body>
</html>
''' % (title, desc, extra_head, inner(HEAD, home), body, inner(FOOT, home))


def privacy_page(a, home, privacy):
    body = POLICY
    h1 = re.search(r'<h1>(.*?)</h1>', body, re.S).group(1)
    muted = re.search(r'<p class="muted">(.*?)</p>', body, re.S).group(1)
    body = re.sub(r'<h1>.*?</h1>\s*', '', body, count=1, flags=re.S)
    body = re.sub(r'<p class="muted">.*?</p>\s*', '', body, count=1, flags=re.S)
    toc = ''.join('<li><a href="#%s" data-testid="toc-%s">%s</a></li>' % (i, i, t) for i, t in re.findall(r'<h2 id="([^"]+)">(.*?)</h2>', body))
    main = '''<main id="main">
<section class="doc-head"><div class="wrap">
<p class="over">Privacy policy</p>
<h1>%s</h1>
<p class="muted">%s</p>
</div></section>
<div class="wrap doc-grid">
<nav class="toc" aria-label="Contents"><h2>Contents</h2><ol>%s</ol></nav>
<article class="doc" data-testid="privacy-policy">
%s
</article>
</div>
</main>''' % (h1, muted, toc, body)
    t = page('Dinacharya Launcher privacy policy',
             'What Dinacharya Minimalist Launcher does with information, in plain words. Your routine and reports stay on your phone.',
             main, a, home, privacy)
    return fill(t, a, home, privacy)


def lost_page():
    main = '''<main id="main">
<section class="wrap lost">
<p class="over">Page not found</p>
<h1>This page is not here</h1>
<p>The address may have a typo, or the page has moved. The app page has everything: what Dinacharya Launcher does, and the link to Google Play.</p>
<p><a class="pill pill-dark" href="/">Go to the app page</a></p>
</section>
</main>'''
    t = page('Page not found', 'This page is not here.', main, '/assets/', '/', '/privacy/', '<meta name="robots" content="noindex">\n')
    return fill(t, '/assets/', '/', '/privacy/')


def outputs():
    out = {}
    # Cloudflare
    out[os.path.join(PUB, 'index.html')] = fill(HOME, 'assets/', '', 'privacy/')
    out[os.path.join(PUB, 'privacy/index.html')] = privacy_page('../assets/', '../', './')
    out[os.path.join(PUB, '404.html')] = lost_page()
    # GitHub Pages: relative paths only, because the site lives under a folder name
    out[os.path.join(DOCS, 'index.html')] = fill(HOME, 'assets/', '', 'privacy.html')
    out[os.path.join(DOCS, 'privacy.html')] = privacy_page('assets/', 'index.html', 'privacy.html')
    return out


COPY = ['site.css', 'site.js', 'img/logo.svg', 'img/google-play-badge.png']


def assets():
    """The files the pages use, as (from, to) for docs/assets; the fonts are the ones site.css names."""
    names = list(COPY)
    css = open(os.path.join(PUB, 'assets/site.css'), encoding='utf-8').read()
    names += sorted(set(re.findall(r'url\("(fonts/[^"]+)"\)', css)))
    return [(os.path.join(PUB, 'assets', n), os.path.join(DOCS, 'assets', n)) for n in names]


def main():
    check = '--check' in sys.argv
    bad = []
    for path, text in outputs().items():
        have = open(path, encoding='utf-8').read() if os.path.exists(path) else None
        if have != text:
            bad.append(os.path.relpath(path, ROOT))
            if not check:
                os.makedirs(os.path.dirname(path), exist_ok=True)
                open(path, 'w', encoding='utf-8').write(text)
    for src, dst in assets():
        same = os.path.exists(dst) and open(src, 'rb').read() == open(dst, 'rb').read()
        if not same:
            bad.append(os.path.relpath(dst, ROOT))
            if not check:
                os.makedirs(os.path.dirname(dst), exist_ok=True)
                shutil.copyfile(src, dst)
    if check:
        if bad:
            print('not what the source produces: ' + ', '.join(bad) + '. Run python3 tools/site/build.py')
            sys.exit(1)
        print('the pages match the source')
    else:
        print('wrote' if bad else 'nothing to change', ', '.join(bad))


if __name__ == '__main__':
    main()
