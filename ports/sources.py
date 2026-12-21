"""Export Java ports from the corresponding GitHub histories."""
import json
from pathlib import Path
import os
import re
import subprocess
import sys
import zipfile
import io

os.chdir(Path(__file__).resolve().parents[1])
versions = json.loads(Path('ports/versions.json').read_text())
output = Path('build/releases')
output.mkdir(exist_ok=True, parents=True)
for game in sys.argv[1:] or versions:
    version, games, url, checksum, owner, revision = versions[game]
    repo = Path('build')/owner
    if not repo.exists():
        subprocess.run(['git','clone','--bare',f'https://github.com/{owner}/minihud.git',repo],check=True)
    data = subprocess.check_output(['git','-C',repo,'archive','--format=zip',revision])
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        files = {n:archive.read(n) for n in archive.namelist() if not n.endswith('/')}
    base = 'src/main/java/fi/dy/masa/minihud/'
    toggle = base+'config/InfoToggle.java'
    render = base+'event/RenderHandler.java'
    config = base+'config/Configs.java'
    parser = base+'info/world/InfoLineTimeWorld.java'
    info = files[toggle].decode().replace('\r\n','\n')
    code = files[render].decode().replace('\r\n','\n')
    clock = 'getTime'
    if parser in files:
        if b'world.getGameTime()' in files[parser]:
            clock = 'getGameTime'
        entry = '    TIME_HOURS              ("infoTimeHours", InfoLineTypes.TIME_WORLD, false, ""),'
        info, count = re.subn(r'(?m)^\s*;\s*$', '\n'+entry+'\n    ;\n', info, count=1)
        assert count == 1
        lang = 'src/main/resources/assets/minihud/lang/en_us.json'
        mapping = json.loads(files[lang])
        for kind, value in [('name','infoTimeHours'),('prettyName','World age in hours'),
                            ('comment','World age in hours at 20 ticks per second')]:
            mapping[f'minihud.config.info_toggle.{kind}.infoTimeHours'] = value
        files[lang] = json.dumps(mapping,indent=4,ensure_ascii=False).encode()
    else:
        pos = len(re.findall(r'(?m)^\s*[A-Z_0-9]+\s*\("info',info))
        assert pos > 30
        entry = f'    TIME_HOURS              ("infoTimeHours", false, {pos}, "", "World age in hours at 20 ticks per second");'
        info, count = re.subn(r'(?m)^(    TIME_WORLD_FORMATTED .+);$',r'\1,\n'+entry,info)
        assert count == 1
    marker = 'else if (type == InfoToggle.TIME_WORLD)'
    assert code.count(marker)==1 and b'yyyy-MM-dd HH:mm:ss' in files[config]
    code = code.replace(marker,'''else if (type == InfoToggle.TIME_HOURS)
        {
            this.addLine(fi.dy.masa.minihud.Hours.format(world.'''+clock+'''()));
        }
        '''+marker)
    files[toggle] = info.encode()
    files[render] = code.encode()
    files[config] = files[config].replace(b'yyyy-MM-dd HH:mm:ss', b'dd.MM.yyyy HH:mm:ss')
    files[config] = files[config].replace(b'TimeFormat.REGULAR', b'TimeFormat.FORMATTED')
    files[base+'Hours.java'] = Path('ports/Hours.java').read_bytes()
    props = 'build.properties' if 'build.properties' in files else 'gradle.properties'
    files[props] = files[props].replace(b'minihud-fabric',b'minihud-tempofork-fabric')
    files[props] = re.sub(rb'(?m)^mod_version = (\S+)',rb'mod_version = \1+tempo.1',files[props])
    files['COPYING'] = Path('ports/COPYING').read_bytes()
    files['TEMPO.md'] = f"""MiniHUD Tempofork for {game}

Modified 2026-12-21. Adds infoTimeHours and a dotted local date default.
Source base https://github.com/{owner}/minihud/tree/{revision}
Binary base {url}

This is the Java port for developers. The published JAR uses the release
packager in https://github.com/TempoAres/minihud-tempofork/tree/tempo-{game}-r1/ports
to preserve the official remapping and bundled dependencies. For 1.18,
1.20.1 and 1.20.2 the available source revision differs from the published
upstream build. For 1.17.1 the beacon overlay is retained.
""".encode()
    with zipfile.ZipFile(output/f'tempofork-{game}-sources.zip','w',zipfile.ZIP_DEFLATED) as dest:
        for name, content in files.items():
            dest.writestr(name,content)
    print(game,clock)
