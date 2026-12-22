# kotlinx.serialization trae sus reglas; esto asegura los serializadores generados de nuestro
# protocolo (teléfono↔TV, update.json, respuestas de IA) aunque R8 no vea su uso directo.
-keepattributes *Annotation*, InnerClasses, Signature
-keep,includedescriptorclasses class com.gamenight.**$$serializer { *; }
-keepclassmembers class com.gamenight.** {
    *** Companion;
}
-keepclasseswithmembers class com.gamenight.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# El lector de QR (ML Kit) crea estas clases por reflexión con su constructor vacío. La regla que trae la librería
# solo conserva la clase, y desde AGP 9 eso ya no incluye el constructor: sin él, "Escanear QR" cierra la app.
-keepclassmembers class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
-keepclassmembers class * implements com.google.android.datatransport.runtime.backends.BackendFactory { <init>(); }
