"""Generate the portable dashboard and the native GitHub view from one project status."""
import base64, json, re, sys
from pathlib import Path
from datetime import date

root = Path(__file__).resolve().parents[2]
site = root / 'site'
data = json.loads((site/'status.json').read_text())
versions = [r[0] for r in data['releases']]
if versions != re.findall(r'^# (\d+\.\d+\.\d+)', (root/'CHANGELOG.md').read_text(), re.M):
    sys.exit('Synchronize site/status.json with CHANGELOG.md')
if len(versions)!=len(set(versions)) or data['tested'] not in versions:
    sys.exit('Invalid version history')
planned = [item['version'] for item in data['roadmap']]
def semver(v):
    return tuple(map(int,v.split('.')))
if not planned or any(not re.fullmatch(r'\d+\.\d+\.\d+',v) for v in planned):
    sys.exit('Use a version number for each planned release')
sequence = [semver(versions[0]), *map(semver,planned)]
if sequence != sorted(set(sequence)):
    sys.exit('Planned versions must follow the latest release in ascending order')
repo = 'https://github.com/Adamcool25/SkodaOctaviaOps'
raw = repo + '/raw/refs/heads/builds/'
def stamp(iso):
    d=date.fromisoformat(iso)
    return f'{d.day}. {d.month}. {d.year}'
def save(name,text):
    path=site/name
    if '--check' in sys.argv:
        if path.read_text()!=text:
            sys.exit(f'Rebuild {name} with python3 scripts/site/build.py')
    else:
        path.write_text(text)

template=Path(__file__).with_name('template.html').read_text()
features=json.loads(Path(__file__).with_name("features.json").read_text())
ids=[item[0] for item in features]
if len(ids)!=len(set(ids)) or not all(re.fullmatch("[a-z]+",key) for key in ids):
    sys.exit("Invalid or duplicate feature ID")
def part(name):
    return Path(__file__).with_name(name).read_text()
review=part("decisions.js")+"\n"+part("review.js").replace("FEATURES_HERE",json.dumps(features,ensure_ascii=False))
template=template.replace("REVIEW_CSS",part("review.css")).replace("REVIEW_HTML",part("review.html")).replace("REVIEW_JS",review)
art='data:image/svg+xml;base64,'+base64.b64encode((site/'pass.svg').read_bytes()).decode()
payload=json.dumps(data,ensure_ascii=False).replace('<',r'\u003c')
save('index.html',template.replace('ART_HERE',art).replace('DATA_HERE',payload))
latest=versions[0]
rows=[f'# Škoda AI Cockpit · {latest}',data['releases'][0][2],
      '[Otevřít web](https://adamcool25.github.io/SkodaOctaviaOps/) · [Jak spustit Cockpit v autě](https://adamcool25.github.io/SkodaOctaviaOps/#auto)',
      f'[**Stáhnout APK**]({raw}Cockpit-{latest}.apk)　·　[Interaktivní web ke stažení]({repo}/raw/refs/heads/main/site/index.html)　·　[Výsledky testů](../TEST_RESULTS.md)',
      '[Schválit funkce a doplnit poznámky](https://adamcool25.github.io/SkodaOctaviaOps/#review)',
      '## Návrhy dalších verzí']
for item in data['roadmap']:
    rows.extend([f"### {item['version']} · {item['title']} ({item['stage']})",
                 item['summary'], '\n'.join('- '+feature for feature in item['features']),item['check']])
rows.extend([data['milestone']+' Pořadí i obsah verzí se mohou změnit.',
             '## Na čem pracuji',f'Stav k {stamp(data["updated"])}'])
for status,title,body,*action in data['tasks']:
    line=f'**{title}** · {status}\n\n{body}'
    if action: line+=f' [{action[1]}]({raw}{action[0]})'
    rows.append(line)
rows.extend([f'Verze {data["tested"]} prošla {data["tests"]} místními testy. Zkoušky na telefonu, v DHU a v autě jsou ve výsledcích testů.',
             '## Historie verzí'])
for i,(v,day,name,*notes) in enumerate(data['releases']):
    rows.extend(['<details'+(' open' if not i else '')+f'><summary><b>{v} · {name}</b>  —  {stamp(day)}</summary>',
                 '\n'.join('- '+n for n in notes),
                 f'[APK]({raw}Cockpit-{v}.apk) · [Zdrojový kód]({raw}Cockpit-source-{v}.zip)','</details>'])
rows.append(f'[Poslední změny na GitHubu]({repo}/commits/main/)')
save('README.md','\n\n'.join(rows)+'\n')
