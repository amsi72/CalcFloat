# ProGuard / R8 rules for CalcFloat

# Keep Android manifest components explicitly
-keep public class com.calcfloat.MainActivity { *; }
-keep public class com.calcfloat.PanelCloseActivity { *; }
-keep public class com.calcfloat.FloatingCalculatorService { *; }
-keep public class com.calcfloat.CalculatorTileService { *; }
-keep public class com.calcfloat.UpdateInstallReceiver { *; }

# Keep Kotlin metadata needed by Compose / coroutines
-keepattributes RuntimeVisibleAnnotations,Signature,InnerClasses,EnclosingMethod
