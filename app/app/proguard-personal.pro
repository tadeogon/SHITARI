# Igual que proguard-rules.pro, pero con las optimizaciones de R8 activadas.
-keepattributes SourceFile,LineNumberTable
-dontobfuscate
-keep public class de.mm20.launcher2.ui.launcher.search.common.SearchableItemVM {
    public <init>();
}

