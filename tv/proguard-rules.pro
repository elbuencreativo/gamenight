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
