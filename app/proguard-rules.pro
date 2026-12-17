-keepattributes *Annotation*
-keep class com.messmate.ai.domain.model.** { *; }
-keep class com.messmate.ai.data.remote.dto.** { *; }
-dontwarn javax.annotation.**

# Sherpa-ONNX offline STT JNI bindings
-keep class com.k2fsa.sherpa.onnx.** { *; }
-dontwarn org.slf4j.impl.StaticLoggerBinder
