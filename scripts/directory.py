"""Review approximate locations from TANK ONO's public station map links."""
from html import unescape
import re, time, urllib.request, urllib.parse
from pathlib import Path

base="https://www.tank-ono.cz/cz/index.php?page="
def page(path):
    with urllib.request.urlopen(base+path,timeout=10) as response:
        raw=response.read(1024*1024)
        charset=response.headers.get_content_charset()
        if not charset:
            charset=re.search(rb'charset=([a-zA-Z0-9-]+)',raw)[1].decode()
        return unescape(raw.decode(charset,errors='replace')).replace('\xa0',' ')
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,*args): return None
client=urllib.request.build_opener(NoRedirect)
def location(url):
    if urllib.parse.urlsplit(url).hostname in ("goo.gl","maps.app.goo.gl"):
        try:
            with client.open(url,timeout=6): pass
        except urllib.error.HTTPError as err:
            url=err.headers.get("Location","")
    for pattern in [r'!3d(\d+\.\d+)!4d(\d+\.\d+)',r'(?:@|q=|ll=|place/)(\d+\.\d+),(\d+\.\d+)']:
        match=re.search(pattern,urllib.parse.unquote(url))
        if match:
            return ",".join(match.groups())
    return "?,?"
records=[]
directory=page("pumpy")
links=[]
for attrs,body in re.findall(r'<a\s+([^>]+)>(.*?)</a>', directory, re.I|re.S):
    number=re.search(r'pump=(\d+)',attrs)
    name=" ".join(re.sub('<[^>]*>','',body).split())
    if number and name:
        links.append((number[1],name.removeprefix('ČS ')))
if len(links)<47:
    print("::notice::Other "+str(re.findall(r'.{0,95}Podolí.{0,55}',directory)))
print("::notice::Directory "+str(len(links)))
for number,name in links:
    time.sleep(1)
    pos="?,?"
    try:
        detail=page("pumpcard&pump="+number)
        url=next(u for u in re.findall(r'href="(https://[^"]+)"',detail) if "map" in u.lower() or "goo.gl" in u)
        pos=location(url)
    except Exception:
        pass
    records.append(number+";"+pos+";"+name.strip())
for i in range(0,len(records),8):
    print("::notice::List "+str(i)+" "+"|".join(records[i:i+8]))
assert len(records)>=47 and all("?,?" not in r for r in records)
Path("directory.txt").write_text("\n".join(records)+"\n")
