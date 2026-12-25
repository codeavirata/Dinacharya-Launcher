# Rules for R8, which shortens the names in the released app (release builds only, see build.gradle).
# Screens, services, receivers and the provider keep their names by themselves, because the manifest names them. Google's libraries bring their own rules.
# The app looks up no class or method of its own by name, so nothing else has to be kept. If that ever changes, add a -keep line here.

# Move every renamed class into one nameless package.
-repackageclasses ''

# Keep line numbers, so that a crash report can be turned back into real names with the mapping file. The bundle for Google Play carries that file.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
