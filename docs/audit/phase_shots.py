import io, subprocess, sys, time, re, os

ADB = r"C:\Users\kazuu\AppData\Local\Android\Sdk\platform-tools\adb.exe"
REPO = 'app/src/main/java/com/athaura/app/data/dummy/DummyRepositories.kt'
SHOTS = 'docs/audit/shots'

def sh(cmd, env=None):
    return subprocess.run(cmd, shell=True, capture_output=True, text=True, env=env)

def build():
    r = sh('./gradlew assembleDebug --console=plain')
    return 'BUILD SUCCESSFUL' in r.stdout

def install():
    sh(f'"{ADB}" install -r app/build/outputs/apk/debug/app-debug.apk')

def start():
    sh(f'"{ADB}" shell am force-stop com.athaura.app')
    sh(f'"{ADB}" shell am start -n com.athaura.app/.MainActivity')
    time.sleep(7)

def shot(name):
    sh(f'"{ADB}" shell screencap -p /sdcard/p.png')
    sh(f'"{ADB}" pull /sdcard/p.png {SHOTS}/{name}.png')

def texts():
    sys.path.insert(0, 'docs/audit')
    from drive import texts as t
    return t()

cases = [
    ('menstrual', 2, 'Day 3 of 5'),
    ('ovulation', 13, 'Day 2 of 3'),
    ('luteal', 20, 'Day 6 of 13'),
]

orig = io.open(REPO, encoding='utf-8').read()
try:
    for name, minus, expect in cases:
        src = orig.replace('LocalDate.now().minusDays(10)', f'LocalDate.now().minusDays({minus})')
        io.open(REPO, 'w', encoding='utf-8').write(src)
        assert build(), f'build gagal untuk {name}'
        install()
        start()
        shot(f'230-phase-{name}')
        t = texts()
        found = [x for x in t if x.startswith('Day ') or x in ('Menstruation', 'Ovulation', 'Luteal', 'Follicular')]
        print(name, '->', found, '| expect', expect)
finally:
    io.open(REPO, 'w', encoding='utf-8').write(orig)
    print('repo restored')
