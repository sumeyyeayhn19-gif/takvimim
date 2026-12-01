# Android projesine izinleri, servisi ve alıcıları ekler (workflow içinde çalışır)
p = 'android/app/src/main/AndroidManifest.xml'
m = open(p, encoding='utf-8').read()
perms = '''    <uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE"/>
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE"/>
    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED"/>
    <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM"/>
    <uses-permission android:name="android.permission.USE_EXACT_ALARM"/>
    <uses-permission android:name="android.permission.WAKE_LOCK"/>
'''
comp = '''        <service android:name=".VakitService" android:exported="false" android:foregroundServiceType="specialUse">
            <property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" android:value="Bildirim cubugunda sabit namaz vakti gosterimi"/>
        </service>
        <receiver android:name=".AlarmReceiver" android:exported="false"/>
        <receiver android:name=".BootReceiver" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED"/>
            </intent-filter>
        </receiver>
'''
assert '<application' in m and '</application>' in m
m = m.replace('<application', perms + '    <application', 1)
m = m.replace('</application>', comp + '    </application>', 1)
open(p, 'w', encoding='utf-8').write(m)
print('manifest tamam')

# Bildirim tasarım dosyaları ve simge (ana klasördeki vakit_*.xml ve ic_vakit.xml)
import glob, os, shutil
lay = 'android/app/src/main/res/layout'
drw = 'android/app/src/main/res/drawable'
os.makedirs(lay, exist_ok=True)
os.makedirs(drw, exist_ok=True)
for f in glob.glob('vakit_*.xml'):
    shutil.copy(f, os.path.join(lay, os.path.basename(f)))
shutil.copy('ic_vakit.xml', os.path.join(drw, 'ic_vakit.xml'))
print('tasarim dosyalari tamam')

# Uygulama simgesi (Asr): yeşil zemin, krem hilal, altın güneş
res = 'android/app/src/main/res'
os.makedirs(res + '/values', exist_ok=True)
open(res + '/values/asr_colors.xml', 'w', encoding='utf-8').write(
    '<?xml version="1.0" encoding="utf-8"?>\n<resources><color name="asr_bg">#2C6B5A</color></resources>\n')
os.makedirs(res + '/mipmap-anydpi-v26', exist_ok=True)
adaptive = ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
            '    <background android:drawable="@color/asr_bg"/>\n'
            '    <foreground android:drawable="@drawable/ic_asr_fg"/>\n'
            '</adaptive-icon>\n')
for nm in ('ic_launcher.xml', 'ic_launcher_round.xml'):
    open(res + '/mipmap-anydpi-v26/' + nm, 'w', encoding='utf-8').write(adaptive)
shutil.copy('ic_asr_fg.xml', drw + '/ic_asr_fg.xml')
print('simge tamam')
