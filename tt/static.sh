BT=$(ls -d $ANDROID_HOME/build-tools/* | tail -1); A=out/new.apk
echo "@@NOTE size $(stat -c %s $A)"; $BT/aapt2 dump badging $A | grep -E "^package|sdkVersion|targetSdk|uses-permission|native-code|application-label:|launchable|uses-feature|debuggable" | sed 's/^/@@BADGE /'
$BT/apksigner verify -v --min-sdk-version 26 $A 2>&1 | grep -E "Verified using|WARNING|DOES" | head | sed 's/^/@@SIGN /'
$BT/zipalign -c -P 16 -v 4 $A 2>&1 | tail -1 | sed 's/^/@@ALIGN16 /'
unzip -l $A | grep "\.so$" | sed 's/^/@@SO /'; rm -rf /tmp/x; unzip -q $A 'lib/*' -d /tmp/x 2>/dev/null; for f in $(find /tmp/x -name "*.so"); do echo "@@ELF $f $(readelf -lW $f | awk '/LOAD/{print $NF}' | sort -u | tr '\n' ' ')"; done
python3 - <<'P'
import glob,collections,xml.etree.ElementTree as E
for f in glob.glob('app/build/reports/lint-results-release.xml'):
    c=collections.Counter(); r=E.parse(f).getroot()
    for i in r: c[(i.get('severity'),i.get('id'))]+=1
    for k,n in sorted(c.items()): print('@@LINTSUM',*k,n)
    for i in r:
        l=i.find('location'); 
        if i.get('severity') in('Error','Fatal') or i.get('id') in('NewApi','InlinedApi','MissingPermission','UnspecifiedImmutableFlag','ExportedReceiver','WrongConstant','Recycle','HandlerLeak','StaticFieldLeak','UnsafeIntentLaunch','ForegroundServiceType','ScheduleExactAlarm','GradleDependency','SetJavaScriptEnabled','PermissionImpliesUnsupportedHardware','UnprotectedSMSBroadcastReceiver','WakelockTimeout','Wakelock','BatteryLife','QueryAllPackagesPermission'): print('@@LINT',i.get('severity'),i.get('id'),l.get('file','').split('/main/')[-1],l.get('line'),'|',i.get('message')[:260].replace('\n',' '))
P
curl -sL -o /tmp/bt.jar https://github.com/google/bundletool/releases/download/1.18.1/bundletool-all-1.18.1.jar; java -jar /tmp/bt.jar validate --bundle app/build/outputs/bundle/release/app-release.aab 2>&1 | head -5 | sed 's/^/@@BUNDLE /'; stat -c '@@NOTE bundle %s' app/build/outputs/bundle/release/app-release.aab
ls app/build/intermediates/merged_manifests/release/*/AndroidManifest.xml 2>/dev/null | head -1 | xargs -I{} grep -A0 -E 'exported="true"' -B8 {} | grep -E 'android:name="[a-z]' | sort -u | sed 's/^/@@EXPORTED /'
