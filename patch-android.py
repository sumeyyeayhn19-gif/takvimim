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
