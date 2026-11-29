#!/usr/bin/env python3
"""Writes server/public/assets/data.js for the website from the app itself, so the page never says something the app does not:
the six ready-made days (RoutineTemplates.java) and the real translations of a few words of the home screen (assets/lang/*.tsv).

    python3 tools/site/gen_data.py          (run from the repository root; rerun when a template or a translation changes)
"""
import json, os, re, sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
SRC = os.path.join(ROOT, 'app/src/main/java/app/dinacharya/wallpaper/RoutineTemplates.java')
LANG = os.path.join(ROOT, 'app/src/main/assets/lang')
OUT = os.path.join(ROOT, 'server/public/assets/data.js')

CHIP = {'UPSC Civil Services': 'UPSC', 'SSC / Banking': 'SSC / Banking', 'Board exams (school)': 'Board exams',
        'JEE / NEET': 'JEE / NEET', 'College': 'College', 'Working professional': 'Working'}
KIND = {'T': 'task', 'R': 'rest', 'M': 'meal', 'P': 'personal'}

src = open(SRC, encoding='utf-8').read()
days = []
for m in re.finditer(r'new Def\("([^"]+)", "([^"]+)", (\d+), new Object\[\]\[\]\{(.*?)\}\),?\s*(?=new Def|\};)', src, re.S):
    name, about, wake, body = m.group(1), m.group(2), int(m.group(3)), m.group(4)
    slots = [{'k': KIND[k], 't': t, 'm': int(mins), 's': sub}
             for k, t, mins, sub in re.findall(r'\{([PTMR]), "([^"]+)", (\d+), "([^"]+)"\}', body)]
    used = sum(s['m'] for s in slots)
    slots.append({'k': 'sleep', 't': 'Sleep', 'm': 1440 - used, 's': 'Sleep'})
    assert sum(s['m'] for s in slots) == 1440, name
    days.append({'id': re.sub(r'[^a-z]+', '-', name.lower()).strip('-'), 'name': name, 'chip': CHIP[name], 'about': about,
                 'wake': wake, 'slots': slots})
assert len(days) == 6, len(days)

WORDS = ['Good morning', 'Finish', 'Break', 'Adjust time', 'Change plan', 'To-do', 'Day off', 'Go back', 'Open anyway',
         'Home', 'Routine', 'Insights', 'Backup', 'Settings', 'Start my day', 'Plan kept', 'Focus']
CODES = [('en', 'English', 'English'), ('hi', 'हिन्दी', 'Hindi'), ('mr', 'मराठी', 'Marathi'), ('gu', 'ગુજરાતી', 'Gujarati'),
         ('bn', 'বাংলা', 'Bengali'), ('ta', 'தமிழ்', 'Tamil'), ('te', 'తెలుగు', 'Telugu'),
         ('fr', 'Français', 'French'), ('it', 'Italiano', 'Italian'), ('ru', 'Русский', 'Russian'), ('de', 'Deutsch', 'German'),
         ('es', 'Español', 'Spanish'), ('id', 'Bahasa Indonesia', 'Indonesian'), ('pt', 'Português', 'Portuguese'),
         ('ar', 'العربية', 'Arabic')]
langs = []
for code, native, english in CODES:
    table = {}
    if code != 'en':
        for line in open(os.path.join(LANG, code + '.tsv'), encoding='utf-8'):
            line = line.rstrip('\n')
            if '\t' in line:
                k, v = line.split('\t', 1)
                table[k] = v
    words = {}
    for w in WORDS:
        words[w] = w if code == 'en' else table.get(w, '')
        if code != 'en':
            assert words[w], (code, w)
    langs.append({'code': code, 'native': native, 'english': english, 'w': words})

data = {'days': days, 'langs': langs}
with open(OUT, 'w', encoding='utf-8') as f:
    f.write('/* Made by tools/site/gen_data.py from RoutineTemplates.java and assets/lang/*.tsv. Do not edit by hand. */\n')
    f.write('window.DINA = ' + json.dumps(data, ensure_ascii=False, separators=(',', ':')) + ';\n')
print('wrote', OUT, os.path.getsize(OUT), 'bytes;', len(days), 'days,', len(langs), 'languages')
