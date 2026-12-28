"""Static asset and wiring checks; run from repository root."""
from pathlib import Path
import xml.etree.ElementTree as ET
base=Path('app/src/main')
app=ET.parse(base/'AndroidManifest.xml').find('application')
android='{http://schemas.android.com/apk/res/android}'
assert app.get(android+'icon')=='@mipmap/launcher', 'Missing adaptive launcher'
for folder in ['mipmap-anydpi-v26','mipmap-anydpi-v33']:
    icon=ET.parse(base/'res'/folder/'launcher.xml')
    if folder.endswith('33'): assert icon.find('monochrome') is not None
src=(base/'java/app/routined/ScheduleViews.kt').read_text()
for name in ('today','week','book','settings'):
    assert f'R.drawable.ic_{name}' in src
    assert ET.parse(base/f'res/drawable/ic_{name}.xml').getroot().tag=='vector'
assert 'Text(item.symbol' not in src and 'Version 0.1' not in src
assert 'BuildConfig.VERSION_NAME' in src
row=src.split('private fun LessonRow(',1)[1].split('private fun RoutineScreen',1)[0]
assert 'if(live) colors.onPrimaryContainer else colors.onSurfaceVariant' in row, 'Active metadata needs its own contrast pair'
print('Adaptive and monochrome icons, vector navigation, version and active contrast wiring OK')
