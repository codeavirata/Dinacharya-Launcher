import re,subprocess,sys,glob,os,zipfile
dd=sorted(glob.glob(os.environ['ANDROID_HOME']+'/build-tools/*/dexdump'))[-1]
W='setStatusBarColor|setNavigationBarColor|setNavigationBarDividerColor|setDecorFitsSystemWindows|setStatusBarContrastEnforced|getStatusBarColor|getNavigationBarColor'
for apk,mp in ((sys.argv[1],sys.argv[2]),(sys.argv[3],sys.argv[4])):
    names={}; cur=''
    for l in open(mp):
        m=re.match(r'^(\S+) -> (\S+):$',l)
        if m: names[m[2]]=m[1]
    z=zipfile.ZipFile(apk); print('@@NOTE',apk,os.path.getsize(apk),'res',sum(i.file_size for i in z.infolist() if i.filename.startswith('res/')),'n',len([1 for i in z.infolist() if i.filename.startswith('res/')]))
    seen=set(); cls=''
    for d in [n for n in z.namelist() if n.endswith('.dex')]:
        open('t.dex','wb').write(z.read(d))
        for l in subprocess.Popen([dd,'-d','t.dex'],stdout=subprocess.PIPE,text=True,errors='replace').stdout:
            m=re.match(r'^[0-9a-f]+: *\|\[[0-9a-f]+\] (.+?):\(',l)
            if m: cls=m[1]
            m=re.search(r'invoke-\S+ .*?(L\S+?;\.(?:'+W+r')):',l)
            if m: c=cls.rsplit('.',1)[0]; seen.add((m[1],names.get(c,c)))
            if re.search(r'layoutInDisplayCutoutMode',l): c=cls.rsplit('.',1)[0]; seen.add(('cutoutMode '+('put' if 'iput' in l else 'get'),names.get(c,c)))
    for s in sorted(seen): print('@@NOTE  ',*s)
