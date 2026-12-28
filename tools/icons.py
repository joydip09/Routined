"""Generate original Routined Android vector resources. No network or dependencies."""
from pathlib import Path
res=Path(__file__).resolve().parents[1]/'app/src/main/res'
ns='xmlns:android="http://schemas.android.com/apk/res/android"'
def emit(name,body):
    p=res/(name+'.xml'); p.parent.mkdir(exist_ok=True); p.write_text(body+'\n')
def vector(size,body):
    return f'<vector {ns} android:width="{size}dp" android:height="{size}dp" android:viewportWidth="{size}" android:viewportHeight="{size}">\n{body}\n</vector>'
icons={
 'today':'M12,2.5a9.5,9.5 0,1 0,0,19a9.5,9.5 0,1 0,0,-19 M12,6.5V12L16,14.5',
 'week':'M6,5H18Q21,5 21,8V18Q21,21 18,21H6Q3,21 3,18V8Q3,5 6,5Z M7,3V7 M17,3V7 M3,10H21 M8,14H10 M14,14H16 M8,17H10',
 'book':'M12,6Q8,3 2.5,4.5V19Q8,17.5 12,20Q16,17.5 21.5,19V4.5Q16,3 12,6V20',
 'settings':'M3,7H6 M12,7H21 M3,17H12 M18,17H21 M6,7a3,3 0,1 0,6,0a3,3 0,1 0,-6,0 M12,17a3,3 0,1 0,6,0a3,3 0,1 0,-6,0',
 'pin':'M12,22Q4,14 4,10a8,8 0,1 1,16,0Q20,14 12,22Z M9,10a3,3 0,1 0,6,0a3,3 0,1 0,-6,0',
 'person':'M8,7a4,4 0,1 0,8,0a4,4 0,1 0,-8,0 M4,21V19Q4,14 12,14Q20,14 20,19V21',
 'refresh':'M20,10A8.5,8.5 0,1 0,19,17 M20,4V10H14',
 'right':'M9,6L15,12L9,18', 'search':'M3,10a7,7 0,1 0,14,0a7,7 0,1 0,-14,0 M15,15L21,21',
 'close':'M6,6L18,18 M6,18L18,6', 'check':'M4,12L10,18L20,6',
 'bell':'M4,17H20L18,13V9A6,6 0,0 0,6,9V13Z M10,20Q12,23 14,20 M12,2V3',
 'file':'M5,3H14L19,8V21H5Z M13,3V9H19 M9,13H15 M9,17H13',
 'palette':'M12,21A9,9 0,1 1,21,12Q21,15 17,15H15Q13,15 14,18Q15,21 12,21Z M7,11V11.5 M10,7V7.5 M15,7V7.5 M17,11V11.5',
 'tiles':'M3,3H10V10H3Z M14,3H21V10H14Z M3,14H10V21H3Z M14,14H21V21H14Z'}
for name,d in icons.items():
    emit('drawable/ic_'+name,vector(24,f'  <path android:fillColor="@android:color/transparent" android:strokeColor="#FFFFFFFF" android:strokeWidth="1.9" android:strokeLineJoin="round" android:strokeLineCap="round" android:pathData="{d}"/>'))
# A schedule page whose cut-out clock hands form a check mark.
for mono in [True,False]:
    body='  <path android:fillType="evenOdd" android:fillColor="#FFFFFF" android:pathData="M39,33H69Q79,33 79,43V68Q79,78 69,78H39Q29,78 29,68V43Q29,33 39,33Z M39,44H69V48H39Z M41,60L45,56L52,63L64,51L68,55L52,71Z"/>'
    color='#FFFFFF' if mono else '#63F3C2'
    body+=f'\n  <path android:fillColor="{color}" android:pathData="M39,30Q42,25 45,30V38Q42,43 39,38Z M63,30Q66,25 69,30V38Q66,43 63,38Z"/>'
    emit('drawable/mark'+('_mono' if mono else ''),vector(108,body))
    extra='\n  <monochrome android:drawable="@drawable/mark_mono"/>' if mono else ''
    emit('mipmap-anydpi-v'+('33' if mono else '26')+'/launcher',f'<adaptive-icon {ns}>\n  <background android:drawable="@color/icon_base"/>\n  <foreground android:drawable="@drawable/mark"/>{extra}\n</adaptive-icon>')
emit('values/brand','<resources><color name="icon_base">#07566E</color></resources>')
