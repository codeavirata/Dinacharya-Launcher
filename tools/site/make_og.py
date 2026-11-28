#!/usr/bin/env python3
"""Draws the picture a link to the site shows (1200 x 630) from tools/site/og.html with the browser that is installed here."""
import os
from playwright.sync_api import sync_playwright

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'server/public/assets/img/og.png')

with sync_playwright() as p:
    b = p.chromium.launch()
    pg = b.new_page(viewport={'width': 1200, 'height': 630}, device_scale_factor=1)
    pg.goto('file://' + os.path.join(ROOT, 'tools/site/og.html'))
    pg.wait_for_timeout(600)
    pg.screenshot(path=OUT)
    b.close()
print('wrote', os.path.relpath(OUT, ROOT), os.path.getsize(OUT), 'bytes')
