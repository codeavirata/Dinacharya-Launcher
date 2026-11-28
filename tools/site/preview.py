#!/usr/bin/env python3
"""Builds a one-page copy of the website for a private preview (a hosted page that has no folders of its own).

    python3 tools/site/preview.py OUT_DIR

OUT_DIR/page.html has the style, the day data and the script inside it, and the three fonts as data: addresses; OUT_DIR/assets/img/...
holds the pictures at the same relative paths the page uses. The real site (server/public) is not touched.
"""
import base64, os, re, shutil, sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
PUB = os.path.join(ROOT, 'server/public')


def read(p):
    return open(os.path.join(PUB, p), encoding='utf-8').read()


def main():
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(2)
    out = os.path.abspath(sys.argv[1])
    os.makedirs(out, exist_ok=True)
    html = read('index.html')

    title = re.search(r'<title>(.*?)</title>', html, re.S).group(1)
    desc = re.search(r'<meta name="description" content="(.*?)">', html, re.S).group(1)
    body = re.search(r'<body>(.*)</body>', html, re.S).group(1)
    body = re.sub(r'<script src="assets/[a-z]+\.js"></script>\s*', '', body)

    css = read('assets/site.css')

    def font(m):
        path = os.path.join(PUB, 'assets', m.group(1))
        data = base64.b64encode(open(path, 'rb').read()).decode('ascii')
        return 'url("data:font/woff;base64,%s")' % data
    css = re.sub(r'url\("(fonts/[^"]+\.woff)"\)', font, css)
    css = ':root { color-scheme: dark; }\n' + css

    js = read('assets/data.js') + '\n' + read('assets/site.js')
    for part in (css, js):
        assert '</style' not in part.lower() and '</script' not in part.lower(), 'a closing tag inside the inlined text'

    page = ('<title>%s</title>\n'
            '<meta name="claude:viewport-fit-sides" content="cover">\n'
            '<meta name="description" content="%s">\n'
            '<script>document.documentElement.className += " js";</script>\n'
            '<style>\n%s\n</style>\n'
            '%s\n'
            '<script>\n%s\n</script>\n') % (title, desc, css, body, js)
    open(os.path.join(out, 'page.html'), 'w', encoding='utf-8').write(page)

    dst = os.path.join(out, 'assets/img')
    if os.path.exists(dst):
        shutil.rmtree(dst)
    shutil.copytree(os.path.join(PUB, 'assets/img'), dst)
    files = []
    for dp, _, fs in os.walk(dst):
        for f in sorted(fs):
            files.append(os.path.relpath(os.path.join(dp, f), out))
    total = sum(os.path.getsize(os.path.join(out, f)) for f in files) + os.path.getsize(os.path.join(out, 'page.html'))
    print('page.html %.2f MB, %d picture files, %.1f MB in all' % (os.path.getsize(os.path.join(out, 'page.html')) / 1e6, len(files), total / 1e6))


if __name__ == '__main__':
    main()
