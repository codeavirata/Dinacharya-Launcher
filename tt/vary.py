f='app/src/main/java/app/dinacharya/wallpaper/LanguageDialog.java'; t=open(f,encoding='utf8').read()
a="    private static void again(Activity a) {\n"; assert t.count(a)==1
t=t.replace(a,a+"""        int v = android.provider.Settings.System.getInt(a.getContentResolver(), "tt_v", 0);
        if (v == 1) { a.recreate(); return; }
        if (v == 2) { android.content.Intent i = new android.content.Intent(a.getIntent()); a.finish(); a.startActivity(i); return; }
""")
open(f,'w',encoding='utf8').write(t)
