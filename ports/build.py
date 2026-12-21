"""Build the Fabric matrix from pinned, release-remapped MiniHUD inputs."""
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import urllib.request
import zipfile

os.chdir(Path(__file__).resolve().parents[1])
versions = json.loads(Path('ports/versions.json').read_text())
targets = sys.argv[1:] or list(versions)
cache = Path('build/input')
output = Path('build/releases')
for folder in (cache, output):
    folder.mkdir(exist_ok=True, parents=True)
root = 'fi/dy/masa/minihud/'
repo = 'https://github.com/TempoAres/minihud-tempofork'
lang = 'assets/minihud/lang/en_us.json'
keys = {
    'minihud.config.info_toggle.name.infoTimeHours': 'infoTimeHours',
    'minihud.config.info_toggle.prettyName.infoTimeHours': 'World age in hours',
    'minihud.config.info_toggle.comment.infoTimeHours': 'World age in hours at 20 ticks per second',
}


def fetch(name, url, checksum):
    file = cache / name
    data = file.read_bytes() if file.exists() else urllib.request.urlopen(url, timeout=90).read()
    digest = hashlib.sha512 if len(checksum) == 128 else hashlib.sha256
    if digest(data).hexdigest() != checksum:
        raise ValueError(f'Checksum failed for {name}')
    if not file.exists():
        file.write_bytes(data)
    return file


libs = []
for artifact, checksum in (
    ('asm', '03d99a74ad1ee5c71334ef67437f4ef4fe3488caa7c96d8645abc73c8e2017d4'),
    ('asm-tree', '42178f3775c9c63f9e5e1446747d29b4eca4d91bd6e75e5c43cfa372a47d38c6'),
    ('asm-analysis', '6a15d28e8bd29ba4fd5bca4baf9b50e8fba2d7b51fbf78cfa0c875a7214c678b')):
    url = f'https://repo.maven.apache.org/maven2/org/ow2/asm/{artifact}/9.9/{artifact}-9.9.jar'
    libs.append(str(fetch(artifact+'.jar', url, checksum)))
cp = os.pathsep.join(['build', *libs])
subprocess.run(['javac', '--release', '16', '-cp', cp, '-d', 'build',
                'ports/Hours.java', 'ports/Port.java', 'ports/Test.java', 'ports/Smoke.java'], check=True)
subprocess.run(['java', '-ea', '-cp', cp, 'Test'], check=True)
changes = ['config/InfoToggle.class', 'event/RenderHandler.class', 'config/Configs$Generic.class']
jobs = []
jars = {}
for game in targets:
    version, games, url, checksum, owner, revision = versions[game]
    original = fetch(game+'.jar', url, checksum)
    with zipfile.ZipFile(original) as src:
        jar = {n: src.read(n) for n in src.namelist()}
    if game == '1.17.1':
        # The beacon branch has the same upstream InfoToggle and RenderHandler as 0.20.0.
        beacon = fetch('beacon.jar', repo+'/releases/download/v1.17.1/minihud-tempofork-fabric-1.17.1-0.20.0.jar',
                       'cbaca58e19a93fdac78d80affeb7e3dac06998124135610774b3b51b0c4553b7e1cc548e6246fe8cf31ea01a3aefe92b3c805224ea90ba4c75fe7825b4551cf1')
        with zipfile.ZipFile(beacon) as src:
            restored = {root+n: jar[root+n] for n in changes[:2]}
            jar = {n: src.read(n) for n in src.namelist()}
            jar.update(restored)
    folder = Path('build/classes') / game
    folder.mkdir(parents=True, exist_ok=True)
    time = jar.get(root+'info/world/InfoLineTimeWorld.class', jar[root+changes[1]])
    clock, = [name for name in ('getGameTime','method_8510','method_75260') if name.encode() in time]
    (folder/'clock').write_text(clock)
    for n in changes:
        dest = folder/Path(n).name
        dest.write_bytes(jar[root+n])
        jobs.append(str(dest))
    jars[game] = jar
subprocess.run(['java', '-cp', cp, 'Port', *jobs], check=True)
subprocess.run(['java', '-Xverify:all', '-cp', cp, 'Smoke', *targets], check=True)

for game, jar in jars.items():
    version, games, url, checksum, owner, revision = versions[game]
    for n in changes:
        jar[root+n] = (Path('build/classes')/game/Path(n).name).read_bytes()
    jar[root+'Hours.class'] = Path('build',root,'Hours.class').read_bytes()
    assert all(k in jar[root+changes[0]] for k in (b'infoTimeWorld', b'infoTimeHours'))
    assert b'dd.MM.yyyy HH:mm:ss' in jar[root+changes[2]]
    if root+'info/world/InfoLineTimeWorld.class' in jar:
        jar[lang] = json.dumps({**json.loads(jar[lang]), **keys}, indent=4).encode()
    meta = json.loads(jar['fabric.mod.json'])
    assert meta['version'] == version
    meta['name'] = 'MiniHUD Tempofork'
    meta['version'] += '+tempo.1'
    meta['contact'] = dict(homepage=repo, sources=repo, issues=repo+'/issues')
    jar['fabric.mod.json'] = json.dumps(meta, indent=2).encode()
    jar['META-INF/tempo/LICENSE.txt'] = Path('LICENSE.txt').read_bytes()
    jar['META-INF/tempo/COPYING'] = Path('ports/COPYING').read_bytes()
    jar['META-INF/tempo/NOTICE'] = (
        f'MiniHUD {version} by masa and contributors, LGPL-3.0.\n'
        f'Tempofork changes 2026-12-21: additional world hours line and dotted date default.\n'
        f'{repo} | https://github.com/{owner}/minihud/tree/{revision}\n').encode()
    result = output/f'minihud-tempofork-fabric-{game}-{version}-tempo.1.jar'
    with zipfile.ZipFile(result,'w') as dest:
        for name, data in jar.items():
            dest.writestr(zipfile.ZipInfo(name), data, compress_type=zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(result) as check:
        assert check.testzip() is None
        assert all(j['file'] in check.namelist() for j in meta.get('jars', []))
    print(result)
