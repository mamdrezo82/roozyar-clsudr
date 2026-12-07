#!/usr/bin/env python3
"""Single source of truth for all app texts.

Edit tools/i18n/translations.csv (one row per text, one column per language),
then run:   python3 tools/i18n/generate.py
It rewrites app/src/main/res/values*/strings.xml and lang-packs/<code>.json.
Use --import to rebuild the CSV from the current strings.xml files (one-off).
"""
import csv, json, os, re, sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
CSV = os.path.join(ROOT, 'tools', 'i18n', 'translations.csv')
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res')
PACKS = os.path.join(ROOT, 'lang-packs')
DEFAULT = 'fa'   # lives in res/values (the fallback language)
BUNDLED = ['fa', 'en', 'ar']   # built into the app; every other column is download-only
NAMES = {'fa': 'فارسی', 'en': 'English', 'ar': 'العربية', 'tr': 'Türkçe', 'es': 'Español', 'ur': 'اردو',
         'fr': 'Français', 'de': 'Deutsch', 'ru': 'Русский', 'hi': 'हिन्दी'}


def xml_dir(code):
    return os.path.join(RES, 'values' if code == DEFAULT else f'values-{code}')


def unescape(v):
    if len(v) >= 2 and v[0] == '"' and v[-1] == '"':
        v = v[1:-1]
    return (v.replace("\\'", "'").replace('\\"', '"').replace('\\@', '@').replace('\\?', '?')
             .replace('&lt;', '<').replace('&gt;', '>').replace('&amp;', '&'))


def escape(v):
    t = v.replace('&', '&amp;').replace('<', '&lt;').replace("'", "\\'").replace('"', '\\"')
    if t[:1] in '@?':
        t = '\\' + t
    if t != t.strip(' '):
        t = '"' + t + '"'
    return t


def do_import():
    langs = [DEFAULT] + sorted(d.split('-', 1)[1] for d in os.listdir(RES)
                               if re.fullmatch(r'values-[a-z]{2,3}', d))
    data, order = {}, []
    for code in langs:
        path = os.path.join(xml_dir(code), 'strings.xml')
        for k, v in re.findall(r'<string name="([^"]+)">(.*?)</string>', open(path, encoding='utf8').read(), re.S):
            if k not in data:
                data[k] = {}; order.append(k)
            data[k][code] = unescape(v)
    with open(CSV, 'w', encoding='utf8', newline='') as f:
        w = csv.writer(f); w.writerow(['key'] + langs)
        for k in order:
            w.writerow([k] + [data[k].get(c, '') for c in langs])
    print('imported', len(order), 'keys,', langs)


def do_generate():
    rows = list(csv.DictReader(open(CSV, encoding='utf8', newline='')))
    langs = [c for c in rows[0].keys() if c != 'key']
    problems = []
    for code in langs:
        out = ['<resources>']
        pack = {}
        for r in rows:
            v = r[code]
            if v == '':
                if code != DEFAULT and r[DEFAULT] != '':
                    problems.append(f'[{code}] missing: {r["key"]}')
                continue
            if sorted(re.findall(r'%\d\$s', v)) != sorted(re.findall(r'%\d\$s', r[DEFAULT])):
                problems.append(f'[{code}] placeholders differ: {r["key"]}')
            out.append(f'    <string name="{r["key"]}">{escape(v)}</string>')
            pack[r['key']] = v
        out.append('</resources>')
        if code in BUNDLED:
            os.makedirs(xml_dir(code), exist_ok=True)
            open(os.path.join(xml_dir(code), 'strings.xml'), 'w', encoding='utf8').write('\n'.join(out) + '\n')
        pack['_name'] = NAMES.get(code, code)
        os.makedirs(PACKS, exist_ok=True)
        json.dump(pack, open(os.path.join(PACKS, f'{code}.json'), 'w', encoding='utf8'),
                  ensure_ascii=False, indent=0, sort_keys=True)
    json.dump({'languages': [{'code': c, 'name': NAMES.get(c, c)} for c in langs if c not in BUNDLED]},
              open(os.path.join(PACKS, 'index.json'), 'w', encoding='utf8'), ensure_ascii=False, indent=1)
    print('generated', len(rows), 'keys for', langs)
    for p in problems:
        print('WARNING', p)
    return 1 if problems else 0


if __name__ == '__main__':
    if '--import' in sys.argv:
        do_import()
    else:
        sys.exit(do_generate())
